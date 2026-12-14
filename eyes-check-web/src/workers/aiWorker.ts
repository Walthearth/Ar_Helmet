/**
 * AI 目标检测 Web Worker
 *
 * 把 ONNX Runtime 推理、预处理（letterbox）与 NMS 全部放到 Worker 线程，
 * 主线程只负责取帧（createImageBitmap）与绘制结果，避免约 300ms/帧的同步阻塞。
 *
 * 输出契约与主线程版本保持一致：类别、置信度、归一化坐标（0~1）、
 * frameW/frameH、inferMs，供上层原样下发 ai-detection。
 */

import * as ort from 'onnxruntime-web/wasm'

export interface Detection {
  classId: number
  label: string
  labelZh: string
  score: number
  bbox: { x: number; y: number; width: number; height: number }
}

const INPUT_SIZE = 640
const MIN_SCORE = 0.3
const IOU_THRESHOLD = 0.45
const MAX_DETECTIONS = 20

const COCO_NAMES = [
  'person', 'bicycle', 'car', 'motorcycle', 'airplane', 'bus', 'train', 'truck', 'boat', 'traffic light',
  'fire hydrant', 'stop sign', 'parking meter', 'bench', 'bird', 'cat', 'dog', 'horse', 'sheep', 'cow',
  'elephant', 'bear', 'zebra', 'giraffe', 'backpack', 'umbrella', 'handbag', 'tie', 'suitcase', 'frisbee',
  'skis', 'snowboard', 'sports ball', 'kite', 'baseball bat', 'baseball glove', 'skateboard', 'surfboard',
  'tennis racket', 'bottle', 'wine glass', 'cup', 'fork', 'knife', 'spoon', 'bowl', 'banana', 'apple',
  'sandwich', 'orange', 'broccoli', 'carrot', 'hot dog', 'pizza', 'donut', 'cake', 'chair', 'couch',
  'potted plant', 'bed', 'dining table', 'toilet', 'tv', 'laptop', 'mouse', 'remote', 'keyboard',
  'cell phone', 'microwave', 'oven', 'toaster', 'sink', 'refrigerator', 'book', 'clock', 'vase',
  'scissors', 'teddy bear', 'hair drier', 'toothbrush',
]

const INTERESTED_LABELS: Record<string, string> = {
  person: '人',
  bottle: '水瓶',
  cup: '杯子',
  'wine glass': '玻璃杯',
  'cell phone': '手机',
  laptop: '笔记本电脑',
  book: '书本',
  backpack: '背包',
  handbag: '手提包',
  umbrella: '雨伞',
  chair: '椅子',
  keyboard: '键盘',
  mouse: '鼠标',
  remote: '遥控器',
  scissors: '剪刀',
  clock: '时钟',
  tv: '显示器',
  'dining table': '桌子',
}

let session: ort.InferenceSession | null = null
let inputName = ''
let outputName = ''
let activeEp = ''

async function init(base: string) {
  ort.env.wasm.wasmPaths = { wasm: `${base}ai/ort/ort-wasm-simd-threaded.wasm` }
  // 单线程 WASM：不依赖 SharedArrayBuffer，因此 nginx 无需 COOP/COEP
  ort.env.wasm.numThreads = 1
  ort.env.logLevel = 'error'

  // 仅使用单线程 WASM：Worker 内的 WebGL 后端在部分机型/驱动上会创建成功但
  // session.run 长期无响应（表现为约 10s 后识别停止），因此这里固定 wasm。
  // 单线程 WASM 不依赖 SharedArrayBuffer，nginx 无需 COOP/COEP。
  session = await ort.InferenceSession.create(`${base}ai/yolov8n-640.onnx`, {
    executionProviders: ['wasm'],
    graphOptimizationLevel: 'all',
  })
  activeEp = 'wasm'
  inputName = session.inputNames[0]
  outputName = session.outputNames[0]

  console.log(`✅ AI Worker: 模型加载完成，执行后端=${activeEp}`)
}

function pixelsToTensor(pixels: Uint8ClampedArray) {
  // 主线程已完成 letterbox 绘制，这里只做 RGB→NCHW 的 0~1 归一化
  const plane = INPUT_SIZE * INPUT_SIZE
  const data = new Float32Array(3 * plane)
  for (let i = 0; i < plane; i++) {
    const p = i * 4
    data[i] = pixels[p] / 255
    data[plane + i] = pixels[p + 1] / 255
    data[2 * plane + i] = pixels[p + 2] / 255
  }
  return data
}

