<template>
  <div class="layout-container">
    <!-- 左侧侧边栏 -->
    <aside class="sidebar">
      <!-- 功能菜单 -->
      <div class="nav-menu">
        <!-- 新对话按钮 -->
        <button type="button" class="nav-item" @click="startNewChat">
          <PlusOutlined class="icon-gap" />
          新对话
        </button>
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
            @click="fetchSessionDetail(item.id)"
          >
            <div class="history-text">
              <MessageOutlined class="icon-gap-small" />
              <span class="text-ellipsis">{{ item.title }}</span>
            </div>
            <div class="delete-btn" @click.stop="deleteHistorySession(item.id)">
              <DeleteOutlined />
            </div>
          </div>
          <!-- 空状态提示 -->
          <div v-if="historyList.length === 0" class="empty-history">暂无历史记录</div>
        </div>
      </div>
    </aside>

    <!-- 右侧主内容区 -->
    <main class="chat-main">
      <!-- 顶部标题栏 -->
      <header class="chat-header">
        <div class="header-info">
          <h3>轻轨灵眸 · AI 列控助手</h3>
          <span class="status-dot"></span>
          <span class="status-text">在线</span>
        </div>
        <div class="header-actions">
          <!-- 仅清空当前屏显示，不影响历史 -->
          <a-tooltip title="清空当前屏幕">
            <a-button type="text" shape="circle" @click="clearCurrentScreen">
              <template #icon>
                <ClearOutlined />
              </template>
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
          :class="{ 'message-user': msg.role === 'user', 'message-ai': msg.role === 'assistant' }"
        >
          <!-- 头像 -->
          <div class="avatar-wrapper">
            <a-avatar
              v-if="msg.role === 'assistant'"
              style="
                background-color: #ffffff;
                color: #1677ff;
                box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
              "
            >
              <template #icon>
                <RobotOutlined />
              </template>
            </a-avatar>
            <a-avatar v-else style="background-color: #25272b">
              {{ authStore.user?.userName || 'User' }}
            </a-avatar>
          </div>

          <!-- 气泡内容 -->
          <div class="content-wrapper">
            <div
              v-if="msg.role === 'assistant'"
              class="message-bubble markdown-body"
              :class="{ 'typing-cursor': msg.isTyping }"
              v-html="renderMarkdown(msg.content)"
            ></div>
            <div v-else class="message-bubble">
              {{ msg.content }}
            </div>
            <!--            <div class="message-meta">{{ msg.time }}</div>-->
          </div>
        </div>

        <div v-if="loading" class="message-row message-ai">
          <div class="avatar-wrapper">
            <a-avatar
              style="
                background-color: #ffffff;
                color: #1677ff;
                box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
              "
            >
              <template #icon>
                <RobotOutlined />
              </template>
            </a-avatar>
          </div>
          <div class="content-wrapper">
            <div class="message-bubble loading-bubble">
              <LoadingOutlined />
              正在思考...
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
              <template #icon>
                <SendOutlined />
              </template>
            </a-button>
          </div>
        </div>
        <div class="footer-tip">AI生成的内容可能不准确，请核对重要信息。</div>
      </footer>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, nextTick, onMounted } from 'vue'
import {
  SendOutlined,
  RobotOutlined,
  DeleteOutlined,
  LoadingOutlined,
  PlusOutlined,
  MessageOutlined,
  ClearOutlined,
} from '@ant-design/icons-vue'
import { message, Modal } from 'ant-design-vue' // 引入 Modal 用于删除确认
import { useAuthStore } from '@/stores/authStore.js'
import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js'
import 'highlight.js/styles/atom-one-light.css'
import { deleteChatHistory, getChatHistory, getChatIds } from '@/api/aIliaotianjiekou.js'
import { md5 } from 'js-md5'
import { fetchStream } from '@/streamRequest.js'

interface ChatMessage {
  id?: string
  role: 'user' | 'assistant' | string
  content: string
  time?: string
  isTyping?: boolean
}

interface HistoryItem {
  id: string
  title: string
}

const authStore = useAuthStore()
//获取用户信息

