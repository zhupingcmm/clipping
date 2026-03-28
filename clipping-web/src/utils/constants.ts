import { Platform } from '../types/platform';
import { ProjectStatus } from '../types/project';
import { TaskStatus, TaskType } from '../types/task';
import { UploadStatus, AccountStatus } from '../types/platform';

export const PLATFORM_LABELS: Record<Platform, string> = {
  [Platform.DOUYIN]: '抖音',
  [Platform.BILIBILI]: 'B站',
  [Platform.KUAISHOU]: '快手',
  [Platform.XIAOHONGSHU]: '小红书',
  [Platform.WECHAT_CHANNELS]: '微信视频号',
};

export const PLATFORM_COLORS: Record<Platform, string> = {
  [Platform.DOUYIN]: '#000000',
  [Platform.BILIBILI]: '#00A1D6',
  [Platform.KUAISHOU]: '#FF4906',
  [Platform.XIAOHONGSHU]: '#FF2442',
  [Platform.WECHAT_CHANNELS]: '#07C160',
};

export const PROJECT_STATUS_LABELS: Record<ProjectStatus, string> = {
  [ProjectStatus.DRAFT]: '草稿',
  [ProjectStatus.PROCESSING]: '处理中',
  [ProjectStatus.READY]: '就绪',
  [ProjectStatus.PUBLISHED]: '已发布',
  [ProjectStatus.ARCHIVED]: '已归档',
};

export const PROJECT_STATUS_COLORS: Record<ProjectStatus, string> = {
  [ProjectStatus.DRAFT]: 'default',
  [ProjectStatus.PROCESSING]: 'processing',
  [ProjectStatus.READY]: 'success',
  [ProjectStatus.PUBLISHED]: 'blue',
  [ProjectStatus.ARCHIVED]: 'warning',
};

export const TASK_STATUS_LABELS: Record<TaskStatus, string> = {
  [TaskStatus.PENDING]: '等待中',
  [TaskStatus.QUEUED]: '排队中',
  [TaskStatus.RUNNING]: '运行中',
  [TaskStatus.COMPLETED]: '已完成',
  [TaskStatus.FAILED]: '失败',
  [TaskStatus.CANCELLED]: '已取消',
};

export const TASK_STATUS_COLORS: Record<TaskStatus, string> = {
  [TaskStatus.PENDING]: 'default',
  [TaskStatus.QUEUED]: 'processing',
  [TaskStatus.RUNNING]: 'processing',
  [TaskStatus.COMPLETED]: 'success',
  [TaskStatus.FAILED]: 'error',
  [TaskStatus.CANCELLED]: 'warning',
};

export const TASK_TYPE_LABELS: Record<TaskType, string> = {
  [TaskType.ANALYZE]: '视频分析',
  [TaskType.DETECT_SCENES]: '场景检测',
  [TaskType.TRANSCRIBE]: '语音转录',
  [TaskType.AI_PLAN]: 'AI 规划',
  [TaskType.CLIP]: '视频剪辑',
  [TaskType.ADD_SUBTITLES]: '添加字幕',
  [TaskType.ADD_TRANSITIONS]: '添加转场',
  [TaskType.ADD_BGM]: '添加BGM',
  [TaskType.RENDER]: '视频渲染',
  [TaskType.ADAPT_PLATFORM]: '平台适配',
  [TaskType.UPLOAD]: '上传',
};

export const UPLOAD_STATUS_LABELS: Record<UploadStatus, string> = {
  [UploadStatus.PENDING]: '等待上传',
  [UploadStatus.UPLOADING]: '上传中',
  [UploadStatus.UPLOADED]: '已上传',
  [UploadStatus.PUBLISHED]: '已发布',
  [UploadStatus.UNDER_REVIEW]: '审核中',
  [UploadStatus.REJECTED]: '已拒绝',
  [UploadStatus.FAILED]: '上传失败',
};

/**
 * Flat STATUS_COLORS map — maps status string values to Ant Design color token names.
 * Covers ProjectStatus, TaskStatus, UploadStatus, and AccountStatus.
 * Uses string literal keys to avoid duplicate-key errors from identically-valued enums.
 */
export const STATUS_COLORS: Record<string, string> = {
  // ProjectStatus
  DRAFT: 'default',
  PROCESSING: 'processing',
  READY: 'success',
  PUBLISHED: 'blue',
  ARCHIVED: 'warning',

  // TaskStatus (PENDING/FAILED/PUBLISHED overlap with other enums — value already set above)
  QUEUED: 'processing',
  RUNNING: 'processing',
  COMPLETED: 'success',
  FAILED: 'error',
  CANCELLED: 'warning',
  PENDING: 'default',

  // UploadStatus
  UPLOADING: 'processing',
  UPLOADED: 'success',
  UNDER_REVIEW: 'warning',
  REJECTED: 'error',

  // AccountStatus
  ACTIVE: 'success',
  EXPIRED: 'warning',
  NEEDS_REAUTH: 'error',
  BANNED: 'error',
};
