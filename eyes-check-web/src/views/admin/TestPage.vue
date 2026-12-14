<template>
  <div class="layout-container">
    <!-- 左侧侧边栏 -->
    <aside class="sidebar">
      <!-- 功能菜单 -->
      <div class="nav-menu">
        <!-- 新对话按钮 -->
        <div class="nav-item" @click="startNewChat">
          <PlusOutlined class="icon-gap" /> 新对话
        </div>
      </div>

      <!-- 历史记录列表区域 -->
      <div class="history-section">
        <div class="history-title">历史记录</div>
        <div class="history-list">
          <div
            v-for="item in historyList"
            :key="item.id"
            class="history-item"
            :class="{ active: currentSessionId === item.id }"
            @click="loadHistorySession(item)"
          >
            <div class="history-text">
              <MessageOutlined class="icon-gap-small" />
              <span class="text-ellipsis">{{ item.title }}</span>
            </div>
            <!-- 删除按钮，使用 .stop 阻止冒泡 -->
            <div class="delete-btn" @click.stop="deleteHistorySession(item.id)">
              <DeleteOutlined />
            </div>
          </div>

          <!-- 空状态提示 -->
          <div v-if="historyList.length === 0" class="empty-history">
            暂无历史记录
          </div>
        </div>
      </div>
    </aside>

    <!-- 右侧主内容区 -->
    <main class="chat-main">
      <!-- 顶部标题栏 -->
      <header class="chat-header">
        <div class="header-info">
          <h3>列控巡检AI助手铁铁</h3>
          <span class="status-dot"></span>
          <span class="status-text">在线</span>
        </div>
        <div class="header-actions">
          <!-- 仅清空当前屏显示，不影响历史 -->
          <a-tooltip title="清空当前屏幕">
            <a-button type="text" shape="circle" @click="clearCurrentScreen">
              <template #icon><ClearOutlined /></template>
            </a-button>
          </a-tooltip>
        </div>
      </header>

      <!-- 消息列表区域 -->
      <div class="messages-area" ref="chatContainerRef">
        <div
          v-for="msg in chatList"
          :key="msg.id"
          class="message-row"
          :class="{ 'message-user': msg.role === 'user', 'message-ai': msg.role === 'ai' }"
        >
          <!-- 头像 -->
          <div class="avatar-wrapper">
            <a-avatar v-if="msg.role === 'ai'" style="background-color: #ffffff; color: #1677ff; box-shadow: 0 2px 8px rgba(0,0,0,0.1)">
              <template #icon><RobotOutlined /></template>
            </a-avatar>
            <a-avatar v-else style="background-color: orange;">
              {{authStore.user?.userName || 'User'}}
            </a-avatar>
          </div>

          <!-- 气泡内容 -->
          <div class="content-wrapper">
            <div
              v-if="msg.role === 'ai'"
              class="message-bubble markdown-body"
              :class="{ 'typing-cursor': msg.isTyping }"
              v-html="renderMarkdown(msg.content)"
            ></div>
            <div v-else class="message-bubble">
              {{ msg.content }}
            </div>
            <div class="message-meta">{{ msg.time }}</div>
          </div>
        </div>

        <div v-if="loading" class="message-row message-ai">
          <div class="avatar-wrapper">
            <a-avatar style="background-color: #ffffff; color: #1677ff; box-shadow: 0 2px 8px rgba(0,0,0,0.1)">
              <template #icon><RobotOutlined /></template>
            </a-avatar>
          </div>
          <div class="content-wrapper">
            <div class="message-bubble loading-bubble">
              <LoadingOutlined /> 正在思考...
            </div>
          </div>
        </div>
      </div>

      <!-- 底部输入区域 -->
      <footer class="input-section">
        <div class="input-container">
          <a-textarea
            v-model:value="inputValue"
            placeholder="请输入您的问题... (Enter 发送)"
            :auto-size="{ minRows: 1, maxRows: 5 }"
            @keydown="handleKeydown"
            :bordered="false"
            class="custom-textarea"
          />
          <div class="input-actions">
            <a-button
              type="primary"
              shape="circle"
              size="large"
              :disabled="!inputValue.trim() || loading || isStreaming"
              @click="handleSend"
            >
              <template #icon><SendOutlined /></template>
            </a-button>
          </div>
        </div>
        <div class="footer-tip">AI生成的内容可能不准确，请核对重要信息。</div>
      </footer>
    </main>
  </div>
