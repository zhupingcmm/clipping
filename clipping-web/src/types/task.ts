export enum TaskType {
  ANALYZE = 'ANALYZE',
  DETECT_SCENES = 'DETECT_SCENES',
  TRANSCRIBE = 'TRANSCRIBE',
  AI_PLAN = 'AI_PLAN',
  CLIP = 'CLIP',
  ADD_SUBTITLES = 'ADD_SUBTITLES',
  ADD_TRANSITIONS = 'ADD_TRANSITIONS',
  ADD_BGM = 'ADD_BGM',
  RENDER = 'RENDER',
  ADAPT_PLATFORM = 'ADAPT_PLATFORM',
  UPLOAD = 'UPLOAD',
}

export enum TaskStatus {
  PENDING = 'PENDING',
  QUEUED = 'QUEUED',
  RUNNING = 'RUNNING',
  COMPLETED = 'COMPLETED',
  FAILED = 'FAILED',
  CANCELLED = 'CANCELLED',
}

export interface TaskDTO {
  id: number;
  projectId: number;
  taskType: TaskType;
  status: TaskStatus;
  progress: number;
  errorMessage: string | null;
  startedAt: string | null;
  completedAt: string | null;
  createdAt: string;
}
