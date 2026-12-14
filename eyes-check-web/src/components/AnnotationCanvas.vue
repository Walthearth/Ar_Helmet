<template>
  <div class="annotation-container">
    <!-- 视频显示 -->
    <video ref="videoElement" class="video" autoplay playsinline></video>


    <!-- 隐藏的跟踪画布（用于图像处理） -->
    <canvas ref="trackingCanvas" class="tracking-canvas"></canvas>

    <!-- AI 目标识别结果摘要 -->
    <div v-if="aiEnabled || aiLoading || aiError" class="ai-badge">
      <span class="ai-dot" :class="{ active: aiEnabled && !aiLoading && !aiError }"></span>
      <span class="ai-text">
        <template v-if="aiLoading">AI模型加载中…</template>
        <template v-else-if="aiError">{{ aiError }}</template>
        <template v-else>{{ aiSummary }}</template>
      </span>
      <span v-if="aiInferMs" class="ai-ms">{{ aiInferMs }}ms</span>
    </div>

    <!-- 标注画布 -->
    <canvas
      ref="canvas"
      class="annotation-canvas"
      @mousedown="handleMouseDown"
      @mousemove="handleMouseMove"
      @mouseup="handleMouseUp"
      @touchstart="handleTouchStart"
      @touchmove="handleTouchMove"
      @touchend="handleTouchEnd"
    ></canvas>

    <!-- 工具栏 -->
    <div class="toolbar">
      <button
        v-for="tool in tools"
        :key="tool.type"
        :class="['tool-btn', { active: currentTool === tool.type }]"
        @click="selectTool(tool.type)"
        :title="tool.name"
      >
        {{ tool.icon }}
      </button>

      <div class="separator"></div>

      <!-- 颜色选择 -->
      <input
        type="color"
        v-model="currentColor"
        class="color-picker"
        title="选择颜色"
      />

      <!-- 线宽选择 -->
      <select v-model.number="currentStrokeWidth" class="stroke-width-select">
        <option :value="2">细</option>
        <option :value="4">中</option>
        <option :value="6">粗</option>
      </select>

      <div class="separator"></div>

      <!-- 空间标注类型选择（仅在物体跟踪模式下显示） -->
      <template v-if="currentTool === 'object-track'">
        <div class="separator"></div>
        <label class="spatial-type-label">标注类型:</label>
        <select v-model="spatialAnnotationType" class="spatial-type-select" title="选择空间标注类型">
          <option value="rectangle">框</option>
          <option value="arrow">箭头</option>
        </select>
      </template>

      <div class="separator"></div>

      <!-- AI 目标识别开关 -->
      <button
        :class="['tool-btn', { active: aiEnabled }]"
        :title="aiEnabled ? '关闭AI目标识别' : '开启AI目标识别'"
        @click="toggleAiDetection"
      >
        🤖 AI
      </button>

      <div class="separator"></div>

      <!-- 操作按钮 -->
      <button @click="undo" class="action-btn" title="撤销">
        ↶ 撤销
      </button>
      <button @click="clear" class="action-btn" title="清空">
        🗑️ 清空
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue';
import type { Point, ToolType, Annotation, AnnotationData, BoundingBox, TrackedObject } from '../types/annotation';
import { ObjectTrackingService } from '../services/ObjectTrackingService';
import { ObjectDetectionService, type Detection } from '../services/ObjectDetectionService';

interface Tool {
  type: ToolType;
  name: string;
  icon: string;
}

const props = defineProps<{
  stream: MediaStream | null;
}>();

interface AiDetectionObject {
  clsId: number;
  name: string;
  conf: number;
  x: number;
  y: number;
  w: number;
  h: number;
}

interface AiDetectionPayload {
  seq: number;
  frameW: number;
  frameH: number;
  inferMs: number;
  objects: AiDetectionObject[];
}

const emit = defineEmits<{
  annotation: [data: AnnotationData];
  aiDetection: [data: AiDetectionPayload];
}>();

// 元素引用
const videoElement = ref<HTMLVideoElement>();
const canvas = ref<HTMLCanvasElement>();
const trackingCanvas = ref<HTMLCanvasElement>();

// 工具配置
const tools: Tool[] = [
  { type: 'pen', name: '画笔', icon: '✏️' },
  { type: 'rectangle', name: '矩形', icon: '▭' },
  { type: 'arrow', name: '箭头', icon: '➔' },
  { type: 'text', name: '文字', icon: 'A' },
  { type: 'object-track', name: '物体跟踪', icon: '🎯' },
];

// 当前工具和样式
const currentTool = ref<ToolType>('pen');
const currentColor = ref('#FF0000');
const currentStrokeWidth = ref(4);

// 空间标注类型：'rectangle' 或 'arrow'
const spatialAnnotationType = ref<'rectangle' | 'arrow'>('rectangle');

// 绘图状态
const isDrawing = ref(false);
const currentPoints = ref<Point[]>([]);
const annotations = ref<Annotation[]>([]);

// 物体跟踪相关
let trackingService: ObjectTrackingService | null = null;
const trackedObjects = ref<Map<string, TrackedObject>>(new Map());
const isSelectingObject = ref(false);
const selectionStart = ref<Point | null>(null);
const selectionEnd = ref<Point | null>(null);

let ctx: CanvasRenderingContext2D | null = null;