// --- Markdown 配置 ---
const md = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true,
  highlight: function (str, lang) {
    if (lang && hljs.getLanguage(lang)) {
      try {
        return `<pre class="hljs"><code>${
          hljs.highlight(str, {
            language: lang,
            ignoreIllegals: true,
          }).value
        }</code></pre>`
      } catch (__) {}
    }
    return `<pre class="hljs"><code>${md.utils.escapeHtml(str)}</code></pre>`
  },
})
const renderMarkdown = (content) => (!content ? '' : md.render(content))

// --- 状态数据 ---
const inputValue = ref('')
const loading = ref(false)
const isStreaming = ref(false)
const chatContainerRef = ref(null)

// 默认的欢迎语
const initialGreeting: ChatMessage = {
  id: 'greeting',
  role: 'assistant',
  content: '你好！我是你的 AI 助手轻轨灵眸，我可以帮你解答高铁列控相关问题。',
  isTyping: false,
}

// 当前显示的对话列表
const chatList = reactive<ChatMessage[]>([{ ...initialGreeting }])
// 历史记录列表
const historyList = ref<HistoryItem[]>([])
// 当前会话 ID (null 代表这是一个还没保存过的新会话)
const currentSessionId = ref<string | null>(null)

//Api方法
//#region 加载历史记录
//加载历史数据的方法（第一个问题的题目）
const chatIds = ref<string[]>([])
const getHistoryListCode = async () => {
  try {
    const res = await getChatIds({
      type: 'chat',
    })
    if (res.data.code === 200) {
      chatIds.value = Array.isArray(res.data.data) ? (res.data.data as string[]) : []
      return true
    } else if(res.data.code === 201) {
      message.success('有什么需要帮助的？')
    } else {
      message.error('对话id列表失败' + res.data.message)
      return false
    }
  } catch (error) {
    console.error('获取对话ID列表失败:', error)
    message.error('获取对话ID列表失败')
    return false
  }
}

//获取历史记录
const fetchHistoryList = async () => {
  // 确保 chatIds 有数据
  if (!chatIds.value || chatIds.value.length === 0) {
    console.log('没有可用的对话ID')
    return []
  }
  // 清空历史记录，避免重复添加
  historyList.value = []

  for (const item of chatIds.value) {
    try {
      const response = await getChatHistory({
        type: 'chat',
        chatId: item,
      })
      // 提取内部数据，可以根据实际需求调整
      const extractedData = {
        id: item,
        title: response.data.data[0].content,
      }
      historyList.value.push(extractedData)
    } catch (error) {
      console.error(`处理 ${item} 时出错:`, error)
    }
  }
  return historyList.value
}

//获取历史记录
onMounted(async () => {
  // 先获取ID列表，等待完成后再获取历史记录
  const success = await getHistoryListCode()
  if (success) {
    await fetchHistoryList()
  }
})
//#endregion
//获取选中的会话的内容
const fetchSessionDetail = async (id: string) => {
  if (isStreaming.value) return message.warning('请等待回答生成完毕')
  if (currentSessionId.value === id) return
  try {
    const res = await getChatHistory({
      type: 'chat',
      chatId: id,
    })
    if (res.data.code === 200) {
      //切换到当前的currentSessionId
      currentSessionId.value = id
      // 替换聊天记录（将chatlist中的数据全部替换成新的数据）
      console.log('历史记录', res.data.data)
      const sessionMessages = Array.isArray(res.data.data)
        ? (res.data.data as ChatMessage[])
        : []
      chatList.splice(0, chatList.length, ...sessionMessages)
      scrollToBottom()
    }
  } catch (e) {
    message.error('加载会话失败')
  }
}

//删除会话
const deleteHistorySession = (id) => {
  Modal.confirm({
    title: '确认删除',
    content: '确认删除该条历史记录吗？',
    cancelText:'取消',
    okText:'确认',
    onOk: async () => {
      try {
        //todo替换成删除的接口
        const res = await deleteChatHistory({
          type: 'chat',
          chatId: id,
        })
        //删除会话成功
        if (res.data.code === 200) {
          // 先获取ID列表，等待完成后再获取历史记录
          //刷新列表
          const success = await getHistoryListCode()
          if (success) {
            await fetchHistoryList()
          }
          // 如果删除的是当前选中的
          if (currentSessionId.value === id) {
            //创建一个新的会话
            startNewChat()
          }
          message.success('删除成功')
        } else {
          message.error('会话删除失败')
        }
      } catch (e) {
        message.error('删除失败')
      }
    },
  })
}

