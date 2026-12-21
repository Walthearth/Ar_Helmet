<template>
  <main class="books">
    <header>
      <h2>{{ legacy ? '原列控图文指导书' : book?.name || '巡检流程' }}</h2>
      <a-button :disabled="busy || storageFailed" @click="legacy = !legacy">{{
        legacy ? '返回巡检流程' : '原列控图文指导书'
      }}</a-button>
    </header>
    <LegacyGuide v-if="legacy" />
    <template v-else>
      <a-alert v-if="error" type="error" :message="error" show-icon>
        <template #action><a-button :loading="busy" @click="load">重试</a-button></template>
      </a-alert>
      <a-spin v-if="!book && !error" />
      <template v-if="book && step">
        <section class="panel">
          <header>
            <a-space wrap size="middle">
              <label for="flow">巡检流程</label>
              <select id="flow" v-model="category" :disabled="busy || storageFailed">
                <option value="ctcs">列控巡检</option>
                <option value="bogie">货车转向架</option>
              </select>
              <a-radio-group
                v-if="category === 'ctcs'"
                v-model:value="rail"
                :disabled="busy || storageFailed"
                button-style="solid"
              >
                <a-radio-button value="ctcs">集中检修任务</a-radio-button>
                <a-radio-button value="daily">日常巡检任务</a-radio-button>
              </a-radio-group>
              <a-tag color="blue"
                >已发布 {{ version(book.version) }} · {{ book.q.length }} 项</a-tag
              >
            </a-space>
            <a-space wrap>
              <a-button @click="openPreview(editing)" :disabled="busy">H4000 预览</a-button>
              <a-button
                v-if="canEdit && !editing"
                type="primary"
                :disabled="busy || !compatible"
                @click="startEdit"
              >
                {{ draft ? '继续编辑' : '编辑流程' }}
              </a-button>
              <template v-if="editing">
                <a-button :disabled="busy || storageFailed" @click="finishEdit">退出编辑</a-button>
                <a-button :disabled="busy" @click="save(true)">保存草稿</a-button>
                <a-button
                  type="primary"
                  :disabled="busy || stale || !diff.total || !!error"
                  @click="review"
                  >发布并同步</a-button
                >
              </template>
            </a-space>
          </header>
          <div class="status">
            <span
              >本站默认　<b>{{ books.find((b) => b.id === defaultId)?.name }}</b></span
            >
            <span>{{
              notice || '切换仅供查看。发布后，新任务同步使用新版，进行中的任务保留原版本。'
            }}</span>
            <a-button
              v-if="canEdit && !editing"
              :disabled="busy || defaultId === id"
              @click="confirmDefault = true"
              >{{ defaultId === id ? '已是默认流程' : '设为默认流程' }}</a-button
            >
          </div>
        </section>
        <a-alert
          v-if="canEdit && !compatible"
          type="warning"
          message="后端尚未升级，当前仅可查看。请更新并重启本地后端。"
        />
        <a-alert
          v-if="storageFailed"
          type="error"
          show-icon
          message="本机保存失败，请检查浏览器存储空间。离开前请重试保存或导出草稿。"
        >
          <template #action><a-button @click="download">导出草稿</a-button></template>
        </a-alert>
        <a-alert
          v-if="stale"
          type="warning"
          show-icon
          :message="
            '草稿基于 ' +
            version(draft.base.version) +
            '，服务器已更新。请对照新版，导出旧草稿后从新版重新编辑。'
          "
        >
          <template #action
            ><a-space wrap>
              <a-button @click="openPreview(false)">查看新版</a-button>
              <a-button @click="download">导出草稿</a-button>
              <a-button @click="resetDialog = true">从新版重编</a-button>
            </a-space></template
          >
        </a-alert>
        <a-alert
          v-if="oldDrafts.length && !draft"
          type="info"
          message="发现旧版单题草稿。仅可导入基于当前版本的内容，其他草稿可下载核对。"
        >
          <template #action
            ><a-space>
              <a-button @click="downloadOld">下载旧草稿</a-button>
              <a-button :disabled="!importable.length" @click="importOld"
                >导入 {{ importable.length }} 项</a-button
              >
            </a-space></template
          >
        </a-alert>
        <div v-if="draft && !editing" class="draft-note">
          有本机草稿，当前显示已发布版本。点击「继续编辑」查看草稿。
        </div>
        <div class="layout">
          <aside class="panel">
            <header>
              <h3>步骤目录</h3>
              <span class="muted"
                >{{ groups.filter((g) => g.items.length).length }} 组 · {{ rows.length }} 项</span
              >
            </header>
            <template v-for="(group, n) in groups" :key="group.name">
              <div class="group-line">
                <button
                  class="group"
                  :disabled="!group.items.length"
                  :aria-expanded="step.g === group.name"
                  @click="select(group.items[0].x.stepId, group.items[0].i)"
                >
                  <span>{{ n + 1 }}</span
                  ><span>{{ group.name }}</span
                  ><span class="count">{{ group.items.length }} 项</span>
                </button>
                <button
                  v-if="editing"
                  class="append"
                  :disabled="busy"
                  :title="'追加到' + group.name"
                  :aria-label="'追加到' + group.name"
                  @click="append(group.name)"
                >
                  ＋
                </button>
              </div>
              <template v-if="step.g === group.name">
                <button
                  v-for="{ x, i } in group.items"
                  :key="x.stepId || i"
                  class="step"
                  :aria-current="i === position ? 'step' : undefined"
                  @click="select(x.stepId, i)"
                >
                  <span>{{ i + 1 }}</span
                  ><span>{{ x.title || '未命名步骤' }}</span>
                  <small v-if="editing && badges.has(x.stepId)">{{ badges.get(x.stepId) }}</small>
                </button>
              </template>
            </template>
          </aside>
          <article class="panel">
            <template v-if="editing">
              <header>
                <a-space wrap
                  ><a-tag color="orange">本机草稿 · {{ rows.length }} 项</a-tag
                  ><span class="muted">{{ diff.summary }}</span></a-space
                >
                <a-space>
                  <a-button :disabled="busy || !undoStack.length" @click="undo">撤销</a-button>
                  <a-button danger type="link" :disabled="busy" @click="resetDialog = true"
                    >放弃草稿</a-button
                  >
                </a-space>
              </header>
              <header class="tools">
                <b>{{ step.g }} · 第 {{ position + 1 }} 项</b>
                <a-space wrap size="small">
                  <a-button :disabled="busy" @click="insert(position + 1, newStep(step.g))"
                    >在下方新增</a-button
                  >
                  <a-button :disabled="busy" @click="insert(position + 1, newStep(step.g, step))"
                    >复制</a-button
                  >
                  <a-button :disabled="busy || rows[position - 1]?.g !== step.g" @click="move(-1)"
                    >上移</a-button
                  >
                  <a-button :disabled="busy || rows[position + 1]?.g !== step.g" @click="move(1)"
                    >下移</a-button
                  >
                  <a-button danger :disabled="busy || rows.length === 1" @click="deleting = true"
                    >删除</a-button
                  >
                </a-space>
              </header>
              <div class="form" :key="step.stepId">
                <label
                  >步骤名称<a-input
                    ref="nameInput"
                    v-model:value="step.title"
                    :maxlength="40"
                    placeholder="填写目录名称"
                    :disabled="busy"
                    @focus="beginText"
                    @blur="endText"
                /></label>
                <label
                  >巡检题目<a-textarea
                    v-model:value="step.q"
                    :maxlength="200"
                    :auto-size="{ minRows: 1, maxRows: 5 }"
                    placeholder="H4000 将显示并朗读此题"
                    :disabled="busy"
                    @focus="beginText"
                    @blur="endText"
                /></label>
                <label v-for="(name, i) in labels" :key="name"
                  >{{ name }}
                  <a-textarea
                    v-model:value="step.guide[i]"
                    :maxlength="400"
                    :auto-size="{ minRows: 2, maxRows: 7 }"
                    :placeholder="'填写' + name"
                    :disabled="busy"
                    @focus="beginText"
                    @blur="endText"
                  />
                </label>
              </div>
              <div class="muted">
                草稿自动保存在此浏览器。全部六项必填，发布后眼镜联网刷新可获取新版。
              </div>
            </template>
            <template v-else>
              <header>
                <b>{{ step.g }} · 第 {{ position + 1 }} 项 · {{ step.title }}</b>
                <a-button @click="openPreview(false)">预览此题</a-button>
              </header>
              <h2 class="question">{{ step.q }}</h2>
              <div v-for="(name, i) in labels" :key="name" class="field">
                <b>{{ name }}</b
                ><span>{{ step.guide[i] }}</span>
              </div>
              <a-alert
                type="info"
                message="模板用于演示与复核，实际检修标准和适用范围以车间批准的作业卡为准。"
              />
            </template>
            <header class="nav">
              <a-button
                :disabled="!position"
                @click="select(rows[position - 1].stepId, position - 1)"
                >上一步</a-button
              >
              <span>第 {{ position + 1 }} / {{ rows.length }} 项</span>
              <a-button
                type="primary"
                :disabled="position === rows.length - 1"
                @click="select(rows[position + 1].stepId, position + 1)"
                >下一步</a-button
              >
            </header>
          </article>
        </div>
        <a-modal
          v-model:open="deleting"
          title="删除巡检步骤"
          ok-text="确认删除"
          cancel-text="取消"
          :ok-button-props="{ danger: true }"
          @ok="remove"
        >
          <p>{{ step.g }} · 第 {{ position + 1 }} 项「{{ step.title || '未命名步骤' }}」</p>
          任务总数将由 {{ rows.length }} 项变为
          {{ rows.length - 1 }} 项。只修改本机草稿，发布前可撤销。
        </a-modal>
        <a-modal
          v-model:open="resetDialog"
          title="放弃本机草稿"
          ok-text="确认放弃"
          cancel-text="取消"
          :ok-button-props="{ danger: true }"
          @ok="reset"
        >
          将清除「{{ book.name }}」的本机草稿，恢复到已发布的
          {{ version(book.version) }}。此操作无法撤销。
        </a-modal>
        <a-modal
          v-model:open="confirmDefault"
          title="更改本站默认流程"
          ok-text="确认设为默认"
          cancel-text="取消"
          :confirm-loading="busy"
          @ok="setDefault"
        >
          仅影响连接此后端的眼镜新任务。确认设为「{{ book.name }}」？
        </a-modal>
        <a-modal
          v-model:open="publishing"
          title="确认发布巡检流程"
          ok-text="确认发布"
          cancel-text="取消"
          :confirm-loading="busy"
          :mask-closable="false"
          :closable="!busy"
          :keyboard="!busy"
          :cancel-button-props="{ disabled: busy }"
          @ok="publish"
        >
          <p>
            <b>{{ book.name }}</b
            >　{{ version(book.version) }} → {{ version(book.version + 1) }}　{{ book.q.length }} →
            {{ rows.length }} 项
          </p>
          <p>{{ diff.summary }}</p>
          <a-alert
            v-if="empty.length"
            type="warning"
            :message="'发布将移除空组「' + empty.join('、') + '」，本页暂不支持重新建组。'"
          />
          <div class="diff">
            <button
              v-for="e in diff.entries"
              :key="e.x.stepId"
              :disabled="busy"
              @click="jumpToEdit(e.x.stepId)"
            >
              {{ e.tags.join('、') }} · {{ e.x.g }} · 第 {{ e.i + 1 }} 项　{{ e.x.title }}
            </button>
            <p v-for="x in diff.removed" :key="x.stepId">删除 · {{ x.g }} · {{ x.title }}</p>
          </div>
          <p>新任务同步后生效，进行中的任务和历史记录保持原版本。</p>
        </a-modal>
        <a-drawer v-model:open="preview" title="H4000 预览" width="min(520px,100vw)">
          <a-radio-group
            v-if="draft"
            :value="previewDraft"
            button-style="solid"
            @change="openPreview($event.target.value, previewStep?.stepId)"
          >
            <a-radio-button :value="true">本机草稿</a-radio-button>
            <a-radio-button :value="false">已发布 {{ version(book.version) }}</a-radio-button>
          </a-radio-group>
          <div v-if="previewStep" class="visor">
            <p>
              {{ book.name }} · {{ previewDraft ? '草稿' : version(book.version) }} · 第
              {{ previewIndex + 1 }} / {{ previewRows.length }} 项
            </p>
            <h3>{{ previewStep.g }} · {{ previewStep.title }}</h3>
            <h2>{{ previewStep.q }}</h2>
            <div v-for="(name, i) in labels" :key="name">
              <b>{{ name }}</b
              >　{{ previewStep.guide[i] }}
            </div>
          </div>
          <header>
            <a-button :disabled="!previewIndex" @click="previewIndex--">上一项</a-button>
            <a-button :disabled="previewIndex >= previewRows.length - 1" @click="previewIndex++"
              >下一项</a-button
            >
          </header>
          <p class="caption">预览不会发布内容。H4000 仅在联网刷新后获取已发布版本。</p>
        </a-drawer>
      </template>
    </template>
  </main>