</template>

<script setup>
//@ts-nocheck
import { ref, reactive, nextTick, onMounted } from 'vue';
import {
  SendOutlined,
  RobotOutlined,
  DeleteOutlined,
  LoadingOutlined,
  PlusOutlined,
  MessageOutlined,
  ClearOutlined
} from '@ant-design/icons-vue';
import { message, Modal } from 'ant-design-vue'; // 引入 Modal 用于删除确认
import { useAuthStore } from '@/stores/authStore.js'

import MarkdownIt from 'markdown-it';
import hljs from 'highlight.js';
import 'highlight.js/styles/atom-one-light.css';

const authStore = useAuthStore()
const API_URL = 'https://api.deepseek.com/chat/completions';
const API_KEY = import.meta.env.VITE_DEEPSEEK_API_KEY;

// --- Markdown 配置 ---
const md = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true,
  highlight: function (str, lang) {
    if (lang && hljs.getLanguage(lang)) {
      try {
        return `<pre class="hljs"><code>${hljs.highlight(str, { language: lang, ignoreIllegals: true }).value}</code></pre>`;
      } catch (__) {}
    }
    return `<pre class="hljs"><code>${md.utils.escapeHtml(str)}</code></pre>`;
  }
});
const renderMarkdown = (content) => (!content ? '' : md.render(content));


// --- 状态数据 ---
const inputValue = ref('');
const loading = ref(false);
const isStreaming = ref(false);
const chatContainerRef = ref(null);

// 默认的欢迎语
const initialGreeting = {
  id: 'greeting', // 固定ID方便识别
  role: 'ai',
  content: '你好！我是你的 AI 助手铁铁，我可以帮你解答高铁列控相关问题。',
  time: new Date().toLocaleTimeString(),
  isTyping: false
};

// 当前显示的对话列表
const chatList = reactive([ { ...initialGreeting } ]);
// 历史记录列表
const historyList = ref([]);
// 当前会话 ID (null 代表这是一个还没保存过的新会话)
const currentSessionId = ref(null);

//Api方法


// --- 核心逻辑：历史记录管理 ---
// 1. 开启新对话
const startNewChat = () => {
  if (isStreaming.value) {
    message.warning('请等待当前回答生成结束');
    return;
  }

  // 如果当前对话有实质内容（不仅仅是欢迎语），则先保存
  saveCurrentSession();

  // 重置视图
  chatList.splice(0, chatList.length, { ...initialGreeting });
  currentSessionId.value = null; // 重置为新会话状态

  // 滚动到底部
  scrollToBottom();
};

// 2. 保存当前会话到历史记录
const saveCurrentSession = () => {
  // 过滤条件：只有当对话数量大于1（意味着用户发过言）才保存
  if (chatList.length <= 1) return;

  // 生成标题：取第一条用户消息的前10个字
  const firstUserMsg = chatList.find(m => m.role === 'user');
  const title = firstUserMsg ? firstUserMsg.content.substring(0, 12) + (firstUserMsg.content.length > 12 ? '...' : '') : '未命名对话';

  // 准备要保存的数据对象 (必须深拷贝 chatList)
  const sessionData = {
    id: currentSessionId.value || Date.now(), // 如果是旧会话用旧ID，否则生成新ID
    title: title,
    messages: JSON.parse(JSON.stringify(chatList)), // 深拷贝防止引用关联
    timestamp: new Date()
  };

  if (currentSessionId.value) {
    // 如果是更新已有历史记录
    const index = historyList.value.findIndex(h => h.id === currentSessionId.value);
    if (index !== -1) {
      historyList.value[index] = sessionData;
    } else {
      historyList.value.unshift(sessionData);
    }
  } else {
    // 如果是全新保存
    historyList.value.unshift(sessionData);
    // 保存后，当前会话就变成了"已有ID的会话"
    currentSessionId.value = sessionData.id;
  }
};

