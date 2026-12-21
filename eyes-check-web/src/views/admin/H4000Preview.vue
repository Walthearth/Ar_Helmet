<script setup lang="ts">
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'
import fanImage from '@/assets/ctcs_cabinet_fan.png'
import type { Step } from './patrolSteps'

const props = defineProps<{
  flow: string
  step: Step
  index: number
  total: number
  mode: 'guide' | 'task'
}>()
defineEmits(['prev', 'next', 'close', 'guide'])

// Keep the labels and the photo match in sync with RailGuide.bind on the H4000.
const sections = computed(() => [
  props.flow === 'bogie' ? '检查内容' : '设备运行状态',
  '【AR引导】',
  '【识别判据】',
  '【取证】',
])
const showFan = computed(
  () =>
    props.flow === 'ctcs' &&
    props.step.g === '机柜检修' &&
    props.step.q.trim() === '外观清洁，风扇，机柜通风是否正常？',
)
const selected = ref(0)
const answer = ref('')
function highlight(view: HTMLElement | null) {
  if (!view) return
  const atEnd = view.scrollTop + view.clientHeight >= view.scrollHeight - 2
  const line = view.scrollTop + view.clientHeight / 3
  selected.value = 0
  view.querySelectorAll<HTMLElement>('.card').forEach((card, i) => {
    if (atEnd || card.offsetTop <= line) selected.value = i
  })
}
const scrollView = ref<HTMLElement>()
const observer = new ResizeObserver(() => highlight(scrollView.value ?? null))

onMounted(() => {
  if (scrollView.value) observer.observe(scrollView.value)
})
onBeforeUnmount(() => observer.disconnect())
</script>

<template>
  <div class="visor">
    <div v-if="mode === 'guide'" class="screen manual">
      <div class="reading" ref="scrollView" @scroll="highlight(scrollView ?? null)">
        <div class="heading">
          <strong>步骤{{ index + 1 }}：{{ step.q }}</strong>
          <span>第 {{ index + 1 }} / {{ total }} 项</span>
        </div>
        <div v-if="showFan" class="photo">
          <img :src="fanImage" alt="机柜风扇参考图" />
        </div>
        <button
          v-for="(label, i) in sections"
          :key="i"
          class="card"
          type="button"
          :aria-pressed="selected === i"
          @click="selected = i"
        >
          <b>{{ label }}</b>
          <span>{{ step.guide[i] }}</span>
        </button>
      </div>
      <div class="actions">
        <button type="button" @click="$emit('close')">返回</button>
        <button type="button" :disabled="index === 0" @click="$emit('prev')">上一步</button>
        <button type="button" :disabled="index + 1 >= total" @click="$emit('next')">下一步</button>
      </div>
    </div>
    <div v-else class="screen inspection">
      <div class="panel">
        <div class="row">
          <button type="button" @click="$emit('close')">首页</button>
          <button type="button" @click="$emit('guide')">指导书</button>
          <span>通话</span><span>切换</span>
        </div>
        <div class="question">
          <strong>{{ step.g }} ({{ index + 1 }}/{{ total }})</strong>
          <b>{{ index + 1 }}. {{ step.q }}</b>
          <div class="choices">
            <button
              type="button"
              v-for="option in ['正常', '异常']"
              :key="option"
              :aria-pressed="answer === option"
              @click="answer = option"
            >
              {{ option }}
            </button>
          </div>
        </div>
        <div class="row">
          <button type="button" :disabled="index === 0" @click="$emit('prev')">上一步</button>
          <button type="button" :disabled="index + 1 >= total" @click="$emit('next')">
            下一步
          </button>
          <span>相机</span><span>识别</span>
        </div>
      </div>
      <div class="row optical"><span>距离　150 cm</span><span>视野标定</span></div>
    </div>
  </div>
</template>