// ===== AI 目标识别（浏览器端 YOLOv8n，COCO 预训练） =====
const aiEnabled = ref(true);
const aiLoading = ref(false);
const aiError = ref('');
const aiDetections = ref<Detection[]>([]);
const aiInferMs = ref(0);
let detector: ObjectDetectionService | null = null;
let aiTimer: number | null = null;
let aiFailCount = 0;
let canvasResizeObserver: ResizeObserver | null = null;

const aiSummary = computed(() => {
  if (aiError.value) return `AI识别：${aiError.value}`;
  if (aiDetections.value.length === 0) return 'AI识别：未发现目标';
  const counts = new Map<string, number>();
  for (const det of aiDetections.value) {
    counts.set(det.labelZh, (counts.get(det.labelZh) || 0) + 1);
  }
  const parts = Array.from(counts.entries())
    .slice(0, 4)
    .map(([name, count]) => (count > 1 ? `${name}×${count}` : name));
  return `AI识别：${parts.join(' · ')}`;
});

// 初始化
onMounted(() => {
  if (canvas.value) {
    ctx = canvas.value.getContext('2d');
    resizeCanvas();
    window.addEventListener('resize', resizeCanvas);
    // 容器高度由 flex 分配（通话页首屏布局），尺寸变化时同步 canvas 后备存储，
    // 保证标注/AI 框与画面继续对齐
    if (typeof ResizeObserver !== 'undefined') {
      canvasResizeObserver = new ResizeObserver(() => resizeCanvas());
      canvasResizeObserver.observe(canvas.value);
    }
  }

  // 初始化物体跟踪服务
  if (videoElement.value && trackingCanvas.value) {
    trackingService = new ObjectTrackingService();
    trackingService.init(videoElement.value, trackingCanvas.value);

    // 设置物体更新回调
    trackingService.onObjectUpdate((objects) => {
      updateTrackedObjects(objects);
      updateSpatialAnnotations(objects);
    });
  }

  // 监听视频元素的加载完成事件
  if (videoElement.value) {
    videoElement.value.addEventListener('loadedmetadata', () => {
      console.log('✅ AnnotationCanvas: 视频元数据已加载');
      // 延迟一下确保视频尺寸已经确定
      setTimeout(() => {
        resizeCanvas();
        if (trackingService && videoElement.value && trackingCanvas.value) {
          trackingService.init(videoElement.value, trackingCanvas.value);
        }
        // 视频尺寸就绪后再启动 AI 识别循环
        if (aiEnabled.value) scheduleAiOnce(0);
      }, 100);
    });

    videoElement.value.addEventListener('loadeddata', () => {
      console.log('✅ AnnotationCanvas: 视频数据已加载');
      resizeCanvas();
    });
  }
});

onUnmounted(() => {
  window.removeEventListener('resize', resizeCanvas);
  if (canvasResizeObserver) {
    canvasResizeObserver.disconnect();
    canvasResizeObserver = null;
  }
  if (trackingService) {
    trackingService.dispose();
    trackingService = null;
  }
  stopAiTimer();
  if (detector) {
    detector.dispose();
    detector = null;
  }
});

// 监听视频流变化
watch(() => props.stream, (newStream, oldStream) => {
  // 🔧 如果videoElement还没初始化，延迟处理（等待组件挂载）
  if (!videoElement.value) {
    if (newStream) {
      console.warn('⚠️ AnnotationCanvas: videoElement尚未初始化，延迟设置视频流');
      // 使用nextTick等待DOM更新
      setTimeout(() => {
        if (videoElement.value && newStream) {
          console.log('✅ AnnotationCanvas: videoElement已初始化，设置视频流');
          videoElement.value.srcObject = newStream;
          videoElement.value.play().catch(err => console.error('播放失败:', err));
          if (aiEnabled.value) startAiDetection();
        }
      }, 100);
    }
    return;
  }

  // 🔧 如果流从有变无，先清理旧的
  if (oldStream && !newStream) {
    console.log('🧹 AnnotationCanvas: 清除旧的视频流');
    if (videoElement.value) {
      videoElement.value.pause();
      videoElement.value.srcObject = null;
      videoElement.value.load();  // 重置视频元素
    }
    // 停止识别循环并清空结果（保留用户的开关偏好）
    stopAiTimer();
    aiDetections.value = [];
    aiInferMs.value = 0;
    redraw();
    return;
  }

  // 🔧 如果流从无变有，或者切换了不同的流，先清理旧的
  if (oldStream && newStream && oldStream !== newStream) {
    console.log('🔄 AnnotationCanvas: 切换视频流，先清理旧的');
    const oldTracks = oldStream.getTracks();
    oldTracks.forEach(track => {
      if (track.readyState === 'live') {
        track.stop();
        console.log('🛑 AnnotationCanvas: 停止旧轨道:', track.kind);
      }
    });
    if (videoElement.value) {
      videoElement.value.pause();
      videoElement.value.srcObject = null;
      videoElement.value.load();
    }
  }

  // 设置新流
  if (newStream && videoElement.value) {
    console.log('🎥 AnnotationCanvas: 设置视频流, tracks:', newStream.getTracks().length);
    videoElement.value.srcObject = newStream;

    // 确保视频播放
    videoElement.value.play().then(() => {
      console.log('✅ AnnotationCanvas: 视频开始播放');
    }).catch(error => {
      console.error('❌ AnnotationCanvas: 视频播放失败:', error);
    });

    // 有新画面后启动 AI 目标识别（模型异步加载，失败时仅降级，不影响通话）
    if (aiEnabled.value) startAiDetection();
  } else if (newStream && !videoElement.value) {
    console.warn('⚠️ AnnotationCanvas: 有新流但videoElement不存在，延迟处理');
  } else {
    console.log('⚠️ AnnotationCanvas: 视频流为空');
  }
});