</template>
<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import { message } from 'ant-design-vue'
import request from '@/request'
import { useAuthStore } from '@/stores/authStore'
import LegacyGuide from './LegacyGuide.vue'
import {
  labels,
  version,
  newStep,
  clean,
  invalid,
  changes,
  validDraft,
  type Book,
  type Step,
  type Draft,
} from './patrolSteps'

const auth = useAuthStore()
const books = ref<Book[]>([]),
  category = ref('bogie'),
  rail = ref('ctcs'),
  defaultId = ref(''),
  canEdit = ref(false)
const id = computed(() => (category.value === 'ctcs' ? rail.value : category.value))
const book = computed(() => books.value.find((b) => b.id === id.value))
const compatible = computed(() => book.value?.q.every((x) => !!x.stepId))
const legacy = ref(false),
  editing = ref(false),
  busy = ref(false),
  error = ref(''),
  notice = ref('')
const confirmDefault = ref(false),
  publishing = ref(false),
  resetDialog = ref(false),
  deleting = ref(false)
const storageFailed = ref(false),
  draft = ref<Draft | null>(null)
const owner = computed(() => auth.user?.id ?? auth.user?.userName)
const key = computed(() =>
  ['patrol-draft-v2', location.host, import.meta.env.VITE_BASE_URL, owner.value, id.value].join(
    ':',
  ),
)
const stale = computed(() => draft.value && draft.value.base.version !== book.value?.version)
const rows = computed(() =>
  editing.value && draft.value ? draft.value.steps : (book.value?.q ?? []),
)
const selected = ref(''),
  fallback = ref(0)
