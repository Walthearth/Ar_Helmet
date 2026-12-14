/**
 * 浏览器端目标检测服务（Worker 版）
 *
 * 推理、NCHW 转换与 NMS 都在 Web Worker（见 src/workers/aiWorker.ts）。
 * 主线程只做一次 640×640 letterbox 绘制（GPU 加速的 drawImage）并取像素，
 * 再以 transferable ArrayBuffer 零拷贝交给 Worker，避免约 300ms/帧的同步阻塞。
 *
 * 对外 API 与旧版保持一致：ready / init() / detect(source) → Detection[]
 * 坐标仍归一化到 0~1，类别、置信度、输出结构不变。
 */

import type { Detection } from '../workers/aiWorker'

export type { Detection }

const INPUT_SIZE = 640

export class ObjectDetectionService {
  private worker: Worker | null = null
  private readyFlag = false
  private initPromise: Promise<void> | null = null
  private seq = 0
  private prepCanvas: HTMLCanvasElement | null = null
  private prepCtx: CanvasRenderingContext2D | null = null
  private pending = new Map<
    number,
    (r: { detections: Detection[]; inferMs: number; error?: string }) => void
  >()

  get ready(): boolean {
    return this.readyFlag
  }

  init(): Promise<void> {
    if (this.initPromise) return this.initPromise
    this.initPromise = new Promise<void>((resolve, reject) => {
      try {
        this.worker = new Worker(new URL('../workers/aiWorker.ts', import.meta.url), {
          type: 'module',
        })
      } catch (e) {
        reject(e)
        return
      }

      const timer = window.setTimeout(() => reject(new Error('AI Worker 初始化超时')), 30000)

      this.worker.onmessage = (ev: MessageEvent) => {
        const msg = ev.data
        if (!msg || typeof msg !== 'object') return
        if (msg.type === 'ready') {
          window.clearTimeout(timer)
          this.readyFlag = true
          resolve()
          return
        }
        if (msg.type === 'error') {
          window.clearTimeout(timer)
          reject(new Error(msg.message || 'AI Worker 加载失败'))
          return
        }
        if (msg.type === 'result') {
          const cb = this.pending.get(msg.id)
          if (cb) {
            this.pending.delete(msg.id)
            cb({ detections: msg.detections || [], inferMs: msg.inferMs || 0, error: msg.error })
          }
        }
      }
      this.worker.onerror = (e) => {
        window.clearTimeout(timer)
        this.failAll(new Error(e.message || 'AI Worker 运行异常'))
        reject(new Error(e.message || 'AI Worker 运行异常'))
      }
      this.worker.onmessageerror = () => {
        this.failAll(new Error('AI Worker 消息反序列化失败'))
      }

      const base = import.meta.env.BASE_URL || '/'
      this.worker.postMessage({ type: 'init', base })
    })
    return this.initPromise
  }

  /**
   * 对一帧画面做推理（异步、不阻塞主线程）
   * @param source 视频元素 / 图片 / 画布
   */
  async detect(source: HTMLVideoElement | HTMLImageElement | HTMLCanvasElement): Promise<Detection[]> {
    if (!this.worker || !this.readyFlag) {
      throw new Error('检测模型尚未加载')
    }
    const { width, height } = getSourceSize(source)
    if (!width || !height) return []

    const ctx = this.ensurePrep()
    // letterbox：等比缩放后居中，空白处填黑（与离线复核脚本一致）
    const scale = Math.min(INPUT_SIZE / width, INPUT_SIZE / height)
    const drawW = width * scale
    const drawH = height * scale
    const padX = (INPUT_SIZE - drawW) / 2
    const padY = (INPUT_SIZE - drawH) / 2
    ctx.fillStyle = '#000'
    ctx.fillRect(0, 0, INPUT_SIZE, INPUT_SIZE)
    ctx.drawImage(source, 0, 0, width, height, padX, padY, drawW, drawH)

    // getImageData 在 640×640 上约 1~3ms；buffer 直接转移给 Worker，不拷贝大数组
    const img = ctx.getImageData(0, 0, INPUT_SIZE, INPUT_SIZE)
    const pixels = img.data.buffer as ArrayBuffer
    const id = ++this.seq

    return new Promise<Detection[]>((resolve, reject) => {
      const timer = window.setTimeout(() => {
        this.pending.delete(id)
        // 明确抛出超时，交给上层计数并在连续超时后重建 Worker
        reject(new Error('AI Worker 响应超时'))
      }, 5000)
      this.pending.set(id, (r) => {
        window.clearTimeout(timer)
        if (r.error) {
          reject(new Error(r.error))
          return
        }
        resolve(r.detections)
      })
      this.worker!.postMessage(
        { type: 'detect', id, pixels, width, height, scale, padX, padY },
        [pixels],
      )
    })
  }

  /** 复用同一块 640×640 画布，避免每帧新建 canvas 造成 GC 抖动 */
  private ensurePrep(): CanvasRenderingContext2D {
    if (!this.prepCanvas) {
      this.prepCanvas = document.createElement('canvas')
      this.prepCanvas.width = INPUT_SIZE
      this.prepCanvas.height = INPUT_SIZE
      this.prepCtx = this.prepCanvas.getContext('2d', { willReadFrequently: true })
    }
    if (!this.prepCtx) throw new Error('无法创建预处理画布')
    return this.prepCtx
  }

  /** Worker 异常时让所有在途请求立即失败，避免主线程无限等待 */
  private failAll(err: Error) {
    for (const cb of this.pending.values()) {
      try {
        cb({ detections: [], inferMs: 0, error: err.message })
      } catch {
        // ignore
      }
    }
    this.pending.clear()
  }

  dispose() {
    this.pending.clear()
    this.worker?.terminate()
    this.worker = null
    this.readyFlag = false
    this.initPromise = null
    this.prepCanvas = null
    this.prepCtx = null
  }
}

function getSourceSize(source: HTMLVideoElement | HTMLImageElement | HTMLCanvasElement) {
  if (source instanceof HTMLVideoElement) {
    return { width: source.videoWidth, height: source.videoHeight }
  }
  if (source instanceof HTMLImageElement) {
    return { width: source.naturalWidth, height: source.naturalHeight }
  }
  return { width: source.width, height: source.height }
}