onMounted(() => {
  startNewChat()
})

// --- 核心逻辑：历史记录管理 ---
// 1. 开启新对话
const startNewChat = () => {
  if (isStreaming.value) {
    message.warning('请等待当前回答生成结束')
    return
  }
  // 重置视图
  chatList.splice(0, chatList.length, { ...initialGreeting })
  currentSessionId.value = null // 重置为新会话状态
  currentSessionId.value = createNewId()
  // 滚动到底部
  scrollToBottom()
}

// 清空当前屏幕 (不删除历史，只清屏)
const clearCurrentScreen = () => {
  if (isStreaming.value) return
  chatList.splice(0, chatList.length, { ...initialGreeting })
  // 如果这是一个已保存的会话，清空意味着更新该会话为空，这里逻辑看需求
  // 简单处理：清屏后视作新会话
  currentSessionId.value = null
  message.success('屏幕已清空')
}

// --- 消息发送与 API 逻辑 (保持原逻辑，增加自动保存) ---
const scrollToBottom = async () => {
  await nextTick()
  if (chatContainerRef.value) {
    chatContainerRef.value.scrollTop = chatContainerRef.value.scrollHeight
  }
}

const handleKeydown = (e) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    if (!loading.value && !isStreaming.value) handleSend()
  }
}

const createNewId = () => {
  const unId = `${Date.now()}_${Math.floor(Math.random() * 1000)}`
  return md5(unId).substring(8, 24)
}

// 发送消息 (连接后端)
async function handleSend() {
  //获取用户输入的信息
  const text = inputValue.value.trim()
  if (!text) return
  // 1. UI 立即上屏用户消息
  chatList.push({
    role: 'user',
    content: text,
  })

  inputValue.value = ''
  loading.value = true
  scrollToBottom()
  try {
    // 2. 请求后端
    // 2. 使用原生 fetch 请求后端
    const response = await fetchStream(`/ai/chat`, currentSessionId.value, text)
    loading.value = false
    isStreaming.value = true

    // 3. 准备 AI 消息气泡
    const aiMessage = reactive({
      role: 'assistant',
      content: '',
      time: new Date().toLocaleTimeString(),
      isTyping: true,
    })
    chatList.push(aiMessage)
    scrollToBottom()

    // 4. 处理流
    const reader = response.body.getReader()
    //解码器（我们获取到的流式数据是一个一个的类型化数组，我们要用解码器去读取其中的数据）
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      const chunk = decoder.decode(value, { stream: true })
      buffer += chunk
      const lines = buffer.split('\n')
      buffer = lines.pop()

      for (const line of lines) {
        //去除字符串 line 两端的空白字符，并将结果赋值给新常量 trimmedLine。
        const trimmedLine = line.trim()
        if (!trimmedLine.startsWith('data:')) continue

        const data = trimmedLine.substring(5).trim() // 去掉 'data:'

        if (data === '[DONE]') {
          console.log('流式响应结束')
          break
        }
        if (!data) continue // 跳过空数据
        // 直接作为文本内容处理
        console.log('接收到内容:', data)
        aiMessage.content += data
        scrollToBottom()
      }
    }
    aiMessage.isTyping = false
    isStreaming.value = false
    // 再次刷新列表以更新“最新时间”或标题
    const success = await getHistoryListCode()
    if (success) {
      await fetchHistoryList()
    }
  } catch (error) {
    console.error(error)
    message.error('请求失败')
    loading.value = false
    isStreaming.value = false
  }
}

onMounted(() => {
  scrollToBottom()
})
</script>

<style scoped>
/* --- 布局保持不变 --- */
.layout-container {
  display: flex;
  height: 90vh;
  width: 100%;
  background-color: #f5f7fa;
  font-family:
    -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, 'Noto Sans',
    sans-serif;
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

.nav-item:hover {
  background-color: #4096ff;
}

.nav-item:active {
  transform: scale(0.98);
}

.icon-gap {
  margin-right: 8px;
}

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

.history-item:hover {
  background-color: #f5f5f5;
}

.history-item.active {
  background-color: #e6f7ff;
  color: #1677ff;
}

.history-text {
  display: flex;
  align-items: center;
  flex: 1;
  overflow: hidden;
}

.icon-gap-small {
  margin-right: 8px;
  font-size: 14px;
  color: #888;
}

.active .icon-gap-small {
  color: #1677ff;
}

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

.delete-btn:hover {
  color: #ff4d4f;
  background: rgba(0, 0, 0, 0.05);
}

.history-item:hover .delete-btn {
  display: block;
}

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
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  position: sticky;
  top: 0;
  z-index: 10;
}