// ===== AI 目标识别循环（约 1.5~2 帧/秒，推理期间不阻塞标注交互） =====
async function startAiDetection() {
  if (aiLoading.value) return
  aiEnabled.value = true
  aiError.value = ''
  stopAiTimer();

  try {
    if (!detector) {
      detector = new ObjectDetectionService();
    }
    if (!detector.ready) {
      aiLoading.value = true;
      console.log('🤖 AnnotationCanvas: 开始加载 AI 检测模型');
      await detector.init();
      console.log('✅ AnnotationCanvas: AI 检测模型加载完成');
    }
  } catch (error) {
    console.error('❌ AnnotationCanvas: AI 检测模型加载失败', error);
    aiError.value = 'AI模型加载失败';
    aiEnabled.value = false;
    detector?.dispose();
    detector = null;
    return;
  } finally {
    aiLoading.value = false;
  }

  // 加载期间可能已关闭识别或视频流已断开
  if (!aiEnabled.value || !props.stream) return;
  scheduleAiOnce(0);
}

function scheduleAiOnce(delay: number) {
  stopAiTimer();
  if (!aiEnabled.value) return;
  aiTimer = window.setTimeout(runAiOnce, delay);
}

async function runAiOnce() {
  aiTimer = null;
  if (!aiEnabled.value) return;

  // Worker 被判定失效后自动重建，避免识别静默停止
  if (!detector) {
    void startAiDetection();
    return;
  }

  const video = videoElement.value;
  if (!video || !detector.ready || video.readyState < 2 || video.videoWidth === 0) {
    scheduleAiOnce(300);
    return;
  }

  // 正在手绘或框选跟踪目标时暂停推理，避免抢主线程干扰交互
  if (!isDrawing.value && !isSelectingObject.value) {
    try {
      const startedAt = performance.now();
      const detections = await detector.detect(video);
      const inferMs = Math.round(performance.now() - startedAt);
      aiFailCount = 0;
      aiError.value = '';
      aiDetections.value = detections;
      aiInferMs.value = inferMs;
      // 诊断日志：确认真实推理帧尺寸、检出数量、耗时与最高分
      if (!(window as any).__aiDbgTick || Date.now() - (window as any).__aiDbgTick > 3000) {
        ;(window as any).__aiDbgTick = Date.now();
        console.log('🧠 AI帧', `${video.videoWidth}x${video.videoHeight}`, 'dets=', detections.length,
          'ms=', inferMs,
          detections[0] ? `${detections[0].labelZh}/${detections[0].score.toFixed(3)}` : 'none');
      }
      // 向外抛出本帧识别结果（供通话页回传到眼镜端），不影响本地绘制
      emitAiDetection(detections, video.videoWidth, video.videoHeight, inferMs);
      if (!isDrawing.value && !isSelectingObject.value) redraw();
    } catch (error) {
      console.warn('⚠️ AnnotationCanvas: AI 帧推理失败', error);
      aiFailCount += 1;
      // 连续 3 次失败视为 Worker 卡死/崩溃：销毁并在下一轮自动重建
      if (aiFailCount >= 3) {
        aiError.value = '识别异常，正在重启';
        console.error('❌ AnnotationCanvas: AI 连续失败，重建 Worker', error);
        detector?.dispose();
        detector = null;
        aiFailCount = 0;
      }
    }
  }

  scheduleAiOnce(600);
}

function stopAiTimer() {
  if (aiTimer !== null) {
    clearTimeout(aiTimer);
    aiTimer = null;
  }
}

// ===== 识别结果外发（供通话页回传眼镜端） =====
let aiFrameSeq = 0;

function emitAiDetection(detections: Detection[], frameW: number, frameH: number, inferMs: number) {
  emit('aiDetection', {
    seq: ++aiFrameSeq,
    frameW,
    frameH,
    inferMs,
    objects: detections.map((det) => ({
      clsId: det.classId,
      name: det.labelZh,
      conf: det.score,
      x: det.bbox.x,
      y: det.bbox.y,
      w: det.bbox.width,
      h: det.bbox.height,
    })),
  });
}

function toggleAiDetection() {
  if (aiEnabled.value) {
    aiEnabled.value = false;
    stopAiTimer();
    aiDetections.value = [];
    aiInferMs.value = 0;
    aiError.value = '';
    redraw();
    // 关闭识别时下发一次空结果，通知眼镜端清除叠加层
    emitAiDetection([], videoElement.value?.videoWidth || 0, videoElement.value?.videoHeight || 0, 0);
    console.log('⏸️ AnnotationCanvas: AI 目标识别已关闭');
  } else {
    console.log('▶️ AnnotationCanvas: 开启 AI 目标识别');
    startAiDetection();
  }
}

// 调整画布大小
function resizeCanvas() {
  if (!canvas.value || !videoElement.value) return;

  canvas.value.width = videoElement.value.offsetWidth;
  canvas.value.height = videoElement.value.offsetHeight;
  redraw();
}