function postprocess(
  output: ort.Tensor,
  width: number,
  height: number,
  scale: number,
  padX: number,
  padY: number,
): Detection[] {
  const dims = output.dims as number[]
  const values = output.data as Float32Array
  if (dims.length !== 3) return []

  const numClasses = dims[1] - 4
  const numAnchors = dims[2]
  const stride = numAnchors
  const candidates: Detection[] = []

  for (let i = 0; i < numAnchors; i++) {
    let bestScore = 0
    let bestClass = -1
    for (let c = 0; c < numClasses; c++) {
      const score = values[(4 + c) * stride + i]
      if (score > bestScore) {
        bestScore = score
        bestClass = c
      }
    }
    if (bestScore < MIN_SCORE || bestClass < 0) continue

    const label = COCO_NAMES[bestClass]
    const labelZh = INTERESTED_LABELS[label]
    if (!labelZh) continue

    const cx = values[i]
    const cy = values[stride + i]
    const bw = values[2 * stride + i]
    const bh = values[3 * stride + i]

    const x1 = Math.max(0, (cx - bw / 2 - padX) / scale)
    const y1 = Math.max(0, (cy - bh / 2 - padY) / scale)
    const x2 = Math.min(width, (cx + bw / 2 - padX) / scale)
    const y2 = Math.min(height, (cy + bh / 2 - padY) / scale)
    if (x2 <= x1 || y2 <= y1) continue

    candidates.push({
      classId: bestClass,
      label,
      labelZh,
      score: bestScore,
      bbox: {
        x: x1 / width,
        y: y1 / height,
        width: (x2 - x1) / width,
        height: (y2 - y1) / height,
      },
    })
  }

  return nms(candidates, IOU_THRESHOLD).slice(0, MAX_DETECTIONS)
}

function nms(detections: Detection[], iouThreshold: number): Detection[] {
  const sorted = detections.slice().sort((a, b) => b.score - a.score)
  const kept: Detection[] = []
  for (const det of sorted) {
    const overlapped = kept.some(
      (k) => k.classId === det.classId && iou(k.bbox, det.bbox) > iouThreshold,
    )
    if (!overlapped) kept.push(det)
  }
  return kept
}

function iou(a: Detection['bbox'], b: Detection['bbox']): number {
  const x1 = Math.max(a.x, b.x)
  const y1 = Math.max(a.y, b.y)
  const x2 = Math.min(a.x + a.width, b.x + b.width)
  const y2 = Math.min(a.y + a.height, b.y + b.height)
  const inter = Math.max(0, x2 - x1) * Math.max(0, y2 - y1)
  if (inter <= 0) return 0
  const union = a.width * a.height + b.width * b.height - inter
  return union > 0 ? inter / union : 0
}

self.onmessage = async (ev: MessageEvent) => {
  const msg = ev.data
  if (!msg || typeof msg !== 'object') return

  if (msg.type === 'init') {
    try {
      await init(msg.base || '/')
      ;(self as any).postMessage({ type: 'ready', ep: activeEp })
    } catch (e: any) {
      ;(self as any).postMessage({ type: 'error', message: String(e?.message || e) })
    }
    return
  }

  if (msg.type === 'detect') {
    const { id, pixels, width, height, scale, padX, padY } = msg as {
      id: number
      pixels: ArrayBuffer
      width: number
      height: number
      scale: number
      padX: number
      padY: number
    }
    const t0 = performance.now()
    try {
      if (!session) throw new Error('模型尚未加载')
      const u8 = new Uint8ClampedArray(pixels)
      const data = pixelsToTensor(u8)
      const tensor = new ort.Tensor('float32', data, [1, 3, INPUT_SIZE, INPUT_SIZE])
      const outputs = await session.run({ [inputName]: tensor })
      const output = outputs[outputName] || outputs[session.outputNames[0]]
      const detections = postprocess(output, width, height, scale, padX, padY)
      ;(self as any).postMessage(
        {
          type: 'result',
          id,
          detections,
          frameW: width,
          frameH: height,
          inferMs: Math.round(performance.now() - t0),
          ep: activeEp,
        },
        [],
      )
    } catch (e: any) {
      ;(self as any).postMessage({ type: 'result', id, detections: [], frameW: width, frameH: height, inferMs: 0, error: String(e?.message || e) })
    }
  }
}