<style scoped>
.visor {
  container-type: inline-size;
}
.screen {
  aspect-ratio: 16/9;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  font-family: 'Microsoft YaHei', sans-serif;
  line-height: 1.45;
  overflow-wrap: anywhere;
  color: white;
}
button {
  border: 0;
  padding: 0;
  color: inherit;
  background: none;
  font: inherit;
  cursor: pointer;
}
button:disabled {
  cursor: default;
  color: #bbc1d1;
}
button:enabled:hover,
button:focus-visible {
  outline: 2px solid #ffdb72;
  outline-offset: -2px;
}
.manual {
  background: #0f0f0f;
  padding: 1.4cqw 0 2.2cqw;
  box-shadow: inset 0 0 0 1px #666;
}
.reading,
.question {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow: auto;
  scrollbar-width: thin;
  scrollbar-color: #ad5620 transparent;
  white-space: pre-wrap;
}
.heading {
  display: grid;
  grid-template-columns: 14% 1fr 14%;
  align-items: center;
  text-align: center;
  min-height: 3.5cqw;
  padding: 0.3cqw 2cqw;
  color: #fa6400;
  font-size: max(16px, 1.3cqw);
}
.heading strong {
  grid-column: 2;
}
.heading span {
  text-align: right;
  color: #ffa34d;
  font-size: max(13px, 1.18cqw);
}
.card,
.photo {
  display: block;
  width: 100%;
  background: #101010;
  box-shadow: 0 0.25cqw 0.55cqw #0004;
  margin-bottom: 0.7cqw;
  padding: 0.65cqw 0.74cqw;
  border-radius: 0.46cqw;
  color: #ff9e40;
  text-align: left;
  font-size: max(13px, 1.06cqw);
  white-space: pre-wrap;
}
.photo {
  padding: 0.35cqw 0;
}
.photo img {
  display: block;
  margin: auto;
  height: max(96px, 9.375cqw);
  max-width: 100%;
  object-fit: contain;
}
.card:first-of-type {
  padding-left: 1.6cqw;
}
.card b {
  display: block;
  color: #ff6d00;
  font-size: max(14px, 1.18cqw);
}
.card[aria-pressed='true'] {
  background: #6f340a;
}
.actions {
  display: flex;
  justify-content: center;
  gap: 1.17cqw;
}
.actions button {
  width: max(86px, 15.55cqw);
  min-height: max(36px, 3.55cqw);
  border-radius: max(5px, 0.47cqw);
  background: #654aa4;
  font-size: max(16px, 1.37cqw);
  font-weight: bold;
}
.actions button:disabled {
  background: #343a4c;
}
.inspection {
  background: black;
  align-items: flex-end;
  padding-top: 11cqw;
  font-size: max(14px, 1.41cqw);
}
.panel,
.optical {
  width: max(340px, 32.81cqw);
  max-width: 100%;
}
.panel {
  display: flex;
  flex-direction: column;
  height: max(310px, 30.2cqw);
  padding: 0.94cqw;
  border: 1px solid #fff6;
  border-radius: 0.94cqw;
  background: linear-gradient(#0d47a11a, #2196f333, #00bcd466);
}
.row,
.choices {
  display: flex;
  align-items: stretch;
  text-align: center;
}
.row > *,
.choices button {
  flex: 1;
  display: grid;
  place-items: center;
  min-height: max(34px, 3.16cqw);
}
.row button:enabled:hover,
.choices button:hover {
  background: #444776b0;
}
.question {
  padding: 3.2cqw 1.4cqw 0;
}
.question strong {
  display: block;
  color: #def2fa;
  text-align: center;
  font-size: max(18px, 1.88cqw);
}
.question b {
  display: block;
  margin: 0.7cqw 0;
  color: #ccc;
}
.choices button {
  display: flex;
  gap: 0.7cqw;
  padding-left: 0.35cqw;
}
.choices button::before {
  content: '';
  width: 0.8em;
  height: 0.8em;
  border-radius: 50%;
  border: 2px solid var(--dot);
  --dot: #4caf50;
}
.choices button:last-child::before {
  --dot: #f44336;
}
.choices button[aria-pressed='true']::before {
  background: var(--dot);
  box-shadow: inset 0 0 0 2px #062337;
}
.optical {
  margin-top: 0.47cqw;
  color: #8ce8ff;
}
@container (max-width: 800px) {
  .screen {
    aspect-ratio: auto;
    height: min(560px, 68vh);
    min-height: 370px;
  }
  .inspection {
    justify-content: center;
    align-items: center;
    padding-top: 0;
  }
  .heading {
    display: flex;
    flex-direction: column;
    padding: 8px;
  }
  .card,
  .card:first-of-type {
    padding: 10px;
    margin-bottom: 8px;
  }
  .actions {
    padding: 8px 0;
  }
}
</style>