const position = computed(() =>
  selected.value
    ? Math.max(
        0,
        rows.value.findIndex((x) => x.stepId === selected.value),
      )
    : Math.min(fallback.value, rows.value.length - 1),
)
const step = computed(() => rows.value[position.value])
const groups = computed(() => {
  const base = editing.value && draft.value ? draft.value.base : book.value
  return [...new Set(base.q.map((x) => x.g))].map((name) => ({
    name,
    items: rows.value.map((x, i) => ({ x, i })).filter((e) => e.x.g === name),
  }))
})
const empty = computed(() => groups.value.filter((g) => !g.items.length).map((g) => g.name))
const diff = computed(() =>
  draft.value ? changes(draft.value.base.q, draft.value.steps) : changes([], []),
)
const badges = computed(
  () => new Map(diff.value.entries.map((e) => [e.x.stepId, e.tags.join('·')])),
)
const nameInput = ref()
const preview = ref(false),
  previewDraft = ref(false),
  previewIndex = ref(0)
const previewRows = computed(() =>
  previewDraft.value && draft.value ? draft.value.steps : book.value.q,
)
const previewStep = computed(() => previewRows.value[previewIndex.value])
function openPreview(local: boolean, target = step.value.stepId) {
  previewDraft.value = local
  const i = target ? previewRows.value.findIndex((x) => x.stepId === target) : position.value
  previewIndex.value = i < 0 ? 0 : i
  if (i < 0) message.info('此步骤未收录在目标版本中，已定位到首项')
  preview.value = true
}
function select(target: string, index = 0) {
  selected.value = target
  fallback.value = index
  nextTick(() =>
    document
      .querySelector('.books .step[aria-current="step"]')
      ?.scrollIntoView({ block: 'nearest' }),
  )
}

