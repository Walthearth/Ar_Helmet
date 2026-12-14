/**
 * 本地验证入口：把一段本地视频/静态图当作“远程通话视频流”喂给 AnnotationCanvas，
 * 用于在没有真机、没有真实 WebRTC 通话的情况下验证模型加载、逐帧推理、
 * 识别框与结果摘要。
 *
 * 运行：npx vite，浏览器打开 http://localhost:5173/ai-verify.html
 */
import { createApp, h, ref } from 'vue'
import AnnotationCanvas from './components/AnnotationCanvas.vue'
import { ObjectDetectionService } from './services/ObjectDetectionService'

async function detectOnImage(image: HTMLImageElement) {
  const service = new ObjectDetectionService()
  await service.init()
  const startedAt = performance.now()
  const detections = await service.detect(image)
  const cost = Math.round(performance.now() - startedAt)
  service.dispose()
  return { detections, cost }
}

/** 用本地 webm 模拟眼镜端推流；失败时退化为“画布静态帧推流” */
async function createDemoStream(image: HTMLImageElement): Promise<MediaStream> {
  try {
    const video = document.createElement('video')
    video.src = '/ai/samples/demo.webm'
    video.muted = true
    video.loop = true
    video.playsInline = true
    video.setAttribute('data-test-source', '1')
    video.style.cssText = 'position:fixed;left:-9999px;top:0;width:2px;height:2px;'
    document.body.appendChild(video)
    await new Promise<void>((resolve, reject) => {
      video.onloadeddata = () => resolve()
      video.onerror = () => reject(new Error('demo.webm 加载失败'))
    })
    await video.play()
    const capture = (
      video as HTMLVideoElement & { captureStream: (fps?: number) => MediaStream }
    ).captureStream.bind(video)
    return capture(5)
  } catch (error) {
    console.warn('视频流模拟失败，回退到画布推流', error)
    const source = document.createElement('canvas')
    source.width = 1280
    source.height = 960
    const sourceCtx = source.getContext('2d')!
    const drawFrame = () => sourceCtx.drawImage(image, 0, 0, source.width, source.height)
    drawFrame()
    window.setInterval(drawFrame, 200)
    return source.captureStream(5)
  }
}

async function bootstrap() {
  const image = new Image()
  image.src = '/ai/samples/technician_bottle.jpg'
  await image.decode()

  const stream = await createDemoStream(image)
  // 先挂载空流，再赋值，触发与真实调用中“流晚到”一致的 watch 流程
  const streamRef = ref<MediaStream | null>(null)
  createApp({
    render: () => h(AnnotationCanvas, { stream: streamRef.value }),
  }).mount('#app')
  streamRef.value = stream

  // 诊断入口（仅验证页存在，不影响正式功能）
  Object.assign(window, {
    __aiTestImage: () => detectOnImage(image),
    __aiProbe: () => {
      const video = document.querySelector('.annotation-container video') as HTMLVideoElement | null
      const canvas = document.querySelector('canvas.annotation-canvas') as HTMLCanvasElement | null
      const badge = document.querySelector('.ai-badge')?.textContent?.trim()
      return {
        videoWidth: video?.videoWidth,
        videoHeight: video?.videoHeight,
        readyState: video?.readyState,
        currentTime: video?.currentTime,
        paused: video?.paused,
        canvasSize: canvas ? [canvas.width, canvas.height] : null,
        badge,
      }
    },
  })

  // 诊断面板：headless 截图时也能看到视频状态与静态图推理结果
  const panel = document.createElement('div')
  panel.style.cssText =
    'position:fixed;right:12px;top:12px;z-index:99;background:rgba(0,0,0,.82);color:#9fe;' +
    'font:12px/1.5 Consolas,monospace;padding:8px;white-space:pre;max-width:440px'
  document.body.appendChild(panel)

  let staticResult = '静态图检测：运行中…'
  detectOnImage(image)
    .then(({ detections, cost }) => {
      staticResult = `静态图检测：${detections.length} 个目标，${cost}ms ${detections
        .map((d) => `${d.labelZh} ${Math.round(d.score * 100)}%`)
        .join(', ')}`
    })
    .catch((error) => {
      staticResult = `静态图检测失败：${error}`
    })

  window.setInterval(() => {
    const probe = (window as any).__aiProbe()
    panel.textContent = `video ${probe.videoWidth}x${probe.videoHeight} readyState=${probe.readyState} paused=${probe.paused} t=${(probe.currentTime || 0).toFixed(2)}\nbadge: ${probe.badge}\n${staticResult}`
  }, 1000)
}

bootstrap().catch((error) => {
  console.error('验证页面启动失败', error)
  const app = document.getElementById('app')
  if (app) app.textContent = `验证页面启动失败：${error}`
})
