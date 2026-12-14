// 标注数据类型定义

export interface Point {
  x: number; // 归一化坐标 0-1
  y: number; // 归一化坐标 0-1
}

export interface BoundingBox {
  x: number; // 归一化坐标 0-1
  y: number; // 归一化坐标 0-1
  width: number; // 归一化宽度 0-1
  height: number; // 归一化高度 0-1
}

export interface TrackedObject {
  id: string; // 物体唯一ID
  label?: string; // 物体标签（如"person", "car"等）
  bbox: BoundingBox; // 边界框
  confidence: number; // 置信度 0-1
  lastUpdate: number; // 最后更新时间戳
}

export type ToolType = 'pen' | 'rectangle' | 'arrow' | 'text' | 'object-track';
export type ActionType = 'draw' | 'clear' | 'undo' | 'bind-object' | 'update-object';

export interface AnnotationData {
  action: ActionType;
  toolType?: ToolType;
  points?: Point[];
  color?: string;
  strokeWidth?: number;
  text?: string;
  fontSize?: number;
  timestamp: number;
  // 空间定位标注相关
  objectId?: string; // 绑定的物体ID
  bbox?: BoundingBox; // 物体边界框
  relativePosition?: Point; // 相对于物体的位置（归一化坐标）
}

export interface Annotation {
  id: string;
  toolType: ToolType;
  points: Point[];
  color: string;
  strokeWidth: number;
  text?: string;
  fontSize?: number;
  // 空间定位标注相关
  objectId?: string; // 绑定的物体ID
  bbox?: BoundingBox; // 物体边界框（用于显示）
  relativePosition?: Point; // 标注相对于物体的位置（起点）
  relativeEnd?: Point; // 箭头终点相对于物体的位置（仅用于箭头）
  isSpatial?: boolean; // 是否为空间定位标注
}

export interface AnnotationMessage {
  type: 'annotation';
  roomId: string;
  senderId: string;
  targetId?: string;
  data: AnnotationData;
}

