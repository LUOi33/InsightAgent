import {
  ApiOutlined,
  BarChartOutlined,
  BookOutlined,
  CloudUploadOutlined,
  ExperimentOutlined,
  LoginOutlined,
  MessageOutlined,
  PlayCircleOutlined,
  PlusOutlined,
  RobotOutlined
} from '@ant-design/icons';
import {
  Alert,
  Button,
  Col,
  Descriptions,
  Flex,
  Form,
  Input,
  InputNumber,
  Layout,
  List,
  Menu,
  Modal,
  Progress,
  Row,
  Select,
  Space,
  Splitter,
  Statistic,
  Table,
  Tag,
  Typography,
  Upload,
  message
} from 'antd';
import type { UploadProps } from 'antd';
import { useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { clearSession, currentUser, getToken, request, setSession, streamChat } from './api';
import type {
  AuthResponse,
  ChatMessage,
  ChatResult,
  Conversation,
  DocumentView,
  EvalDataset,
  EvalSummary,
  KnowledgeBase,
  ToolCallLog
} from './types';

const { Header, Sider, Content } = Layout;

export default function App() {
  const [authed, setAuthed] = useState(Boolean(getToken()));

  if (!authed) {
    return <LoginPage onAuthed={() => setAuthed(true)} />;
  }

  return (
    <BrowserRouter>
      <Shell onLogout={() => {
        clearSession();
        setAuthed(false);
      }} />
    </BrowserRouter>
  );
}

function LoginPage({ onAuthed }: { onAuthed: () => void }) {
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [loading, setLoading] = useState(false);

  async function submit(values: { username: string; password: string }) {
    setLoading(true);
    try {
      const auth = await request<AuthResponse>(`/api/auth/${mode}`, {
        method: 'POST',
        body: JSON.stringify(values)
      });
      setSession(auth);
      onAuthed();
    } catch (error) {
      message.error((error as Error).message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="login-shell">
      <section className="login-panel">
        <div className="brand-mark">IA</div>
        <Typography.Title level={1}>InsightAgent</Typography.Title>
        <Typography.Paragraph className="login-copy">Enterprise knowledge RAG, tools, evals and telemetry.</Typography.Paragraph>
        <Form layout="vertical" onFinish={submit} requiredMark={false}>
          <Form.Item name="username" label="Username" rules={[{ required: true }, { min: 3 }]}>
            <Input size="large" autoComplete="username" />
          </Form.Item>
          <Form.Item name="password" label="Password" rules={[{ required: true }, { min: 8 }]}>
            <Input.Password size="large" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} />
          </Form.Item>
          <Button type="primary" htmlType="submit" icon={<LoginOutlined />} loading={loading} size="large" block>
            {mode === 'login' ? 'Sign in' : 'Create account'}
          </Button>
        </Form>
        <Button type="link" onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>
          {mode === 'login' ? 'Register the first admin' : 'Use existing account'}
        </Button>
      </section>
    </div>
  );
}

function Shell({ onLogout }: { onLogout: () => void }) {
  const location = useLocation();
  const navigate = useNavigate();
  const [knowledgeBases, setKnowledgeBases] = useState<KnowledgeBase[]>([]);
  const [selectedKb, setSelectedKb] = useState<string | undefined>(localStorage.getItem('insight-agent-kb') || undefined);

  async function loadKnowledgeBases() {
    try {
      const rows = await request<KnowledgeBase[]>('/api/knowledge-bases');
      setKnowledgeBases(rows);
      if (!selectedKb && rows[0]) {
        setSelectedKb(rows[0].id);
        localStorage.setItem('insight-agent-kb', rows[0].id);
      }
    } catch (error) {
      message.error((error as Error).message);
    }
  }

  useEffect(() => {
    loadKnowledgeBases();
  }, []);

  function chooseKb(id?: string) {
    setSelectedKb(id);
    if (id) {
      localStorage.setItem('insight-agent-kb', id);
    }
  }

  const menuItems = [
    { key: '/knowledge-bases', icon: <BookOutlined />, label: 'Knowledge' },
    { key: '/documents', icon: <CloudUploadOutlined />, label: 'Documents' },
    { key: '/chat', icon: <MessageOutlined />, label: 'Chat' },
    { key: '/tools', icon: <RobotOutlined />, label: 'Agent Tools' },
    { key: '/evals', icon: <ExperimentOutlined />, label: 'Eval' },
    { key: '/metrics', icon: <BarChartOutlined />, label: 'Metrics' }
  ];

  return (
    <Layout className="app-shell">
      <Sider width={232} className="sidebar">
        <div className="sidebar-brand"><span>IA</span><strong>InsightAgent</strong></div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[location.pathname]}
          items={menuItems}
          onClick={(item) => navigate(item.key)}
        />
      </Sider>
      <Layout>
        <Header className="topbar">
          <Select
            className="kb-select"
            placeholder="Select knowledge base"
            value={selectedKb}
            options={knowledgeBases.map((kb) => ({ value: kb.id, label: kb.name }))}
            onChange={chooseKb}
          />
          <Space>
            <Tag color="blue">{currentUser()?.role}</Tag>
            <Typography.Text>{currentUser()?.username}</Typography.Text>
            <Button onClick={onLogout}>Logout</Button>
          </Space>
        </Header>
        <Content className="workspace">
          <Routes>
            <Route path="/" element={<Navigate to="/knowledge-bases" replace />} />
            <Route path="/knowledge-bases" element={<KnowledgePage rows={knowledgeBases} reload={loadKnowledgeBases} selectedKb={selectedKb} chooseKb={chooseKb} />} />
            <Route path="/documents" element={<DocumentsPage knowledgeBases={knowledgeBases} selectedKb={selectedKb} />} />
            <Route path="/chat" element={<ChatPage knowledgeBases={knowledgeBases} selectedKb={selectedKb} />} />
            <Route path="/tools" element={<ToolsPage />} />
            <Route path="/evals" element={<EvalPage knowledgeBases={knowledgeBases} selectedKb={selectedKb} />} />
            <Route path="/metrics" element={<MetricsPage />} />
          </Routes>
        </Content>
      </Layout>
    </Layout>
  );
}

function KnowledgePage({ rows, reload, selectedKb, chooseKb }: {
  rows: KnowledgeBase[];
  reload: () => Promise<void>;
  selectedKb?: string;
  chooseKb: (id?: string) => void;
}) {
  const [open, setOpen] = useState(false);
  const [form] = Form.useForm();

  async function create(values: { name: string; description?: string }) {
    await request('/api/knowledge-bases', { method: 'POST', body: JSON.stringify(values) });
    setOpen(false);
    form.resetFields();
    await reload();
    message.success('Knowledge base created');
  }

  return (
    <section className="page">
      <PageTitle icon={<BookOutlined />} title="Knowledge Bases" action={<Button type="primary" icon={<PlusOutlined />} onClick={() => setOpen(true)}>New</Button>} />
      <Table
        rowKey="id"
        dataSource={rows}
        pagination={false}
        rowClassName={(record) => record.id === selectedKb ? 'selected-row' : ''}
        onRow={(record) => ({ onClick: () => chooseKb(record.id) })}
        columns={[
          { title: 'Name', dataIndex: 'name' },
          { title: 'Description', dataIndex: 'description', render: (value) => value || '-' },
          { title: 'Owner', dataIndex: 'ownerId', ellipsis: true },
          { title: 'Updated', dataIndex: 'updatedAt', render: formatTime }
        ]}
      />
      <Modal title="New knowledge base" open={open} onCancel={() => setOpen(false)} footer={null}>
        <Form form={form} layout="vertical" onFinish={create} requiredMark={false}>
          <Form.Item name="name" label="Name" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="description" label="Description">
            <Input.TextArea rows={4} />
          </Form.Item>
          <Button type="primary" htmlType="submit">Create</Button>
        </Form>
      </Modal>
    </section>
  );
}

function DocumentsPage({ knowledgeBases, selectedKb }: { knowledgeBases: KnowledgeBase[]; selectedKb?: string }) {
  const [rows, setRows] = useState<DocumentView[]>([]);
  const [kbId, setKbId] = useState<string | undefined>(selectedKb);

  async function load(id = kbId) {
    if (!id) return;
    const docs = await request<DocumentView[]>(`/api/knowledge-bases/${id}/documents`);
    setRows(docs);
  }

  useEffect(() => {
    setKbId(selectedKb);
  }, [selectedKb]);

  useEffect(() => {
    load(kbId);
  }, [kbId]);

  const uploadProps: UploadProps = {
    name: 'file',
    multiple: false,
    showUploadList: false,
    customRequest: async ({ file, onSuccess, onError }) => {
      if (!kbId) return;
      const data = new FormData();
      data.append('file', file as Blob);
      try {
        await request(`/api/knowledge-bases/${kbId}/documents`, { method: 'POST', body: data });
        await load(kbId);
        onSuccess?.('ok');
      } catch (error) {
        onError?.(error as Error);
      }
    }
  };

  return (
    <section className="page">
      <PageTitle icon={<CloudUploadOutlined />} title="Documents" />
      <Flex gap={16} vertical>
        <Select value={kbId} placeholder="Knowledge base" onChange={setKbId} options={knowledgeBases.map((kb) => ({ value: kb.id, label: kb.name }))} />
        <Upload.Dragger {...uploadProps} className="upload-zone">
          <CloudUploadOutlined />
          <p>Upload PDF, TXT or Markdown</p>
        </Upload.Dragger>
        <Table
          rowKey="id"
          dataSource={rows}
          pagination={{ pageSize: 8 }}
          columns={[
            { title: 'File', dataIndex: 'filename' },
            { title: 'Type', dataIndex: 'contentType' },
            { title: 'Size', dataIndex: 'fileSize', render: (value) => `${Math.round(value / 1024)} KB` },
            { title: 'Status', dataIndex: 'status', render: statusTag },
            { title: 'Updated', dataIndex: 'updatedAt', render: formatTime }
          ]}
        />
      </Flex>
    </section>
  );
}

function ChatPage({ knowledgeBases, selectedKb }: { knowledgeBases: KnowledgeBase[]; selectedKb?: string }) {
  const [kbId, setKbId] = useState<string | undefined>(selectedKb);
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [conversationId, setConversationId] = useState<string | undefined>();
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [question, setQuestion] = useState('');
  const [topK, setTopK] = useState(5);
  const [pending, setPending] = useState(false);
  const [lastResult, setLastResult] = useState<ChatResult | null>(null);

  useEffect(() => setKbId(selectedKb), [selectedKb]);
  useEffect(() => { loadConversations(); }, []);

  async function loadConversations() {
    const data = await request<Conversation[]>('/api/chat/conversations');
    setConversations(data);
  }

  async function selectConversation(id: string) {
    setConversationId(id);
    const data = await request<ChatMessage[]>(`/api/chat/conversations/${id}/messages`);
    setMessages(data);
  }

  async function send() {
    if (!kbId || !question.trim()) return;
    const userMessage: ChatMessage = { id: crypto.randomUUID(), conversationId: conversationId || 'new', role: 'USER', content: question, createdAt: new Date().toISOString() };
    const assistantMessage: ChatMessage = { id: crypto.randomUUID(), conversationId: conversationId || 'new', role: 'ASSISTANT', content: '', createdAt: new Date().toISOString() };
    setMessages((prev) => [...prev, userMessage, assistantMessage]);
    setPending(true);
    const asked = question;
    setQuestion('');
    try {
      const result = await streamChat({ conversationId, knowledgeBaseId: kbId, question: asked, topK }, (chunk) => {
        setMessages((prev) => prev.map((item) => item.id === assistantMessage.id ? { ...item, content: item.content + chunk } : item));
      });
      setConversationId(result.conversationId);
      setLastResult(result);
      await loadConversations();
    } catch (error) {
      message.error((error as Error).message);
    } finally {
      setPending(false);
    }
  }

  return (
    <section className="chat-page">
      <Splitter>
        <Splitter.Panel defaultSize={240} min={210} max={320}>
          <div className="chat-side">
            <Select value={kbId} placeholder="Knowledge base" onChange={setKbId} options={knowledgeBases.map((kb) => ({ value: kb.id, label: kb.name }))} />
            <Button block onClick={() => { setConversationId(undefined); setMessages([]); setLastResult(null); }}>New conversation</Button>
            <List
              dataSource={conversations}
              renderItem={(item) => (
                <List.Item className={item.id === conversationId ? 'conversation active' : 'conversation'} onClick={() => selectConversation(item.id)}>
                  <Typography.Text ellipsis>{item.title}</Typography.Text>
                </List.Item>
              )}
            />
          </div>
        </Splitter.Panel>
        <Splitter.Panel>
          <div className="chat-main">
            <div className="messages">
              {messages.map((item) => (
                <div key={item.id} className={`message ${item.role.toLowerCase()}`}>
                  <strong>{item.role === 'USER' ? 'You' : 'InsightAgent'}</strong>
                  <p>{item.content}</p>
                </div>
              ))}
            </div>
            <div className="composer">
              <InputNumber min={1} max={10} value={topK} onChange={(value) => setTopK(value || 5)} />
              <Input.TextArea rows={2} value={question} onChange={(event) => setQuestion(event.target.value)} onPressEnter={(event) => {
                if (!event.shiftKey) {
                  event.preventDefault();
                  send();
                }
              }} />
              <Button type="primary" icon={<PlayCircleOutlined />} loading={pending} onClick={send}>Send</Button>
            </div>
          </div>
        </Splitter.Panel>
        <Splitter.Panel defaultSize={340} min={280} max={440}>
          <div className="citation-pane">
            <Typography.Title level={4}>Citations</Typography.Title>
            {lastResult ? (
              <Space direction="vertical" size={12}>
                <Descriptions size="small" column={1}>
                  <Descriptions.Item label="Latency">{lastResult.latencyMs} ms</Descriptions.Item>
                  <Descriptions.Item label="Tokens">{JSON.stringify(lastResult.tokenUsage)}</Descriptions.Item>
                </Descriptions>
                {lastResult.retrievedChunks.map((chunk) => (
                  <article key={chunk.id} className="chunk">
                    <Tag color="geekblue">[{chunk.citationIndex}] {Number(chunk.score).toFixed(3)}</Tag>
                    <p>{chunk.content}</p>
                  </article>
                ))}
              </Space>
            ) : <Alert type="info" showIcon message="No retrieval yet" />}
          </div>
        </Splitter.Panel>
      </Splitter>
    </section>
  );
}

function ToolsPage() {
  const [rows, setRows] = useState<ToolCallLog[]>([]);
  const [tool, setTool] = useState('getCustomerInfo');
  const [args, setArgs] = useState('{"customerId":"CUST-1001"}');
  const [result, setResult] = useState<unknown>();

  async function load() {
    setRows(await request<ToolCallLog[]>('/api/agent/tool-logs'));
  }

  useEffect(() => { load(); }, []);

  function template(next: string) {
    setTool(next);
    const samples: Record<string, string> = {
      getCustomerInfo: '{"customerId":"CUST-1001"}',
      queryOrderStatus: '{"orderNo":"ORD-2026-0001"}',
      createSupportTicket: '{"summary":"Customer needs invoice correction","priority":"HIGH"}',
      calculateRefundAmount: '{"orderNo":"ORD-2026-0002"}'
    };
    setArgs(samples[next]);
  }

  async function invoke() {
    const data = await request('/api/agent/tools/invoke', { method: 'POST', body: JSON.stringify({ toolName: tool, arguments: JSON.parse(args) }) });
    setResult(data);
    await load();
  }

  return (
    <section className="page">
      <PageTitle icon={<RobotOutlined />} title="Agent Tools" />
      <Row gutter={16}>
        <Col span={9}>
          <Space direction="vertical" className="full">
            <Select value={tool} onChange={template} options={['getCustomerInfo', 'queryOrderStatus', 'createSupportTicket', 'calculateRefundAmount'].map((value) => ({ value, label: value }))} />
            <Input.TextArea rows={7} value={args} onChange={(event) => setArgs(event.target.value)} />
            <Button type="primary" icon={<ApiOutlined />} onClick={invoke}>Invoke</Button>
            {result ? <pre className="json-view">{JSON.stringify(result, null, 2)}</pre> : null}
          </Space>
        </Col>
        <Col span={15}>
          <Table rowKey="id" dataSource={rows} pagination={{ pageSize: 8 }} columns={[
            { title: 'Tool', dataIndex: 'toolName' },
            { title: 'OK', dataIndex: 'success', render: (value) => value ? <Tag color="green">OK</Tag> : <Tag color="red">ERR</Tag> },
            { title: 'Latency', dataIndex: 'latencyMs', render: (value) => `${value} ms` },
            { title: 'Time', dataIndex: 'createdAt', render: formatTime }
          ]} />
        </Col>
      </Row>
    </section>
  );
}

function EvalPage({ knowledgeBases, selectedKb }: { knowledgeBases: KnowledgeBase[]; selectedKb?: string }) {
  const [kbId, setKbId] = useState<string | undefined>(selectedKb);
  const [datasets, setDatasets] = useState<EvalDataset[]>([]);
  const [summary, setSummary] = useState<EvalSummary | null>(null);
  const [form] = Form.useForm();

  useEffect(() => setKbId(selectedKb), [selectedKb]);
  useEffect(() => { load(kbId); }, [kbId]);

  async function load(id = kbId) {
    if (!id) return;
    setDatasets(await request<EvalDataset[]>(`/api/evals/datasets?knowledgeBaseId=${id}`));
  }

  async function add(values: { question: string; expectedAnswer: string; keywords: string }) {
    if (!kbId) return;
    await request('/api/evals/datasets', {
      method: 'POST',
      body: JSON.stringify({
        knowledgeBaseId: kbId,
        question: values.question,
        expectedAnswer: values.expectedAnswer,
        expectedCitationKeywords: values.keywords.split(',').map((item) => item.trim()).filter(Boolean)
      })
    });
    form.resetFields();
    await load(kbId);
  }

  async function run() {
    if (!kbId) return;
    setSummary(await request<EvalSummary>('/api/evals/runs', { method: 'POST', body: JSON.stringify({ knowledgeBaseId: kbId }) }));
  }

  return (
    <section className="page">
      <PageTitle icon={<ExperimentOutlined />} title="Evaluation" action={<Button type="primary" onClick={run}>Run</Button>} />
      <Select value={kbId} placeholder="Knowledge base" onChange={setKbId} options={knowledgeBases.map((kb) => ({ value: kb.id, label: kb.name }))} />
      <Row gutter={16} className="section-row">
        <Col span={8}>
          <Form form={form} layout="vertical" onFinish={add} requiredMark={false}>
            <Form.Item name="question" label="Question" rules={[{ required: true }]}><Input.TextArea rows={3} /></Form.Item>
            <Form.Item name="expectedAnswer" label="Expected answer" rules={[{ required: true }]}><Input /></Form.Item>
            <Form.Item name="keywords" label="Citation keywords" rules={[{ required: true }]}><Input placeholder="keyword1, keyword2" /></Form.Item>
            <Button htmlType="submit" icon={<PlusOutlined />}>Add sample</Button>
          </Form>
        </Col>
        <Col span={16}>
          <Table rowKey="id" dataSource={datasets} pagination={{ pageSize: 5 }} columns={[
            { title: 'Question', dataIndex: 'question' },
            { title: 'Keywords', dataIndex: 'expectedCitationKeywords', render: (values: string[]) => values.map((v) => <Tag key={v}>{v}</Tag>) }
          ]} />
        </Col>
      </Row>
      {summary ? (
        <div className="eval-result">
          <Row gutter={16}>
            <Col span={8}><Statistic title="Citation rate" value={summary.citationRate * 100} suffix="%" precision={1} /></Col>
            <Col span={8}><Statistic title="Keyword hit rate" value={summary.keywordHitRate * 100} suffix="%" precision={1} /></Col>
            <Col span={8}><Statistic title="Average latency" value={summary.avgLatencyMs} suffix="ms" precision={0} /></Col>
          </Row>
          <Table rowKey="id" dataSource={summary.results} pagination={{ pageSize: 5 }} columns={[
            { title: 'Question', dataIndex: 'question' },
            { title: 'Citation', dataIndex: 'hasCitation', render: (value) => value ? <Tag color="green">yes</Tag> : <Tag color="red">no</Tag> },
            { title: 'Latency', dataIndex: 'latencyMs', render: (value) => `${value} ms` },
            { title: 'Answer', dataIndex: 'answer', ellipsis: true }
          ]} />
        </div>
      ) : null}
    </section>
  );
}

function MetricsPage() {
  const [metrics, setMetrics] = useState<{ meterCount: number; meters: string[] }>();
  const [modelLogs, setModelLogs] = useState<Record<string, unknown>[]>([]);
  const [toolLogs, setToolLogs] = useState<ToolCallLog[]>([]);

  async function load() {
    setMetrics(await request<{ meterCount: number; meters: string[] }>('/api/observability/metrics'));
    setModelLogs(await request<Record<string, unknown>[]>('/api/observability/model-logs'));
    setToolLogs(await request<ToolCallLog[]>('/api/observability/tool-logs'));
  }

  useEffect(() => { load(); }, []);

  const insightMeters = useMemo(() => metrics?.meters.filter((name) => name.startsWith('insight.')) || [], [metrics]);

  return (
    <section className="page">
      <PageTitle icon={<BarChartOutlined />} title="System Metrics" action={<Button onClick={load}>Refresh</Button>} />
      <Row gutter={16}>
        <Col span={6}><Statistic title="Meters" value={metrics?.meterCount || 0} /></Col>
        <Col span={18}><Progress percent={Math.min(100, insightMeters.length * 14)} showInfo={false} strokeColor="#16825d" /></Col>
      </Row>
      <Typography.Title level={4}>Insight meters</Typography.Title>
      <Space wrap>{insightMeters.map((name) => <Tag key={name} color="blue">{name}</Tag>)}</Space>
      <Typography.Title level={4}>Model calls</Typography.Title>
      <Table rowKey={(row) => String(row.id)} dataSource={modelLogs} pagination={{ pageSize: 5 }} columns={[
        { title: 'Operation', dataIndex: 'operation' },
        { title: 'Latency', dataIndex: 'latencyMs', render: (value) => `${value} ms` },
        { title: 'Prompt logged', dataIndex: 'promptLogged', render: (value) => value ? <Tag color="orange">on</Tag> : <Tag>off</Tag> },
        { title: 'Time', dataIndex: 'createdAt', render: formatTime }
      ]} />
      <Typography.Title level={4}>Tool calls</Typography.Title>
      <Table rowKey="id" dataSource={toolLogs} pagination={{ pageSize: 5 }} columns={[
        { title: 'Tool', dataIndex: 'toolName' },
        { title: 'Status', dataIndex: 'success', render: (value) => value ? <Tag color="green">OK</Tag> : <Tag color="red">ERR</Tag> },
        { title: 'Latency', dataIndex: 'latencyMs', render: (value) => `${value} ms` }
      ]} />
    </section>
  );
}

function PageTitle({ icon, title, action }: { icon: ReactNode; title: string; action?: ReactNode }) {
  return (
    <div className="page-title">
      <Space>{icon}<Typography.Title level={2}>{title}</Typography.Title></Space>
      {action}
    </div>
  );
}

function formatTime(value: string) {
  return value ? new Date(value).toLocaleString() : '-';
}

function statusTag(value: string) {
  const color = value === 'EMBEDDED' ? 'green' : value === 'FAILED' ? 'red' : value === 'PARSING' ? 'gold' : 'blue';
  return <Tag color={color}>{value}</Tag>;
}