// 选择工具
function selectTool(tool: ToolType) {
  currentTool.value = tool;

  // 如果选择物体跟踪工具，启动跟踪
  if (tool === 'object-track' && trackingService) {
    // startTracking() 内部已经有检查，如果已经在跟踪中就不会重复启动
    trackingService.startTracking();
    isSelectingObject.value = true;
    console.log('✅ AnnotationCanvas: 物体跟踪模式已激活');
  } else {
    // 切换到其他工具时，停止跟踪服务
    if (trackingService) {
      trackingService.stopTracking();
    }
    isSelectingObject.value = false;
  }
}

// 获取归一化坐标
function getNormalizedPoint(event: MouseEvent | Touch): Point {
  if (!canvas.value) return { x: 0, y: 0 };

  const rect = canvas.value.getBoundingClientRect();
  const x = (event.clientX - rect.left) / rect.width;
  const y = (event.clientY - rect.top) / rect.height;

  return { x, y };
}

// 鼠标事件
function handleMouseDown(event: MouseEvent) {
  const point = getNormalizedPoint(event);

  // 物体跟踪模式：选择物体
  if (currentTool.value === 'object-track' && trackingService) {
    isSelectingObject.value = true;
    selectionStart.value = point;
    selectionEnd.value = point;
    return;
  }

  // 普通标注模式
  isDrawing.value = true;
  currentPoints.value = [point];

  if (currentTool.value === 'text') {
    const text = prompt('请输入标注文字：');
    if (text) {
      addTextAnnotation(point, text);
    }
    isDrawing.value = false;
  }
}

function handleMouseMove(event: MouseEvent) {
  const point = getNormalizedPoint(event);

  // 物体跟踪模式：更新选择框
  if (currentTool.value === 'object-track' && isSelectingObject.value) {
    selectionEnd.value = point;
    redraw(); // 重绘以显示选择框
    return;
  }

  // 普通标注模式
  if (!isDrawing.value) return;

  if (currentTool.value === 'pen') {
    currentPoints.value.push(point);
    drawPreview();
  } else {
    // 矩形和箭头：只记录起点和当前点
    if (currentPoints.value.length === 1) {
      currentPoints.value.push(point);
    } else {
      currentPoints.value[1] = point;
    }
    drawPreview();
  }
}

function handleMouseUp(event: MouseEvent) {
  // 物体跟踪模式：完成物体选择
  if (currentTool.value === 'object-track' && isSelectingObject.value && selectionStart.value && selectionEnd.value) {
    const bbox = getBoundingBox(selectionStart.value, selectionEnd.value);

    if (trackingService && bbox.width > 0.01 && bbox.height > 0.01) {
      const objectId = trackingService.addTrackedObject(bbox);
      trackedObjects.value.set(objectId, {
        id: objectId,
        bbox,
        confidence: 1.0,
        lastUpdate: Date.now(),
      });

      // 自动添加空间标注（使用箭头或框）
      addSpatialAnnotation(objectId, bbox);

      console.log('✅ AnnotationCanvas: 物体已添加跟踪', objectId, bbox);
    }

    isSelectingObject.value = false;
    selectionStart.value = null;
    selectionEnd.value = null;
    redraw();
    return;
  }

  // 普通标注模式
  if (!isDrawing.value) return;

  isDrawing.value = false;

  if (currentTool.value !== 'text' && currentPoints.value.length > 0) {
    finishDrawing();
  }
}

// 触摸事件
function handleTouchStart(event: TouchEvent) {
  event.preventDefault();
  const touch = event.touches[0];
  handleMouseDown(touch as any);
}

function handleTouchMove(event: TouchEvent) {
  event.preventDefault();
  const touch = event.touches[0];
  handleMouseMove(touch as any);
}

function handleTouchEnd(event: TouchEvent) {
  event.preventDefault();
  handleMouseUp({} as MouseEvent);
}

// 添加文字标注
function addTextAnnotation(point: Point, text: string) {
  const annotation: Annotation = {
    id: Date.now().toString(),
    toolType: 'text',
    points: [point],
    color: currentColor.value,
    strokeWidth: currentStrokeWidth.value,
    text,
    fontSize: 16,
  };

  annotations.value.push(annotation);
  redraw();

  // 发送标注数据
  emitAnnotation({
    action: 'draw',
    toolType: 'text',
    points: [point],
    color: currentColor.value,
    text,
    fontSize: 16,
    timestamp: Date.now(),
  });
}

// 完成绘制
function finishDrawing() {
  if (currentPoints.value.length === 0) return;

  const annotation: Annotation = {
    id: Date.now().toString(),
    toolType: currentTool.value,
    points: [...currentPoints.value],
    color: currentColor.value,
    strokeWidth: currentStrokeWidth.value,
  };

  annotations.value.push(annotation);
  redraw();

  // 发送标注数据
  emitAnnotation({
    action: 'draw',
    toolType: currentTool.value,
    points: [...currentPoints.value],
    color: currentColor.value,
    strokeWidth: currentStrokeWidth.value,
    timestamp: Date.now(),
  });

  currentPoints.value = [];
}

// 绘制预览
function drawPreview() {
  redraw();

  if (!ctx || currentPoints.value.length === 0) return;

  ctx.strokeStyle = currentColor.value;
  ctx.lineWidth = currentStrokeWidth.value;
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';

  drawAnnotation({
    id: 'preview',
    toolType: currentTool.value,
    points: currentPoints.value,
    color: currentColor.value,
    strokeWidth: currentStrokeWidth.value,
  });
}

