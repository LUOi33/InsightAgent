import type { ApiResponse, AuthResponse, ChatResult } from './types';

const TOKEN_KEY = 'insight-agent-token';
const USER_KEY = 'insight-agent-user';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setSession(auth: AuthResponse) {
  localStorage.setItem(TOKEN_KEY, auth.token);
  localStorage.setItem(USER_KEY, JSON.stringify(auth.user));
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export function currentUser() {
  const raw = localStorage.getItem(USER_KEY);
  return raw ? JSON.parse(raw) : null;
}

async function unwrap<T>(response: Response): Promise<T> {
  const payload = (await response.json()) as ApiResponse<T>;
  if (!response.ok || !payload.success) {
    throw new Error(payload.message || `HTTP ${response.status}`);
  }
  return payload.data;
}

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (!(init.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }
  const token = getToken();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  const response = await fetch(path, { ...init, headers });
  return unwrap<T>(response);
}

export async function streamChat(
  body: { conversationId?: string; knowledgeBaseId: string; question: string; topK?: number },
  onChunk: (chunk: string) => void
): Promise<ChatResult> {
  const headers = new Headers({ 'Content-Type': 'application/json' });
  const token = getToken();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  const response = await fetch('/api/chat/stream', {
    method: 'POST',
    headers,
    body: JSON.stringify(body)
  });
  if (!response.ok || !response.body) {
    throw new Error(`Chat stream failed: HTTP ${response.status}`);
  }
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  let donePayload: ChatResult | null = null;

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });
    const events = buffer.split('\n\n');
    buffer = events.pop() || '';
    for (const raw of events) {
      const eventName = raw.split('\n').find((line) => line.startsWith('event:'))?.slice(6).trim();
      const data = raw.split('\n').filter((line) => line.startsWith('data:')).map((line) => line.slice(5).trim()).join('\n');
      if (eventName === 'chunk') {
        onChunk(data);
      }
      if (eventName === 'done') {
        donePayload = JSON.parse(data) as ChatResult;
      }
      if (eventName === 'error') {
        throw new Error(data);
      }
    }
  }
  if (!donePayload) {
    throw new Error('Chat stream ended without result');
  }
  return donePayload;
}

