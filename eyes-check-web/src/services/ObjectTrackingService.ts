/**
 * 物体跟踪服务
 * 使用模板匹配和特征点跟踪实现物体跟踪
 */

import type { BoundingBox, TrackedObject, Point } from '../types/annotation';

export class ObjectTrackingService {
  private videoElement: HTMLVideoElement | null = null;
  private trackingCanvas: HTMLCanvasElement | null = null;
  private trackingCtx: CanvasRenderingContext2D | null = null;
  private isTracking = false;
  private trackedObjects: Map<string, TrackedObject> = new Map();
  private trackingInterval: number | null = null;
  private frameCount = 0;
  private templateCache: Map<string, ImageData> = new Map();
  // 保存原始边界框的宽高比
  private originalAspectRatios: Map<string, number> = new Map();
  // 保存原始边界框的尺寸（用于保持大小）
  private originalBboxSizes: Map<string, { width: number; height: number }> = new Map();
  // 保存平滑后的边界框（用于减少抖动）
  private smoothedBboxes: Map<string, BoundingBox> = new Map();
  // 保存物体速度（用于预测位置）
  private velocities: Map<string, { vx: number; vy: number }> = new Map();
  // 保存上一帧的位置（用于计算速度）
  private previousPositions: Map<string, { x: number; y: number; timestamp: number }> = new Map();
  
  // 回调函数
  private onObjectUpdateCallback: ((objects: TrackedObject[]) => void) | null = null;
  
  // 跟踪参数
  private readonly TRACKING_FPS = 20; // 跟踪帧率（提高以提高响应速度）
  private readonly TEMPLATE_SIZE = 64; // 模板大小
  private readonly MATCH_THRESHOLD = 0.55; // 匹配阈值（进一步降低以提高跟踪成功率）
  private readonly MAX_TRACKING_DISTANCE = 0.2; // 最大跟踪距离（归一化）
  private readonly SMOOTHING_FACTOR = 0.7; // 位置平滑因子（提高响应速度，减少延迟）
  private readonly VELOCITY_SMOOTHING = 0.6; // 速度平滑因子（提高响应速度）
  private readonly MIN_MOVE_THRESHOLD = 0.001; // 最小移动阈值（归一化，小于此值视为静止）
  private readonly VELOCITY_DECAY = 0.6; // 速度衰减因子（加快衰减，避免静止时误移动）
  private readonly TRACKING_UPDATE_INTERVAL = 1; // 跟踪更新间隔（每帧都更新，提高响应速度）

  /**
   * 初始化跟踪服务
   */
  init(videoElement: HTMLVideoElement, canvas: HTMLCanvasElement) {
    this.videoElement = videoElement;
    this.trackingCanvas = canvas;
    this.trackingCtx = canvas.getContext('2d', { willReadFrequently: true });
    
    if (!this.trackingCtx) {
      throw new Error('无法获取Canvas上下文');
    }
    
    console.log('✅ ObjectTrackingService: 初始化完成');
  }

  /**
   * 开始跟踪
   */
  startTracking() {
    if (this.isTracking) {
      console.warn('⚠️ ObjectTrackingService: 跟踪已在进行中');
      return;
    }

    if (!this.videoElement || !this.trackingCanvas) {
      console.error('❌ ObjectTrackingService: 视频元素或画布未初始化');
      return;
    }

    this.isTracking = true;
    const interval = 1000 / this.TRACKING_FPS;
    
    this.trackingInterval = window.setInterval(() => {
      this.updateTracking();
    }, interval);
    
    console.log('✅ ObjectTrackingService: 开始跟踪');
  }

  /**
   * 停止跟踪
   */
  stopTracking() {
    if (this.trackingInterval !== null) {
      clearInterval(this.trackingInterval);
      this.trackingInterval = null;
    }
    
    this.isTracking = false;
    this.trackedObjects.clear();
    this.templateCache.clear();
    this.frameCount = 0;
    
    console.log('✅ ObjectTrackingService: 停止跟踪');
  }