// 重绘所有标注
function redraw() {
  if (!ctx || !canvas.value) return;

  // 清空画布
  ctx.clearRect(0, 0, canvas.value.width, canvas.value.height);

  // 先画 AI 识别框，标注始终叠加在最上层
  drawDetections();

  // 绘制物体跟踪框（只显示矩形标注的跟踪框，箭头标注不显示）
  trackedObjects.value.forEach((obj) => {
    // 检查是否有对应的空间定位标注，如果是箭头类型则不绘制跟踪框
    const hasArrowAnnotation = annotations.value.some(
      a => a.isSpatial && a.objectId === obj.id && a.toolType === 'arrow'
    );

    // 只有矩形标注或没有对应标注时才绘制跟踪框
    if (!hasArrowAnnotation) {
      drawTrackingBox(obj);
    }
  });

  // 绘制选择框（如果正在选择）
  if (isSelectingObject.value && selectionStart.value && selectionEnd.value) {
    drawSelectionBox(selectionStart.value, selectionEnd.value);
  }

  // 绘制所有标注
  annotations.value.forEach(annotation => {
    drawAnnotation(annotation);
  });
}

// 绘制单个标注
function drawAnnotation(annotation: Annotation) {
  if (!ctx || !canvas.value) return;

  const width = canvas.value.width;
  const height = canvas.value.height;

  ctx.strokeStyle = annotation.color;
  ctx.fillStyle = annotation.color;
  ctx.lineWidth = annotation.strokeWidth;
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';

  const pixelPoints = annotation.points.map(p => ({
    x: p.x * width,
    y: p.y * height,
  }));

  switch (annotation.toolType) {
    case 'pen':
      drawPath(pixelPoints);
      break;
    case 'rectangle':
      drawRectangle(pixelPoints);
      break;
    case 'arrow':
      drawArrow(pixelPoints);
      break;
    case 'text':
      drawText(pixelPoints[0], annotation.text || '', annotation.fontSize || 16);
      break;
  }
}

// 绘制路径
function drawPath(points: { x: number; y: number }[]) {
  if (!ctx || points.length < 2) return;

  ctx.beginPath();
  ctx.moveTo(points[0].x, points[0].y);

  for (let i = 1; i < points.length; i++) {
    ctx.lineTo(points[i].x, points[i].y);
  }

  ctx.stroke();
}

// 绘制矩形
function drawRectangle(points: { x: number; y: number }[]) {
  if (!ctx || points.length < 2) return;

  const width = points[1].x - points[0].x;
  const height = points[1].y - points[0].y;

  ctx.strokeRect(points[0].x, points[0].y, width, height);
}

// 绘制箭头
function drawArrow(points: { x: number; y: number }[]) {
  if (!ctx || points.length < 2) return;

  const start = points[0];
  const end = points[1];

  // 绘制线段
  ctx.beginPath();
  ctx.moveTo(start.x, start.y);
  ctx.lineTo(end.x, end.y);
  ctx.stroke();

  // 绘制箭头
  const angle = Math.atan2(end.y - start.y, end.x - start.x);
  const arrowSize = 15;

  ctx.beginPath();
  ctx.moveTo(end.x, end.y);
  ctx.lineTo(
    end.x - arrowSize * Math.cos(angle - Math.PI / 6),
    end.y - arrowSize * Math.sin(angle - Math.PI / 6)
  );
  ctx.moveTo(end.x, end.y);
  ctx.lineTo(
    end.x - arrowSize * Math.cos(angle + Math.PI / 6),
    end.y - arrowSize * Math.sin(angle + Math.PI / 6)
  );
  ctx.stroke();
}

// 绘制文字
function drawText(point: { x: number; y: number }, text: string, fontSize: number) {
  if (!ctx) return;

  ctx.font = `${fontSize}px Arial`;
  ctx.fillText(text, point.x, point.y);
}

// 从两个点计算边界框
function getBoundingBox(start: Point, end: Point): BoundingBox {
  const x = Math.min(start.x, end.x);
  const y = Math.min(start.y, end.y);
  const width = Math.abs(end.x - start.x);
  const height = Math.abs(end.y - start.y);

  return { x, y, width, height };
}