type OldDraft = { key: string; index: number; version: number; item: Step }
const oldDrafts = ref<OldDraft[]>([])
const importable = computed(() =>
  oldDrafts.value.filter(
    (d) => d.version === book.value.version && book.value.q[d.index]?.g === d.item.g,
  ),
)
function restore() {
  draft.value = null
  oldDrafts.value = []
  editing.value = false
  storageFailed.value = false
  undoStack.value = []
  textStart = null
  selected.value = ''
  fallback.value = 0
  notice.value = ''
  if (!canEdit.value || !compatible.value) return
  try {
    const stored = localStorage.getItem(key.value)
    if (stored) {
      const d = JSON.parse(stored)
      if (validDraft(d, id.value)) draft.value = d
      else message.warning('草稿格式无效，请核对本机保存内容')
    }
    const prefix = ['patrol-edit', location.host, owner.value, id.value, ''].join(':')
    for (const k of Object.keys(localStorage).filter((k) => k.startsWith(prefix))) {
      const entry = JSON.parse(localStorage.getItem(k))
      if (entry?.item?.guide?.length === 4)
        oldDrafts.value.push({ ...entry, key: k, index: Number(k.slice(prefix.length)) })
    }
  } catch {
    message.warning('无法读取本机草稿')
  }
}
watch(key, restore)
function save(explicit = false) {
  if (!draft.value) return false
  try {
    localStorage.setItem(key.value, JSON.stringify(draft.value))
    storageFailed.value = false
    if (explicit) message.success('整套草稿已保存在此浏览器')
    return true
  } catch {
    storageFailed.value = true
    return false
  }
}
watch(
  draft,
  (d) => {
    if (d && editing.value) save()
  },
  { deep: true, flush: 'post' },
)
function beforeExit(e: BeforeUnloadEvent) {
  if (storageFailed.value || busy.value) {
    e.preventDefault()
    e.returnValue = ''
  }
}
onBeforeRouteLeave(
  () => !busy.value && (!storageFailed.value || window.confirm('草稿尚未保存，确认离开？')),
)
onMounted(() => {
  window.addEventListener('beforeunload', beforeExit)
  load()
})
onBeforeUnmount(() => window.removeEventListener('beforeunload', beforeExit))
function exportJson(data: unknown, title: string) {
  const a = document.createElement('a')
  a.href = URL.createObjectURL(
    new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' }),
  )
  a.download = book.value.name + '-' + title + '.json'
  a.click()
  setTimeout(() => URL.revokeObjectURL(a.href), 1000)
}
function download() {
  exportJson(draft.value, '本机草稿')
}
function downloadOld() {
  exportJson(oldDrafts.value, '旧单题草稿')
}
function importOld() {
  startEdit()
  for (const d of importable.value) {
    const x = draft.value.steps[d.index]
    Object.assign(x, clean({ ...d.item, stepId: x.stepId, g: x.g }))
  }
  if (save(true)) {
    for (const d of importable.value) localStorage.removeItem(d.key)
    oldDrafts.value = oldDrafts.value.filter((d) => !importable.value.includes(d))
  }
}
function startEdit() {
  if (!canEdit.value || !compatible.value) return
  if (!draft.value)
    draft.value = { base: JSON.parse(JSON.stringify(book.value)), steps: book.value.q.map(clean) }
  editing.value = true
  if (stale.value) openPreview(true)
}
function finishEdit() {
  if (!save()) return
  editing.value = false
}
function clearDraft() {
  try {
    localStorage.removeItem(key.value)
  } catch {
    message.warning('浏览器未能删除旧草稿')
  }
  draft.value = null
  editing.value = false
  storageFailed.value = false
  undoStack.value = []
  textStart = null
}
function reset() {
  const restart = stale.value
  clearDraft()
  resetDialog.value = false
  select(book.value.q[0].stepId)
  if (restart) startEdit()
}
type Snapshot = { data: string; selected: string }
const undoStack = ref<Snapshot[]>([])
let textStart: Snapshot | null = null
function snapshot() {
  return { data: JSON.stringify(rows.value), selected: step.value.stepId }
}
function remember(s = snapshot()) {
  undoStack.value.push(s)
  if (undoStack.value.length > 50) undoStack.value.shift()
}
function beginText() {
  textStart = snapshot()
}
function endText() {
  if (textStart && textStart.data !== JSON.stringify(rows.value)) remember(textStart)
  textStart = null
}
function undo() {
  const s = undoStack.value.pop()
  if (!s) return
  draft.value.steps = JSON.parse(s.data)
  select(s.selected)
}
function insert(i: number, x: Step) {
  remember()
  rows.value.splice(i, 0, x)
  select(x.stepId)
  nextTick(() => nameInput.value?.focus())
}
function append(name: string) {
  let i = 0
  for (const g of groups.value) {
    i += g.items.length
    if (g.name === name) break
  }
  insert(i, newStep(name))
}
function move(delta: number) {
  const i = position.value,
    x = step.value
  if (rows.value[i + delta]?.g !== x.g) return
  remember()
  rows.value.splice(i, 1)
  rows.value.splice(i + delta, 0, x)
  select(x.stepId)
}
function remove() {
  if (rows.value.length < 2) return
  remember()
  const i = position.value,
    g = step.value.g
  rows.value.splice(i, 1)
  select((rows.value[i]?.g === g ? rows.value[i] : (rows.value[i - 1] ?? rows.value[i])).stepId)
  deleting.value = false
}
function jumpToEdit(stepId: string) {
  publishing.value = false
  select(stepId)
}
function review() {
  const i = rows.value.findIndex((x) => invalid(clean(x)))
  if (i !== -1) {
    select(rows.value[i].stepId)
    message.warning('请完整填写第 ' + (i + 1) + ' 项的名称、题目和四项指导内容')
    return
  }
  if (!stale.value && diff.value.total) publishing.value = true
}
async function load() {
  busy.value = true
  error.value = ''
  try {
    const { data } = await request.get('/task/flows')
    if (data.code !== 200 || !data.data?.books?.length) throw Error()
    books.value = data.data.books
    defaultId.value = data.data.defaultId
    canEdit.value = data.data.canEdit
    if (!draft.value || !canEdit.value) restore()
  } catch {
    error.value = '巡检流程加载失败，请检查后端服务与巡检模板表。原列控图文指导书仍可单独打开。'
  } finally {
    busy.value = false
  }
}
function published(updated: Book) {
  const target = step.value.stepId
  books.value = books.value.map((b) => (b.id === updated.id ? updated : b))
  clearDraft()
  select(target)
  notice.value = '已发布 ' + version(updated.version) + '，H4000 联网刷新后新任务使用新版。'
  message.success('已发布到服务器')
}
async function publish() {
  if (!draft.value || stale.value || !canEdit.value || busy.value || !diff.value.total) return
  save()
  const payload = { baseVersion: draft.value.base.version, steps: rows.value.map(clean) }
  busy.value = true
  try {
    const { data } = await request.put('/task/flows/' + id.value + '/steps', payload)
    if (data.code === 409) {
      await load()
      message.warning('版本已更新，已保留原草稿，请核对新版')
    } else if (data.code === 200 && data.data?.id === id.value) published(data.data)
    else message.error(data.message || '发布失败，草稿已保留')
  } catch {
    await load()
    if (
      !error.value &&
      book.value.version === payload.baseVersion + 1 &&
      JSON.stringify(book.value.q.map(clean)) === JSON.stringify(payload.steps)
    )
      published(book.value)
    else message.warning('未确认发布成功，已保留草稿，请核对服务器版本')
  } finally {
    busy.value = false
    publishing.value = false
  }
}
async function setDefault() {
  busy.value = true
  try {
    const { data } = await request.put('/task/flows/default', { id: id.value })
    if (data.code !== 200) {
      message.error(data.message || '设置失败')
      return
    }
    defaultId.value = data.data
    confirmDefault.value = false
    notice.value = '默认流程已更新，已开始的任务保持原版本。'
  } catch {
    message.error('设置失败，请检查连接')
  } finally {
    busy.value = false
  }
}
</script>
<style scoped>
.books {
  padding: 22px 3%;
  background: #f3f6fb;
  color: #152947;
  min-height: 100%;
  overflow: auto;
  height: 100%;
  font-size: 15px;
}
header,
.status {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
h2,
h3 {
  margin: 0;
  font-weight: 650;
}
h2 {
  font-size: 23px;
}
.panel {
  padding: 20px;
  background: white;
  border: 1px solid #dae3ef;
  border-radius: 14px;
  margin-top: 16px;
  min-width: 0;
}
select {
  margin-left: 8px;
  background: #f4f8ff;
  padding: 10px 18px;
  border: 1px solid #8aaefd;
  border-radius: 9px;
  color: #1756cb;
  min-width: 210px;
  font-weight: bold;
}
.layout {
  display: grid;
  grid-template-columns: 275px minmax(0, 1fr);
  gap: 18px;
}
.status,
.caption {
  font-size: 14px;
  color: #546981;
}
.status,
.nav {
  border-top: 1px solid #e4ebf5;
  margin-top: 18px;
  padding-top: 14px;
}
.caption {
  margin: 16px 0 6px;
}
aside button {
  display: grid;
  align-items: center;
  gap: 8px;
  padding: 9px 12px;
  border: 0;
  border-radius: 7px;
  text-align: left;
  overflow-wrap: anywhere;
  cursor: pointer;
}
aside button:focus-visible {
  outline: 2px solid #1677ff;
  outline-offset: 2px;
}
.group {
  grid-template-columns: auto minmax(0, 1fr) auto 10px;
  width: 100%;
  margin-top: 9px;
  background: #29476d;
  color: white;
  font-weight: 650;
}
.group .count {
  font-size: 13px;
  font-weight: 500;
  color: #e0edff;
}
.group::after {
  content: '';
  width: 7px;
  height: 7px;
  border: solid currentColor;
  border-width: 0 2px 2px 0;
  transform: rotate(-45deg);
}
.group[aria-expanded='true'] {
  background: #1855a6;
}
.group[aria-expanded='true']::after {
  transform: translateY(-2px) rotate(45deg);
}
.group:hover {
  background: #1764c2;
}
.step {
  grid-template-columns: 2ch minmax(0, 1fr);
  width: calc(100% - 12px);
  margin: 5px 0 0 12px;
  background: #eff4fb;
  color: #29476d;
}
.step:hover {
  background: #e0ecfc;
}
.step[aria-current='step'] {
  background: #d2e5ff;
  color: #104ca5;
  box-shadow: inset 4px 0 #1677ff;
  font-weight: 650;
}
.field {
  display: grid;
  grid-template-columns: 112px minmax(0, 1fr);
  padding: 18px 0;
  border-top: 1px solid #e8edf5;
  line-height: 1.7;
}
.field b {
  color: #37597e;
}
.article,
article,
.visor,
.field span {
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}
article h2 {
  margin: 6px 0 20px;
}
.edit-label {
  display: block;
  margin: 10px 0;
  font-weight: 600;
}
.visor {
  background: linear-gradient(#041221, #00454c);
  padding: 22px;
  color: #fafcff;
  border-radius: 12px;
  line-height: 1.9;
  margin-bottom: 22px;
}
.visor b,
.visor h3,
.visor h2 {
  color: #a6f3ff;
}
.visor div {
  margin: 14px 0;
}
@media (max-width: 800px) {
  .layout {
    display: block;
  }
  aside {
    max-height: 225px;
    overflow: auto;
  }
  .field {
    display: block;
  }
  .field b {
    display: block;
  }
  .panel {
    padding: 12px;
  }
}
.group-line {
  display: flex;
  gap: 6px;
  align-items: stretch;
  margin-top: 9px;
}
.group {
  margin-top: 0;
  flex: 1;
  min-width: 0;
}
.group:disabled {
  opacity: 0.55;
}
.append {
  color: #1359b4;
  background: #e7f1ff;
  font-size: 20px;
  padding: 4px 8px;
}
.append:hover {
  background: #cce2ff;
}
.step {
  grid-template-columns: 2ch minmax(0, 1fr) auto;
}
.step small {
  color: #0757b0;
  font-size: 12px;
}
.muted,
.draft-note {
  font-size: 14px;
  color: #526c8a;
}
.draft-note,
.books > .ant-alert,
.visor {
  margin-top: 12px;
}
.tools {
  padding: 16px 0;
  margin: 12px 0 16px;
  border-block: 1px solid #e4ebf5;
}
.form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 18px;
}
.form label {
  display: flex;
  flex-direction: column;
  gap: 7px;
  font-weight: 600;
  color: #345478;
}
.form label:nth-child(-n + 2) {
  grid-column: 1/-1;
}
.form input,
.form textarea {
  font-weight: 400;
  font-size: 15px;
  line-height: 1.6;
  padding: 8px 12px;
}
article h2.question {
  margin-top: 24px;
}
.diff {
  max-height: 35vh;
  overflow: auto;
  margin: 12px 0;
}
.diff button,
.diff p {
  display: block;
  padding: 7px;
  color: #a33434;
  margin: 0;
  overflow-wrap: anywhere;
}
.diff button {
  color: #1455a5;
  text-align: left;
  border: 0;
  background: none;
  cursor: pointer;
}
.diff button:hover {
  background: #eef5ff;
}
aside {
  align-self: start;
  max-height: 68vh;
  overflow-y: auto;
}
@media (max-width: 950px) {
  .form {
    grid-template-columns: 1fr;
  }
  .layout {
    grid-template-columns: 230px minmax(0, 1fr);
  }
}
@media (max-width: 800px) {
  aside {
    max-height: 225px;
  }
}
</style>