// 3. 加载历史会话
const loadHistorySession = (session) => {
  if (isStreaming.value) return;

  // 切换前，先保存当前正在进行的会话（如果有内容）
  if (currentSessionId.value !== session.id) {
    saveCurrentSession();
  }

  // 加载选中会话
  currentSessionId.value = session.id;
  // 深拷贝赋值给 chatList
  chatList.splice(0, chatList.length, ...JSON.parse(JSON.stringify(session.messages)));

  scrollToBottom();
};

// 4. 删除历史会话
const deleteHistorySession = (id) => {
  Modal.confirm({
    title: '确认删除',
    content: '删除后该对话记录无法恢复，确认删除吗？',
    onOk() {
      // 从列表中移除
      const index = historyList.value.findIndex(h => h.id === id);
      if (index !== -1) {
        historyList.value.splice(index, 1);
      }

      // 如果删除的是当前正在展示的会话，则重置当前视图
      if (currentSessionId.value === id) {
        chatList.splice(0, chatList.length, { ...initialGreeting });
        currentSessionId.value = null;
      }
      message.success('删除成功');
    }
  });
};

// 清空当前屏幕 (不删除历史，只清屏)
const clearCurrentScreen = () => {
  if (isStreaming.value) return;
  chatList.splice(0, chatList.length, { ...initialGreeting });
  // 如果这是一个已保存的会话，清空意味着更新该会话为空，这里逻辑看需求
  // 简单处理：清屏后视作新会话
  currentSessionId.value = null;
  message.success('屏幕已清空');
};


// --- 消息发送与 API 逻辑 (保持原逻辑，增加自动保存) ---

const scrollToBottom = async () => {
  await nextTick();
  if (chatContainerRef.value) {
    chatContainerRef.value.scrollTop = chatContainerRef.value.scrollHeight;
  }
};

const handleSend = async () => {
  const text = inputValue.value.trim();
  if (!text) return;

  chatList.push({
    id: Date.now(),
    role: 'user',
    content: text,
    time: new Date().toLocaleTimeString()
  });

  inputValue.value = '';
  loading.value = true;
  scrollToBottom();

  try {
    await streamAiChat(text);
  } catch (error) {
    console.error('Chat error:', error);
    message.error('请求失败，请稍后重试');
    loading.value = false;
    isStreaming.value = false;
  }
};