// 添加空间定位标注
function addSpatialAnnotation(objectId: string, bbox: BoundingBox) {
  let annotation: Annotation;
  let annotationData: AnnotationData;

  if (spatialAnnotationType.value === 'rectangle') {
    // 使用矩形框标注物体
    // 矩形的两个点：左上角和右下角
    const topLeft: Point = { x: bbox.x, y: bbox.y };
    const bottomRight: Point = {
      x: bbox.x + bbox.width,
      y: bbox.y + bbox.height,
    };

    // 相对位置：矩形框相对于物体的位置（左上角和右下角）
    const relativeTopLeft: Point = { x: 0, y: 0 };
    const relativeBottomRight: Point = { x: 1, y: 1 };

    annotation = {
      id: `spatial_${objectId}_${Date.now()}`,
      toolType: 'rectangle',
      points: [topLeft, bottomRight],
      color: currentColor.value,
      strokeWidth: currentStrokeWidth.value,
      objectId,
      bbox: { ...bbox },
      relativePosition: relativeTopLeft, // 使用左上角作为参考点
      isSpatial: true,
    };

    annotationData = {
      action: 'bind-object',
      toolType: 'rectangle',
      points: [topLeft, bottomRight],
      color: currentColor.value,
      strokeWidth: currentStrokeWidth.value,
      timestamp: Date.now(),
      objectId,
      bbox: { ...bbox },
      relativePosition: relativeTopLeft,
    };
  } else {
    // 使用箭头标注物体
    // 箭头起点：物体中心
    // 箭头终点：物体中心向右下方偏移（指向物体）
    const arrowStart: Point = {
      x: bbox.x + bbox.width * 0.5,
      y: bbox.y + bbox.height * 0.5,
    };
    const arrowEnd: Point = {
      x: bbox.x + bbox.width * 0.8,
      y: bbox.y + bbox.height * 0.8,
    };

    // 相对位置：箭头起点和终点相对于物体的位置
    const relativeStart: Point = { x: 0.5, y: 0.5 }; // 起点在物体中心
    const relativeEnd: Point = { x: 0.8, y: 0.8 }; // 终点在物体中心向右下方

    annotation = {
      id: `spatial_${objectId}_${Date.now()}`,
      toolType: 'arrow',
      points: [arrowStart, arrowEnd],
      color: currentColor.value,
      strokeWidth: currentStrokeWidth.value,
      objectId,
      bbox: { ...bbox },
      relativePosition: relativeStart, // 使用起点作为参考点
      // 保存终点相对位置（使用扩展字段）
      relativeEnd: relativeEnd,
      isSpatial: true,
    } as any;

    annotationData = {
      action: 'bind-object',
      toolType: 'arrow',
      points: [arrowStart, arrowEnd],
      color: currentColor.value,
      strokeWidth: currentStrokeWidth.value,
      timestamp: Date.now(),
      objectId,
      bbox: { ...bbox },
      relativePosition: relativeStart,
      relativeEnd: relativeEnd, // 保存终点相对位置
    } as any;
  }

  annotations.value.push(annotation);
  redraw();

  // 发送标注数据
  emitAnnotation(annotationData);
}

// 更新跟踪物体
function updateTrackedObjects(objects: TrackedObject[]) {
  objects.forEach((obj) => {
    trackedObjects.value.set(obj.id, obj);
  });
}

// 更新空间定位标注
function updateSpatialAnnotations(objects: TrackedObject[]) {
  objects.forEach((obj) => {
    // 找到绑定到此物体的标注
    const spatialAnnotations = annotations.value.filter(
      a => a.isSpatial && a.objectId === obj.id
    );

    spatialAnnotations.forEach((annotation) => {
      // 更新边界框
      annotation.bbox = { ...obj.bbox };

      // 更新标注位置（基于相对位置和工具类型）
      if (annotation.relativePosition && annotation.bbox) {
        if (annotation.toolType === 'rectangle') {
          // 矩形：更新两个点（左上角和右下角）
          annotation.points = [
            {
              x: annotation.bbox.x,
              y: annotation.bbox.y,
            },
            {
              x: annotation.bbox.x + annotation.bbox.width,
              y: annotation.bbox.y + annotation.bbox.height,
            },
          ];
        } else if (annotation.toolType === 'arrow') {
          // 箭头：根据相对位置更新起点和终点
          const relativeStart = annotation.relativePosition || { x: 0.5, y: 0.5 };
          const relativeEnd = (annotation as any).relativeEnd || { x: 0.8, y: 0.8 };

          // 计算起点（物体中心）
          const startX = annotation.bbox.x + relativeStart.x * annotation.bbox.width;
          const startY = annotation.bbox.y + relativeStart.y * annotation.bbox.height;

          // 计算终点（相对于起点或物体的位置）
          const endX = annotation.bbox.x + relativeEnd.x * annotation.bbox.width;
          const endY = annotation.bbox.y + relativeEnd.y * annotation.bbox.height;

          annotation.points = [
            { x: startX, y: startY },
            { x: endX, y: endY },
          ];
        } else {
          // 其他类型（如text）：使用相对位置计算
          annotation.points = [{
            x: annotation.bbox.x + annotation.relativePosition.x * annotation.bbox.width,
            y: annotation.bbox.y + annotation.relativePosition.y * annotation.bbox.height,
          }];
        }
      }

      // 发送更新消息
      emitAnnotation({
        action: 'update-object',
        timestamp: Date.now(),
        objectId: obj.id,
        bbox: { ...obj.bbox },
      });
    });
  });

  // 重绘
  redraw();
}

// 绘制跟踪框
function drawTrackingBox(obj: TrackedObject) {
  if (!ctx || !canvas.value) return;

  const width = canvas.value.width;
  const height = canvas.value.height;

  const x = obj.bbox.x * width;
  const y = obj.bbox.y * height;
  const w = obj.bbox.width * width;
  const h = obj.bbox.height * height;

  // 绘制边界框
  ctx.strokeStyle = '#00FF00';
  ctx.lineWidth = 2;
  ctx.setLineDash([5, 5]);
  ctx.strokeRect(x, y, w, h);
  ctx.setLineDash([]);

  // 绘制标签
  if (obj.label) {
    ctx.fillStyle = 'rgba(0, 255, 0, 0.8)';
    ctx.font = '14px Arial';
    ctx.fillText(obj.label, x, y - 5);
  }

  // 绘制置信度
  ctx.fillStyle = 'rgba(255, 255, 255, 0.8)';
  ctx.font = '12px Arial';
  ctx.fillText(
    `${Math.round(obj.confidence * 100)}%`,
    x + w - 40,
    y + 15
  );
}

// 绘制 AI 目标识别框（坐标从视频帧归一化坐标映射到 object-fit: contain 后的显示区域）
const AI_COLORS: Record<string, string> = {
  person: '#00E5FF',
  bottle: '#FFB300',
  cup: '#B388FF',
  'wine glass': '#B388FF',
  'cell phone': '#69F0AE',
  laptop: '#69F0AE',
  book: '#FFD740',
  chair: '#FF8A65',
}
const AI_FALLBACK_COLORS = ['#FF5252', '#40C4FF', '#FFD740', '#69F0AE', '#B388FF', '#FF8A65']