.header-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-info h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.status-dot {
  width: 8px;
  height: 8px;
  background-color: #52c41a;
  border-radius: 50%;
}

.status-text {
  font-size: 12px;
  color: #999;
}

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

@media (max-width: 1200px) {
  .messages-area {
    padding: 24px 10%;
  }
}

@media (max-width: 768px) {
  .sidebar {
    display: none;
  }

  .messages-area {
    padding: 24px 16px;
  }
}

.message-row {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

.message-user {
  flex-direction: row-reverse;
}

.avatar-wrapper {
  flex-shrink: 0;
  margin-top: 4px;
}

.content-wrapper {
  max-width: 70%;
  display: flex;
  flex-direction: column;
}

.message-user .content-wrapper {
  align-items: flex-end;
}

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
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.02);
}

.message-user .message-bubble {
  background-color: #1677ff;
  color: #ffffff;
  border-top-right-radius: 2px;
  box-shadow: 0 2px 6px rgba(22, 119, 255, 0.2);
  white-space: pre-wrap;
}

.loading-bubble {
  color: #999 !important;
  font-style: italic;
}

.message-meta {
  font-size: 12px;
  color: #ccc;
  margin-top: 6px;
}

/* 底部 */
.input-section {
  padding: 24px 20%;
  background: linear-gradient(to top, #f5f7fa 80%, rgba(245, 247, 250, 0));
  flex-shrink: 0;
}

@media (max-width: 1200px) {
  .input-section {
    padding: 24px 10%;
  }
}

@media (max-width: 768px) {
  .input-section {
    padding: 16px;
  }
}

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

.custom-textarea {
  font-size: 15px;
  resize: none;
  padding: 8px 0;
}

.custom-textarea:focus {
  box-shadow: none;
}

.footer-tip {
  text-align: center;
  font-size: 12px;
  color: #b0b0b0;
  margin-top: 12px;
}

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

@keyframes blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0;
  }
}
</style>

<style>
.markdown-body {
  color: #24292f;
  font-size: 15px;
}

.markdown-body p {
  margin-bottom: 12px;
}

.markdown-body p:last-child {
  margin-bottom: 0;
}

.markdown-body ul,
.markdown-body ol {
  padding-left: 24px;
  margin-bottom: 12px;
}

.markdown-body li {
  list-style: disc;
}

.markdown-body ol li {
  list-style: decimal;
}

.markdown-body pre {
  background-color: #f6f8fa;
  border-radius: 8px;
  padding: 12px;
  overflow-x: auto;
  margin: 12px 0;
  border: 1px solid #eef0f5;
}

.markdown-body code {
  font-family: 'SFMono-Regular', Consolas, 'Liberation Mono', Menlo, Courier, monospace;
  font-size: 13px;
}

.markdown-body :not(pre) > code {
  background-color: rgba(175, 184, 193, 0.2);
  padding: 2px 4px;
  border-radius: 4px;
  color: #24292f;
}

.markdown-body h1,
.markdown-body h2,
.markdown-body h3 {
  font-weight: 600;
  margin-top: 24px;
  margin-bottom: 12px;
  line-height: 1.25;
}

.markdown-body h1 {
  font-size: 1.5em;
  border-bottom: 1px solid #eaecef;
  padding-bottom: 0.3em;
}

.markdown-body h2 {
  font-size: 1.3em;
}

.markdown-body blockquote {
  border-left: 4px solid #dfe2e5;
  color: #6a737d;
  padding-left: 16px;
  margin: 12px 0;
}

.markdown-body table {
  border-collapse: collapse;
  width: 100%;
  margin-bottom: 12px;
}

.markdown-body th,
.markdown-body td {
  border: 1px solid #d0d7de;
  padding: 6px 13px;
}

.markdown-body th {
  background-color: #f6f8fa;
}
</style>