  /**
   * 添加要跟踪的物体
   */
  addTrackedObject(bbox: BoundingBox, label?: string): string {
    const objectId = `obj_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
    
    // 保存原始宽高比和尺寸
    const aspectRatio = bbox.width / bbox.height;
    this.originalAspectRatios.set(objectId, aspectRatio);
    this.originalBboxSizes.set(objectId, { width: bbox.width, height: bbox.height });
    
    // 初始化平滑边界框和速度
    this.smoothedBboxes.set(objectId, { ...bbox });
    this.velocities.set(objectId, { vx: 0, vy: 0 });
    this.previousPositions.set(objectId, { x: bbox.x, y: bbox.y, timestamp: Date.now() });
    
    const trackedObject: TrackedObject = {
      id: objectId,
      label,
      bbox: { ...bbox },
      confidence: 1.0,
      lastUpdate: Date.now(),
    };
    
    this.trackedObjects.set(objectId, trackedObject);
    
    // 提取模板
    this.extractTemplate(objectId, bbox);
    
    console.log('✅ ObjectTrackingService: 添加跟踪物体', objectId, bbox, '宽高比:', aspectRatio);
    return objectId;
  }

  /**
   * 移除跟踪物体
   */
  removeTrackedObject(objectId: string) {
    this.trackedObjects.delete(objectId);
    this.templateCache.delete(objectId);
    this.originalAspectRatios.delete(objectId);
    this.originalBboxSizes.delete(objectId);
    this.smoothedBboxes.delete(objectId);
    this.velocities.delete(objectId);
    this.previousPositions.delete(objectId);
    console.log('✅ ObjectTrackingService: 移除跟踪物体', objectId);
  }

  /**
   * 获取所有跟踪物体
   */
  getTrackedObjects(): TrackedObject[] {
    return Array.from(this.trackedObjects.values());
  }

  /**
   * 获取特定物体
   */
  getTrackedObject(objectId: string): TrackedObject | undefined {
    return this.trackedObjects.get(objectId);
  }

  /**
   * 设置物体更新回调
   */
  onObjectUpdate(callback: (objects: TrackedObject[]) => void) {
    this.onObjectUpdateCallback = callback;
  }

  /**
   * 更新跟踪
   */
  private updateTracking() {
    if (!this.videoElement || !this.trackingCanvas || !this.trackingCtx) {
      return;
    }

    if (this.trackedObjects.size === 0) {
      return;
    }

    const video = this.videoElement;
    const canvas = this.trackingCanvas;
    
    // 确保视频尺寸有效
    if (video.videoWidth === 0 || video.videoHeight === 0) {
      return;
    }

    // 将视频帧绘制到画布
    canvas.width = video.videoWidth;
    canvas.height = video.videoHeight;
    this.trackingCtx.drawImage(video, 0, 0, canvas.width, canvas.height);

    // 更新每个跟踪物体
    const updatedObjects: TrackedObject[] = [];
    
    // 每N帧更新一次，减少计算量（但保持位置更新流畅）
    const shouldUpdate = this.frameCount % this.TRACKING_UPDATE_INTERVAL === 0;
    
    for (const [objectId, trackedObject] of this.trackedObjects.entries()) {
      if (shouldUpdate) {
        // 执行跟踪计算
        const updated = this.trackObject(objectId, trackedObject, canvas);
        if (updated) {
          updatedObjects.push(updated);
          this.trackedObjects.set(objectId, updated);
        } else {
          // 跟踪失败，降低置信度
          trackedObject.confidence *= 0.9;
          if (trackedObject.confidence < 0.3) {
            // 置信度过低，移除跟踪
            this.removeTrackedObject(objectId);
            continue;
          }
          updatedObjects.push(trackedObject);
        }
      } else {
        // 不执行跟踪计算，但使用速度预测更新位置（保持流畅）
        const velocity = this.velocities.get(objectId);
        if (velocity && (Math.abs(velocity.vx) > 0.0001 || Math.abs(velocity.vy) > 0.0001)) {
          const dt = (1 / this.TRACKING_FPS) * this.TRACKING_UPDATE_INTERVAL;
          const predictedBbox: BoundingBox = {
            x: trackedObject.bbox.x + velocity.vx * dt,
            y: trackedObject.bbox.y + velocity.vy * dt,
            width: trackedObject.bbox.width,
            height: trackedObject.bbox.height,
          };
          
          // 确保预测位置在有效范围内
          predictedBbox.x = Math.max(0, Math.min(predictedBbox.x, 1 - predictedBbox.width));
          predictedBbox.y = Math.max(0, Math.min(predictedBbox.y, 1 - predictedBbox.height));
          
          // 应用平滑
          const smoothedBbox = this.smoothedBboxes.get(objectId);
          if (smoothedBbox) {
            predictedBbox.x = smoothedBbox.x + (predictedBbox.x - smoothedBbox.x) * this.SMOOTHING_FACTOR;
            predictedBbox.y = smoothedBbox.y + (predictedBbox.y - smoothedBbox.y) * this.SMOOTHING_FACTOR;
            smoothedBbox.x = predictedBbox.x;
            smoothedBbox.y = predictedBbox.y;
          }
          
          const updated: TrackedObject = {
            ...trackedObject,
            bbox: predictedBbox,
          };
          updatedObjects.push(updated);
          this.trackedObjects.set(objectId, updated);
        } else {
          // 没有速度，保持原位置
          updatedObjects.push(trackedObject);
        }
      }
    }

    // 多目标去重：重叠度>0.5时保留置信度高的
    this.deduplicateTrackedObjects();

    // 触发回调（每帧都触发，保持位置更新流畅）
    if (this.onObjectUpdateCallback && updatedObjects.length > 0) {
      this.onObjectUpdateCallback(updatedObjects);
    }

    this.frameCount++;
  }

  /**
   * IoU计算（BoundingBox版本）
   */
  private computeIoU(a: BoundingBox, b: BoundingBox): number {
    const ax1 = a.x, ay1 = a.y, ax2 = a.x + a.width, ay2 = a.y + a.height;
    const bx1 = b.x, by1 = b.y, bx2 = b.x + b.width, by2 = b.y + b.height;
    const ix = Math.max(ax1, bx1);
    const iy = Math.max(ay1, by1);
    const iw = Math.min(ax2, bx2) - ix;
    const ih = Math.min(ay2, by2) - iy;
    if (iw <= 0 || ih <= 0) return 0;
    const inter = iw * ih;
    const union = a.width * a.height + b.width * b.height - inter;
    return inter / union;
  }

  /**
   * 多目标IoU去重：合并高度重叠的追踪目标
   */
  private deduplicateTrackedObjects() {
    const entries = Array.from(this.trackedObjects.entries());
    const toRemove: string[] = [];

    for (let i = 0; i < entries.length; i++) {
      for (let j = i + 1; j < entries.length; j++) {
        const [idA, objA] = entries[i];
        const [idB, objB] = entries[j];
        if (toRemove.includes(idA) || toRemove.includes(idB)) continue;

        const iou = this.computeIoU(objA.bbox, objB.bbox);
        if (iou > 0.5) {
          if (objA.confidence >= objB.confidence) {
            toRemove.push(idB);
          } else {
            toRemove.push(idA);
          }
        }
      }
    }

    for (const id of toRemove) {
      this.removeTrackedObject(id);
    }
  }

  /**
   * 跟踪单个物体
   */
  private trackObject(
    objectId: string,
    trackedObject: TrackedObject,
    canvas: HTMLCanvasElement
  ): TrackedObject | null {
    if (!this.trackingCtx) return null;

    const template = this.templateCache.get(objectId);
    if (!template) {
      // 重新提取模板
      this.extractTemplate(objectId, trackedObject.bbox);
      return trackedObject;
    }

    // 在当前帧中搜索物体（使用速度预测扩展搜索区域）
    const searchArea = this.getSearchArea(trackedObject.bbox, objectId);
    const match = this.findTemplateMatch(template, searchArea, canvas);

    if (match) {
      // 获取原始宽高比和尺寸
      const originalAspectRatio = this.originalAspectRatios.get(objectId);
      const originalSize = this.originalBboxSizes.get(objectId);
      
      // 更新物体位置，保持原始宽高比和尺寸
      let updatedBbox: BoundingBox = { ...match.bbox };
      
      if (originalAspectRatio && originalSize) {
        // 使用匹配到的中心点，但保持原始尺寸和宽高比
        const centerX = match.bbox.x + match.bbox.width / 2;
        const centerY = match.bbox.y + match.bbox.height / 2;
        
        // 使用原始尺寸，保持宽高比
        updatedBbox.width = originalSize.width;
        updatedBbox.height = originalSize.height;
        
        // 重新计算位置，使中心点保持不变
        updatedBbox.x = centerX - updatedBbox.width / 2;
        updatedBbox.y = centerY - updatedBbox.height / 2;
        
        // 确保边界框在有效范围内
        updatedBbox.x = Math.max(0, Math.min(updatedBbox.x, 1 - updatedBbox.width));
        updatedBbox.y = Math.max(0, Math.min(updatedBbox.y, 1 - updatedBbox.height));
      }
      
      // 高置信度时自适应更新模板
      if (match.confidence > 0.85) {
        this.updateTemplate(objectId, updatedBbox);
      }

      // 计算速度（用于预测下一帧位置）
      const prevPos = this.previousPositions.get(objectId);
      const currentTime = Date.now();
      const currentVelocity = this.velocities.get(objectId) || { vx: 0, vy: 0 };
      
      if (prevPos) {
        const dt = Math.max(1, currentTime - prevPos.timestamp) / 1000; // 转换为秒
        const dx = updatedBbox.x - prevPos.x;
        const dy = updatedBbox.y - prevPos.y;
        
        // 计算移动距离
        const moveDistance = Math.sqrt(dx * dx + dy * dy);
        
        // 如果移动距离很小，视为静止，衰减速度
        if (moveDistance < this.MIN_MOVE_THRESHOLD) {
          // 物体静止，快速衰减速度
          this.velocities.set(objectId, {
            vx: currentVelocity.vx * this.VELOCITY_DECAY,
            vy: currentVelocity.vy * this.VELOCITY_DECAY,
          });
        } else {
          // 物体在移动，更新速度（使用指数平滑）
          const newVx = dx / dt;
          const newVy = dy / dt;
          
          this.velocities.set(objectId, {
            vx: currentVelocity.vx * (1 - this.VELOCITY_SMOOTHING) + newVx * this.VELOCITY_SMOOTHING,
            vy: currentVelocity.vy * (1 - this.VELOCITY_SMOOTHING) + newVy * this.VELOCITY_SMOOTHING,
          });
        }
      }
      
      // 更新上一帧位置
      this.previousPositions.set(objectId, {
        x: updatedBbox.x,
        y: updatedBbox.y,
        timestamp: currentTime,
      });
      
      // 应用位置平滑（指数平滑，减少抖动）
      const smoothedBbox = this.smoothedBboxes.get(objectId);
      if (smoothedBbox) {
        // 计算平滑后的位置
        const smoothedX = smoothedBbox.x + (updatedBbox.x - smoothedBbox.x) * this.SMOOTHING_FACTOR;
        const smoothedY = smoothedBbox.y + (updatedBbox.y - smoothedBbox.y) * this.SMOOTHING_FACTOR;
        
        // 检查平滑后的位置变化是否很小（避免静止时的微小移动）
        const smoothDx = smoothedX - smoothedBbox.x;
        const smoothDy = smoothedY - smoothedBbox.y;
        const smoothDistance = Math.sqrt(smoothDx * smoothDx + smoothDy * smoothDy);
        
        // 如果平滑后的移动距离很小，且原始位置也接近，则保持原位置
        if (smoothDistance < this.MIN_MOVE_THRESHOLD) {
          const originalDx = updatedBbox.x - smoothedBbox.x;
          const originalDy = updatedBbox.y - smoothedBbox.y;
          const originalDistance = Math.sqrt(originalDx * originalDx + originalDy * originalDy);
          
          if (originalDistance < this.MIN_MOVE_THRESHOLD * 2) {
            // 物体基本静止，保持原位置，不更新
            updatedBbox.x = smoothedBbox.x;
            updatedBbox.y = smoothedBbox.y;
          } else {
            // 有实际移动，应用平滑
            updatedBbox.x = smoothedX;
            updatedBbox.y = smoothedY;
            smoothedBbox.x = smoothedX;
            smoothedBbox.y = smoothedY;
          }
        } else {
          // 有明显移动，应用平滑
          updatedBbox.x = smoothedX;
          updatedBbox.y = smoothedY;
          smoothedBbox.x = smoothedX;
          smoothedBbox.y = smoothedY;
        }
        
        // 更新宽度和高度（不需要平滑）
        smoothedBbox.width = updatedBbox.width;
        smoothedBbox.height = updatedBbox.height;
      } else {
        // 初始化平滑边界框
        this.smoothedBboxes.set(objectId, { ...updatedBbox });
      }
      
      // 更新物体位置
      const updated: TrackedObject = {
        ...trackedObject,
        bbox: updatedBbox,
        confidence: match.confidence,
        lastUpdate: Date.now(),
      };
      return updated;
    } else {
      // 匹配失败时，检查速度是否足够大才使用预测
      const velocity = this.velocities.get(objectId);
      const velocityMagnitude = velocity ? Math.sqrt(velocity.vx * velocity.vx + velocity.vy * velocity.vy) : 0;
      
      // 只有当速度足够大时才使用预测（避免静止时的误移动）
      if (velocity && velocityMagnitude > this.MIN_MOVE_THRESHOLD * 10) {
        const dt = 1 / this.TRACKING_FPS; // 帧间隔
        const predictedBbox: BoundingBox = {
          x: trackedObject.bbox.x + velocity.vx * dt,
          y: trackedObject.bbox.y + velocity.vy * dt,
          width: trackedObject.bbox.width,
          height: trackedObject.bbox.height,
        };
        
        // 确保预测位置在有效范围内
        predictedBbox.x = Math.max(0, Math.min(predictedBbox.x, 1 - predictedBbox.width));
        predictedBbox.y = Math.max(0, Math.min(predictedBbox.y, 1 - predictedBbox.height));
        
        // 衰减速度（匹配失败时）
        this.velocities.set(objectId, {
          vx: velocity.vx * this.VELOCITY_DECAY,
          vy: velocity.vy * this.VELOCITY_DECAY,
        });
        
        // 降低置信度
        return {
          ...trackedObject,
          bbox: predictedBbox,
          confidence: trackedObject.confidence * 0.9,
          lastUpdate: Date.now(),
        };
      } else {
        // 速度太小或没有速度，保持原位置，不进行预测
        // 衰减速度
        if (velocity) {
          this.velocities.set(objectId, {
            vx: velocity.vx * this.VELOCITY_DECAY,
            vy: velocity.vy * this.VELOCITY_DECAY,
          });
        }
        
        // 保持原位置，但降低置信度
        return {
          ...trackedObject,
          confidence: trackedObject.confidence * 0.95,
          lastUpdate: Date.now(),
        };
      }
    }

    return null;
  }

  /**
   * 更新模板（高置信度匹配时加权融合新旧模板）
   */
  private updateTemplate(objectId: string, bbox: BoundingBox) {
    if (!this.trackingCanvas || !this.trackingCtx) return;

    const oldTemplate = this.templateCache.get(objectId);
    if (!oldTemplate) return;

    const canvas = this.trackingCanvas;
    const x = Math.floor(bbox.x * canvas.width);
    const y = Math.floor(bbox.y * canvas.height);
    const w = Math.floor(bbox.width * canvas.width);
    const h = Math.floor(bbox.height * canvas.height);

    if (x < 0 || y < 0 || x + w > canvas.width || y + h > canvas.height) return;

    try {
      // 提取当前帧模板
      const tempCanvas = document.createElement('canvas');
      tempCanvas.width = this.TEMPLATE_SIZE;
      tempCanvas.height = this.TEMPLATE_SIZE;
      const tempCtx = tempCanvas.getContext('2d');
      if (!tempCtx) return;

      tempCtx.drawImage(canvas, x, y, w, h, 0, 0, this.TEMPLATE_SIZE, this.TEMPLATE_SIZE);
      const newTemplate = tempCtx.getImageData(0, 0, this.TEMPLATE_SIZE, this.TEMPLATE_SIZE);

      // 加权融合：旧模板 0.7 + 新模板 0.3
      const BLEND_WEIGHT = 0.3;
      for (let i = 0; i < oldTemplate.data.length; i++) {
        oldTemplate.data[i] = oldTemplate.data[i] * (1 - BLEND_WEIGHT) + newTemplate.data[i] * BLEND_WEIGHT;
      }
      this.templateCache.set(objectId, oldTemplate);
    } catch (error) {
      // 融合失败保持原模板，不影响跟踪
    }
  }

  /**
   * 提取模板
   */
  private extractTemplate(objectId: string, bbox: BoundingBox) {
    if (!this.trackingCanvas || !this.trackingCtx) return;

    const canvas = this.trackingCanvas;
    const x = Math.floor(bbox.x * canvas.width);
    const y = Math.floor(bbox.y * canvas.height);
    const w = Math.floor(bbox.width * canvas.width);
    const h = Math.floor(bbox.height * canvas.height);

    // 确保坐标在有效范围内
    if (x < 0 || y < 0 || x + w > canvas.width || y + h > canvas.height) {
      console.warn('⚠️ ObjectTrackingService: 边界框超出范围', bbox);
      return;
    }

    try {
      const imageData = this.trackingCtx.getImageData(x, y, w, h);
      
      // 缩放模板到固定大小
      const templateCanvas = document.createElement('canvas');
      templateCanvas.width = this.TEMPLATE_SIZE;
      templateCanvas.height = this.TEMPLATE_SIZE;
      const templateCtx = templateCanvas.getContext('2d');
      
      if (templateCtx) {
        templateCtx.drawImage(
          this.trackingCanvas,
          x, y, w, h,
          0, 0, this.TEMPLATE_SIZE, this.TEMPLATE_SIZE
        );
        const scaledImageData = templateCtx.getImageData(0, 0, this.TEMPLATE_SIZE, this.TEMPLATE_SIZE);
        this.templateCache.set(objectId, scaledImageData);
      }
    } catch (error) {
      console.error('❌ ObjectTrackingService: 提取模板失败', error);
    }
  }

  /**
   * 获取搜索区域（扩大搜索范围，考虑速度预测）
   */
  private getSearchArea(bbox: BoundingBox, objectId: string): BoundingBox {
    // 根据速度动态调整扩展因子：速度越快搜索范围越大
    const velocity = this.velocities.get(objectId) || { vx: 0, vy: 0 };
    const speed = Math.sqrt(velocity.vx * velocity.vx + velocity.vy * velocity.vy);
    const expandFactor = 0.4 + speed * 2.0; // 静止时0.4，高速时可达2.0+

    return {
      x: Math.max(0, bbox.x - bbox.width * expandFactor),
      y: Math.max(0, bbox.y - bbox.height * expandFactor),
      width: Math.min(1, bbox.width * (1 + expandFactor * 2)),
      height: Math.min(1, bbox.height * (1 + expandFactor * 2)),
    };
  }

  /**
   * 在搜索区域中查找模板匹配
   */
  private findTemplateMatch(
    template: ImageData,
    searchArea: BoundingBox,
    canvas: HTMLCanvasElement
  ): { bbox: BoundingBox; confidence: number } | null {
    if (!this.trackingCtx) return null;

    const canvasWidth = canvas.width;
    const canvasHeight = canvas.height;

    const searchX = Math.floor(searchArea.x * canvasWidth);
    const searchY = Math.floor(searchArea.y * canvasHeight);
    const searchW = Math.floor(searchArea.width * canvasWidth);
    const searchH = Math.floor(searchArea.height * canvasHeight);

    // 限制搜索范围
    const startX = Math.max(0, searchX);
    const startY = Math.max(0, searchY);
    const endX = Math.min(canvasWidth - this.TEMPLATE_SIZE, searchX + searchW);
    const endY = Math.min(canvasHeight - this.TEMPLATE_SIZE, searchY + searchH);

    // 多尺度搜索：原尺寸优先，得分不够再尝试缩放
    const scales = [1.0, 0.9, 1.1];
    let bestOverall: { x: number; y: number; score: number; scale: number } | null = null;

    for (const scale of scales) {
      const scaledW = Math.floor(this.TEMPLATE_SIZE * scale);
      const scaledH = Math.floor(this.TEMPLATE_SIZE * scale);
      const scaledEndX = Math.min(canvasWidth - scaledW, endX);
      const scaledEndY = Math.min(canvasHeight - scaledH, endY);
      if (scaledEndX <= startX || scaledEndY <= startY) continue;

      const scaledTemplate = scale === 1.0 ? template : this.resizeTemplateData(template, scale);

      // 第一步：粗搜（步长5，快速定位大致区域）
      let bestMatch: { x: number; y: number; score: number } | null = null;
      const coarseStep = 5;
      for (let y = startY; y < scaledEndY; y += coarseStep) {
        for (let x = startX; x < scaledEndX; x += coarseStep) {
          const score = this.compareTemplate(scaledTemplate, x, y, canvas, scaledW, scaledH);
          if (score > this.MATCH_THRESHOLD) {
            if (!bestMatch || score > bestMatch.score) {
              bestMatch = { x, y, score };
            }
          }
        }
      }

      // 第二步：精搜（在粗搜最佳位置±6像素内，步长1）
      if (bestMatch) {
        const fineStartX = Math.max(startX, bestMatch.x - 6);
        const fineStartY = Math.max(startY, bestMatch.y - 6);
        const fineEndX = Math.min(scaledEndX, bestMatch.x + 6);
        const fineEndY = Math.min(scaledEndY, bestMatch.y + 6);

        for (let y = fineStartY; y < fineEndY; y++) {
          for (let x = fineStartX; x < fineEndX; x++) {
            const score = this.compareTemplate(scaledTemplate, x, y, canvas, scaledW, scaledH);
            if (score > bestMatch.score) {
              bestMatch = { x, y, score };
            }
          }
        }
      }

      if (bestMatch && (!bestOverall || bestMatch.score > bestOverall.score)) {
        bestOverall = { ...bestMatch, scale };
      }

      // 原尺寸匹配分 > 0.8 时跳过其他尺度，节省计算
      if (scale === 1.0 && bestMatch && bestMatch.score > 0.8) break;
    }

    if (bestOverall) {
      const bbox: BoundingBox = {
        x: bestOverall.x / canvasWidth,
        y: bestOverall.y / canvasHeight,
        width: (this.TEMPLATE_SIZE * bestOverall.scale) / canvasWidth,
        height: (this.TEMPLATE_SIZE * bestOverall.scale) / canvasHeight,
      };

      return {
        bbox,
        confidence: bestOverall.score,
      };
    }

    return null;
  }

  /**
   * 缩放模板到指定比例
   */
  private resizeTemplateData(template: ImageData, scale: number): ImageData {
    const newSize = Math.floor(this.TEMPLATE_SIZE * scale);
    const tempCanvas = document.createElement('canvas');
    tempCanvas.width = this.TEMPLATE_SIZE;
    tempCanvas.height = this.TEMPLATE_SIZE;
    const ctx = tempCanvas.getContext('2d');
    if (!ctx) return template;

    // 将原模板绘制到临时canvas，再缩放到目标尺寸
    const srcCanvas = document.createElement('canvas');
    srcCanvas.width = this.TEMPLATE_SIZE;
    srcCanvas.height = this.TEMPLATE_SIZE;
    const srcCtx = srcCanvas.getContext('2d');
    if (!srcCtx) return template;
    srcCtx.putImageData(template, 0, 0);

    const offset = Math.floor((this.TEMPLATE_SIZE - newSize) / 2);
    ctx.drawImage(srcCanvas, offset, offset, newSize, newSize);
    return ctx.getImageData(0, 0, this.TEMPLATE_SIZE, this.TEMPLATE_SIZE);
  }

  /**
   * 比较模板与图像区域（支持可变尺寸）
   */
  private compareTemplate(
    template: ImageData,
    x: number,
    y: number,
    canvas: HTMLCanvasElement,
    w?: number,
    h?: number
  ): number {
    if (!this.trackingCtx) return 0;
    const rw = w ?? this.TEMPLATE_SIZE;
    const rh = h ?? this.TEMPLATE_SIZE;

    try {
      const region = this.trackingCtx.getImageData(x, y, rw, rh);
      return this.normalizedCrossCorrelation(template, region);
    } catch (error) {
      return 0;
    }
  }

  /**
   * 归一化互相关（简化版）
   */
  private normalizedCrossCorrelation(template: ImageData, region: ImageData): number {
    if (template.data.length !== region.data.length) {
      return 0;
    }

    // 三通道分别计算NCC，加权融合
    const weights = [0.5, 0.3, 0.2]; // R G B 权重
    let totalScore = 0;
    let validChannels = 0;

    for (let channel = 0; channel < 3; channel++) {
      let sum = 0, tSum = 0, rSum = 0, tSumSq = 0, rSumSq = 0;
      const length = template.data.length;

      for (let i = channel; i < length; i += 4) {
        const t = template.data[i] ?? 0;
        const r = region.data[i] ?? 0;
        tSum += t;
        rSum += r;
        tSumSq += t * t;
        rSumSq += r * r;
        sum += t * r;
      }

      const pixelCount = length / 4;
      const tMean = tSum / pixelCount;
      const rMean = rSum / pixelCount;
      const tStd = Math.sqrt((tSumSq / pixelCount) - (tMean * tMean));
      const rStd = Math.sqrt((rSumSq / pixelCount) - (rMean * rMean));

      if (tStd > 0 && rStd > 0) {
        const corr = (sum / pixelCount - tMean * rMean) / (tStd * rStd);
        totalScore += Math.max(0, (corr + 1) / 2) * weights[channel];
        validChannels++;
      }
    }

    return validChannels > 0 ? totalScore : 0;
  }

  /**
   * 清理资源
   */
  dispose() {
    this.stopTracking();
    this.videoElement = null;
    this.trackingCanvas = null;
    this.trackingCtx = null;
    this.onObjectUpdateCallback = null;
    this.originalAspectRatios.clear();
    this.originalBboxSizes.clear();
    this.smoothedBboxes.clear();
    this.velocities.clear();
    this.previousPositions.clear();
    console.log('✅ ObjectTrackingService: 已清理资源');
  }
}