function colorForDetection(det: Detection): string {
  return AI_COLORS[det.label] || AI_FALLBACK_COLORS[det.classId % AI_FALLBACK_COLORS.length]
}

/** 视频按 object-fit: contain 显示时，在画布上的实际内容区域 */
function getVideoContentRect() {
  const cw = canvas.value!.width
  const ch = canvas.value!.height
  const vw = videoElement.value?.videoWidth || 0
  const vh = videoElement.value?.videoHeight || 0
  if (!vw || !vh) return { x: 0, y: 0, width: cw, height: ch }

  const scale = Math.min(cw / vw, ch / vh)
  const width = vw * scale
  const height = vh * scale
  return { x: (cw - width) / 2, y: (ch - height) / 2, width, height }
}

function drawDetections() {
  if (!ctx || !canvas.value || aiDetections.value.length === 0) return

  const rect = getVideoContentRect()
  ctx.font = '600 13px Arial, sans-serif'
  ctx.textBaseline = 'middle'

  for (const det of aiDetections.value) {
    const color = colorForDetection(det)
    const x = rect.x + det.bbox.x * rect.width
    const y = rect.y + det.bbox.y * rect.height
    const w = det.bbox.width * rect.width
    const h = det.bbox.height * rect.height

    // 识别框
    ctx.strokeStyle = color
    ctx.lineWidth = 2
    ctx.strokeRect(x, y, w, h)

    // 类别 + 置信度标签
    const text = `${det.labelZh} ${Math.round(det.score * 100)}%`
    const textWidth = ctx.measureText(text).width
    const labelHeight = 20
    const labelX = x
    const labelY = y - labelHeight >= rect.y ? y - labelHeight : y

    ctx.fillStyle = 'rgba(0, 0, 0, 0.72)'
    ctx.fillRect(labelX, labelY, textWidth + 12, labelHeight)
    ctx.fillStyle = color
    ctx.fillText(text, labelX + 6, labelY + labelHeight / 2)
  }

  ctx.textBaseline = 'alphabetic'
}

// 绘制选择框
function drawSelectionBox(start: Point, end: Point) {
  if (!ctx || !canvas.value) return;

  const width = canvas.value.width;
  const height = canvas.value.height;

  const x = Math.min(start.x, end.x) * width;
  const y = Math.min(start.y, end.y) * height;
  const w = Math.abs(end.x - start.x) * width;
  const h = Math.abs(end.y - start.y) * height;

  // 绘制选择框
  ctx.strokeStyle = '#FF0000';
  ctx.lineWidth = 2;
  ctx.setLineDash([5, 5]);
  ctx.strokeRect(x, y, w, h);
  ctx.setLineDash([]);

  // 填充半透明背景
  ctx.fillStyle = 'rgba(255, 0, 0, 0.1)';
  ctx.fillRect(x, y, w, h);
}

// 撤销
function undo() {
  if (annotations.value.length > 0) {
    const removedAnnotation = annotations.value.pop();

    // 如果是空间定位标注，移除对应的跟踪物体
    if (removedAnnotation && removedAnnotation.isSpatial && removedAnnotation.objectId) {
      if (trackingService) {
        trackingService.removeTrackedObject(removedAnnotation.objectId);
      }
      trackedObjects.value.delete(removedAnnotation.objectId);
      console.log('✅ AnnotationCanvas: 已移除跟踪物体', removedAnnotation.objectId);
    }

    redraw();

    emitAnnotation({
      action: 'undo',
      timestamp: Date.now(),
    });
  }
}

// 清空
function clear() {
  // 移除所有空间定位标注对应的跟踪物体
  if (trackingService) {
    annotations.value.forEach((annotation) => {
      if (annotation.isSpatial && annotation.objectId) {
        trackingService.removeTrackedObject(annotation.objectId);
      }
    });
  }

  // 清空所有标注和跟踪物体
  annotations.value = [];
  trackedObjects.value.clear();

  // 只有在非物体跟踪模式下才停止跟踪服务
  // 如果当前是物体跟踪模式，保持跟踪服务运行，以便继续选择物体
  if (trackingService && currentTool.value !== 'object-track') {
    trackingService.stopTracking();
  }

  redraw();

  emitAnnotation({
    action: 'clear',
    timestamp: Date.now(),
  });

  console.log('✅ AnnotationCanvas: 已清空所有标注和跟踪物体');
}

// 发送标注数据
function emitAnnotation(data: AnnotationData) {
  emit('annotation', data);
}