const streamAiChat = async (userChat) => {
  const requestBody = {
    model: "deepseek-chat",
    messages: [
      { role: "system", content: "你是一个高铁列控巡检的助手你叫做铁铁，请使用 Markdown 格式回复，代码请使用代码块。" },
      // 实际场景建议把最近几条 chatList 转换格式传给 API 以保持上下文
      { role: "user", content: userChat },
    ],
    stream: true,
    temperature: 0.7
  };

  const response = await fetch(API_URL, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${API_KEY}`
    },
    body: JSON.stringify(requestBody)
  });

  if (!response.ok) throw new Error(`HTTP error! status: ${response.status}`);

  loading.value = false;
  isStreaming.value = true;

  const aiMessage = reactive({
    id: Date.now() + 1,
    role: 'ai',
    content: '',
    time: new Date().toLocaleTimeString(),
    isTyping: true
  });
  chatList.push(aiMessage);
  await scrollToBottom();

  const reader = response.body.getReader();
  const decoder = new TextDecoder('utf-8');
  let buffer = '';

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    const chunk = decoder.decode(value, { stream: true });
    buffer += chunk;
    const lines = buffer.split('\n');
    buffer = lines.pop();

    for (const line of lines) {
      const trimmedLine = line.trim();
      if (!trimmedLine.startsWith('data: ')) continue;
      const jsonStr = trimmedLine.replace('data: ', '');
      if (jsonStr === '[DONE]') continue;
      try {
        const json = JSON.parse(jsonStr);
        const contentDelta = json.choices[0]?.delta?.content || '';
        if (contentDelta) {
          aiMessage.content += contentDelta;
          scrollToBottom();
        }
      } catch (e) {}
    }
  }
  aiMessage.isTyping = false;
  isStreaming.value = false;

  // 回答结束后，自动保存当前状态到历史记录 (即时更新)
  saveCurrentSession();
};

const handleKeydown = (e) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault();
    if (!loading.value && !isStreaming.value) handleSend();
  }
};

onMounted(() => {
  scrollToBottom();
});
</script>

<style scoped>
/* --- 布局保持不变 --- */
.layout-container {
  display: flex;
  height: 90vh;
  width: 100%;
  background-color: #f5f7fa;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, 'Noto Sans', sans-serif;
}

/* 侧边栏样式优化 */
.sidebar {
  width: 260px;
  background-color: #ffffff;
  border-right: 1px solid #eef0f5;
  display: flex;
  flex-direction: column;
  padding: 16px;
  flex-shrink: 0;
  gap: 20px; /* 菜单和历史之间的间距 */
}

.nav-menu {
  flex-shrink: 0;
}

.nav-item {
  padding: 12px 16px;
  background-color: #1677ff;
  color: white;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  font-weight: 500;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(22, 119, 255, 0.2);
}
.nav-item:hover { background-color: #4096ff; }
.nav-item:active { transform: scale(0.98); }
.icon-gap { margin-right: 8px; }

/* 历史记录区域 */
.history-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden; /* 确保内部列表滚动 */
}

.history-title {
  font-size: 12px;
  color: #999;
  margin-bottom: 10px;
  padding-left: 4px;
}

.history-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.history-item {
  padding: 10px 12px;
  border-radius: 6px;
  cursor: pointer;
  color: #333;
  font-size: 14px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  transition: background-color 0.2s;
  position: relative;
}

.history-item:hover { background-color: #f5f5f5; }
.history-item.active { background-color: #e6f7ff; color: #1677ff; }

.history-text {
  display: flex;
  align-items: center;
  flex: 1;
  overflow: hidden;
}

.icon-gap-small { margin-right: 8px; font-size: 14px; color: #888; }
.active .icon-gap-small { color: #1677ff; }

.text-ellipsis {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 删除按钮，默认隐藏，hover显示 */
.delete-btn {
  display: none;
  padding: 4px;
  color: #999;
  border-radius: 4px;
}
.delete-btn:hover { color: #ff4d4f; background: rgba(0,0,0,0.05); }
.history-item:hover .delete-btn { display: block; }

.empty-history {
  text-align: center;
  color: #ccc;
  font-size: 12px;
  margin-top: 20px;
}

/* Chat Main */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  position: relative;
  background-color: #f5f7fa;
}

.chat-header {
  height: 64px;
  padding: 0 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(0,0,0,0.05);
  position: sticky;
  top: 0;
  z-index: 10;
}
.header-info { display: flex; align-items: center; gap: 10px; }
.header-info h3 { margin: 0; font-size: 16px; font-weight: 600; }
.status-dot { width: 8px; height: 8px; background-color: #52c41a; border-radius: 50%; }
.status-text { font-size: 12px; color: #999; }

/* 消息列表 */
.messages-area {
  flex: 1;
  overflow-y: auto;
  padding: 24px 20%;
  display: flex;
  flex-direction: column;
  gap: 24px;
  scroll-behavior: smooth;
}

@media (max-width: 1200px) { .messages-area { padding: 24px 10%; } }
@media (max-width: 768px) {
  .sidebar { display: none; }
  .messages-area { padding: 24px 16px; }
}

.message-row { display: flex; gap: 16px; align-items: flex-start; }
.message-user { flex-direction: row-reverse; }
.avatar-wrapper { flex-shrink: 0; margin-top: 4px; }
.content-wrapper { max-width: 70%; display: flex; flex-direction: column; }
.message-user .content-wrapper { align-items: flex-end; }

/* 气泡 */
.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 15px;
  line-height: 1.6;
  word-wrap: break-word;
  position: relative;
}
.message-ai .message-bubble {
  background-color: #ffffff;
  color: #333;
  border: 1px solid #ebeef5;
  border-top-left-radius: 2px;
  box-shadow: 0 2px 6px rgba(0,0,0,0.02);
}
.message-user .message-bubble {
  background-color: #1677ff;
  color: #ffffff;
  border-top-right-radius: 2px;
  box-shadow: 0 2px 6px rgba(22, 119, 255, 0.2);
  white-space: pre-wrap;
}
.loading-bubble { color: #999 !important; font-style: italic; }
.message-meta { font-size: 12px; color: #ccc; margin-top: 6px; }

/* 底部 */
.input-section {
  padding: 24px 20%;
  background: linear-gradient(to top, #f5f7fa 80%, rgba(245, 247, 250, 0));
  flex-shrink: 0;
}
@media (max-width: 1200px) { .input-section { padding: 24px 10%; } }
@media (max-width: 768px) { .input-section { padding: 16px; } }

.input-container {
  background: #ffffff;
  border-radius: 16px;
  padding: 12px 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  border: 1px solid #ebeef5;
  display: flex;
  align-items: flex-end;
  gap: 12px;
  transition: box-shadow 0.3s;
}
.input-container:focus-within {
  box-shadow: 0 4px 24px rgba(22, 119, 255, 0.15);
  border-color: #1677ff;
}
.custom-textarea { font-size: 15px; resize: none; padding: 8px 0; }
.custom-textarea:focus { box-shadow: none; }
.footer-tip { text-align: center; font-size: 12px; color: #b0b0b0; margin-top: 12px; }

/* 光标 */
.typing-cursor::after {
  content: '';
  display: inline-block;
  width: 4px;
  height: 14px;
  background-color: #1677ff;
  margin-left: 4px;
  vertical-align: middle;
  animation: blink 1s infinite;
}
@keyframes blink { 0%, 100% { opacity: 1; } 50% { opacity: 0; } }
</style>

<style>
.markdown-body { color: #24292f; font-size: 15px; }
.markdown-body p { margin-bottom: 12px; }
.markdown-body p:last-child { margin-bottom: 0; }
.markdown-body ul, .markdown-body ol { padding-left: 24px; margin-bottom: 12px; }
.markdown-body li { list-style: disc; }
.markdown-body ol li { list-style: decimal; }
.markdown-body pre { background-color: #f6f8fa; border-radius: 8px; padding: 12px; overflow-x: auto; margin: 12px 0; border: 1px solid #eef0f5; }
.markdown-body code { font-family: 'SFMono-Regular', Consolas, 'Liberation Mono', Menlo, Courier, monospace; font-size: 13px; }
.markdown-body :not(pre) > code { background-color: rgba(175, 184, 193, 0.2); padding: 2px 4px; border-radius: 4px; color: #24292f; }
.markdown-body h1, .markdown-body h2, .markdown-body h3 { font-weight: 600; margin-top: 24px; margin-bottom: 12px; line-height: 1.25; }
.markdown-body h1 { font-size: 1.5em; border-bottom: 1px solid #eaecef; padding-bottom: 0.3em; }
.markdown-body h2 { font-size: 1.3em; }
.markdown-body blockquote { border-left: 4px solid #dfe2e5; color: #6a737d; padding-left: 16px; margin: 12px 0; }
.markdown-body table { border-collapse: collapse; width: 100%; margin-bottom: 12px; }
.markdown-body th, .markdown-body td { border: 1px solid #d0d7de; padding: 6px 13px; }
.markdown-body th { background-color: #f6f8fa; }
</style>
