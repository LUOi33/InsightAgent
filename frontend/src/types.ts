export type Role = 'ADMIN' | 'USER';

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  message: string;
  timestamp: string;
}

export interface UserView {
  id: string;
  username: string;
  role: Role;
}

export interface AuthResponse {
  token: string;
  user: UserView;
}

export interface KnowledgeBase {
  id: string;
  name: string;
  description?: string;
  ownerId: string;
  createdAt: string;
  updatedAt: string;
}

export interface DocumentView {
  id: string;
  knowledgeBaseId: string;
  filename: string;
  contentType: string;
  fileSize: number;
  uploadedBy: string;
  status: 'UPLOADED' | 'PARSING' | 'EMBEDDED' | 'FAILED';
  errorMessage?: string;
  createdAt: string;
  updatedAt: string;
}

export interface RetrievedChunk {
  id: string;
  documentId: string;
  knowledgeBaseId: string;
  content: string;
  chunkIndex: number;
  tokenEstimate: number;
  metadata: Record<string, unknown>;
  score: number;
  citationIndex: number;
}

export interface Citation {
  index: number;
  chunkId: string;
  documentId: string;
  filename: string;
  score: number;
}

export interface ChatResult {
  conversationId: string;
  answer: string;
  citations: Citation[];
  retrievedChunks: RetrievedChunk[];
  latencyMs: number;
  tokenUsage: Record<string, unknown>;
}

export interface Conversation {
  id: string;
  userId: string;
  knowledgeBaseId: string;
  title: string;
  createdAt: string;
  updatedAt: string;
}

export interface ChatMessage {
  id: string;
  conversationId: string;
  role: 'USER' | 'ASSISTANT' | 'SYSTEM' | 'TOOL';
  content: string;
  createdAt: string;
}

export interface ToolCallLog {
  id: string;
  toolName: string;
  arguments: Record<string, unknown>;
  result: Record<string, unknown>;
  success: boolean;
  errorMessage?: string;
  latencyMs: number;
  createdAt: string;
}

export interface EvalDataset {
  id: string;
  knowledgeBaseId: string;
  question: string;
  expectedAnswer: string;
  expectedCitationKeywords: string[];
  createdAt: string;
}

export interface EvalSampleResult {
  id: string;
  question: string;
  answer: string;
  hasCitation: boolean;
  keywordHits: Record<string, boolean>;
  latencyMs: number;
}

export interface EvalSummary {
  runId: string;
  citationRate: number;
  keywordHitRate: number;
  avgLatencyMs: number;
  results: EvalSampleResult[];
}