// 接收远程标注（供父组件调用）
function receiveAnnotation(data: AnnotationData) {
  if (data.action === 'clear') {
    // 移除所有空间定位标注对应的跟踪物体
    if (trackingService) {
      annotations.value.forEach((annotation) => {
        if (annotation.isSpatial && annotation.objectId) {
          trackingService.removeTrackedObject(annotation.objectId);
        }
      });
    }

    // 清空所有标注和跟踪物体
    annotations.value = [];
    trackedObjects.value.clear();

    // 只有在非物体跟踪模式下才停止跟踪服务
    // 如果当前是物体跟踪模式，保持跟踪服务运行，以便继续选择物体
    if (trackingService && currentTool.value !== 'object-track') {
      trackingService.stopTracking();
    }

    redraw();
  } else if (data.action === 'undo') {
    if (annotations.value.length > 0) {
      const removedAnnotation = annotations.value.pop();

      // 如果是空间定位标注，移除对应的跟踪物体
      if (removedAnnotation && removedAnnotation.isSpatial && removedAnnotation.objectId) {
        if (trackingService) {
          trackingService.removeTrackedObject(removedAnnotation.objectId);
        }
        trackedObjects.value.delete(removedAnnotation.objectId);
      }

      redraw();
    }
  } else if (data.action === 'draw' && data.toolType && data.points) {
    const annotation: Annotation = {
      id: Date.now().toString(),
      toolType: data.toolType,
      points: data.points,
      color: data.color || '#FF0000',
      strokeWidth: data.strokeWidth || 4,
      text: data.text,
      fontSize: data.fontSize,
      // 空间定位标注相关
      objectId: data.objectId,
      bbox: data.bbox,
      relativePosition: data.relativePosition,
      relativeEnd: (data as any).relativeEnd, // 箭头终点相对位置
      isSpatial: !!data.objectId,
    };
    annotations.value.push(annotation);
    redraw();
  } else if (data.action === 'update-object' && data.objectId && data.bbox) {
    // 更新空间定位标注
    const annotation = annotations.value.find(a => a.objectId === data.objectId);
    if (annotation && annotation.isSpatial) {
      annotation.bbox = data.bbox;
      // 更新标注位置
      if (annotation.relativePosition && annotation.bbox) {
        annotation.points = [{
          x: annotation.bbox.x + annotation.relativePosition.x * annotation.bbox.width,
          y: annotation.bbox.y + annotation.relativePosition.y * annotation.bbox.height,
        }];
      }
      redraw();
    }
  }
}

// 获取视频元素（供父组件访问）
function getVideoElement(): HTMLVideoElement | null {
  return videoElement.value || null;
}

// 清空标注（供外部调用，不发送消息）
function clearAnnotations() {
  // 移除所有空间定位标注对应的跟踪物体
  if (trackingService) {
    annotations.value.forEach((annotation) => {
      if (annotation.isSpatial && annotation.objectId) {
        trackingService.removeTrackedObject(annotation.objectId);
      }
    });
  }

  // 清空所有标注和跟踪物体
  annotations.value = [];
  trackedObjects.value.clear();

  // 只有在非物体跟踪模式下才停止跟踪服务
  // 如果当前是物体跟踪模式，保持跟踪服务运行，以便继续选择物体
  if (trackingService && currentTool.value !== 'object-track') {
    trackingService.stopTracking();
  }

  redraw();
}

// 暴露方法给父组件
defineExpose({
  receiveAnnotation,
  resizeCanvas,
  getVideoElement,
  clear: clearAnnotations,  // 🔧 暴露clear方法供父组件调用
});
</script>

<style scoped>
.annotation-container {
  position: relative;
  width: 100%;
  height: 100%;
  background: #000;
}

.video {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.annotation-canvas {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  cursor: crosshair;
}

.tracking-canvas {
  position: absolute;
  top: 0;
  left: 0;
  width: 0;
  height: 0;
  visibility: hidden;
  pointer-events: none;
}

/* AI 识别结果摘要 */
.ai-badge {
  position: absolute;
  top: 72px;
  left: 16px;
  z-index: 15;
  display: flex;
  align-items: center;
  gap: 8px;
  max-width: 70%;
  padding: 7px 12px;
  border-radius: 16px;
  background: rgba(0, 0, 0, 0.62);
  color: #fff;
  font-size: 13px;
  font-weight: 500;
  backdrop-filter: blur(6px);
  pointer-events: none;
}

.ai-dot {
  flex: 0 0 auto;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #888;
}

.ai-dot.active {
  background: #42b983;
  box-shadow: 0 0 0 3px rgba(66, 185, 131, 0.25);
}

.ai-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ai-ms {
  flex: 0 0 auto;
  color: rgba(255, 255, 255, 0.6);
  font-size: 11px;
}

.toolbar {
  position: absolute;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  justify-content: center;
  width: max-content;
  max-width: calc(100% - 32px);
  padding: 12px 16px;
  background: rgba(0, 0, 0, 0.8);
  border-radius: 8px;
  backdrop-filter: blur(10px);
}

.tool-btn, .action-btn {
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 6px;
  color: white;
  cursor: pointer;
  font-size: 18px;
  transition: all 0.2s;
}

.tool-btn:hover, .action-btn:hover {
  background: rgba(255, 255, 255, 0.2);
  transform: scale(1.05);
}

.tool-btn.active {
  background: #42b983;
  border-color: #42b983;
}

.separator {
  width: 1px;
  height: 24px;
  background: rgba(255, 255, 255, 0.2);
}

.color-picker {
  width: 40px;
  height: 32px;
  border: none;
  border-radius: 6px;
  cursor: pointer;
}

.stroke-width-select {
  padding: 6px 10px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 6px;
  color: white;
  cursor: pointer;
}

.stroke-width-select option {
  background: #333;
  color: white;
}

.action-btn {
  font-size: 14px;
}

.spatial-type-label {
  color: white;
  font-size: 12px;
  margin-right: 4px;
}

.spatial-type-select {
  padding: 4px 8px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 6px;
  color: white;
  cursor: pointer;
  font-size: 12px;
}

.spatial-type-select option {
  background: #333;
  color: white;
}
</style>

