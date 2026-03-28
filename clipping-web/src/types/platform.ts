export enum Platform {
  DOUYIN = 'DOUYIN',
  BILIBILI = 'BILIBILI',
  KUAISHOU = 'KUAISHOU',
  XIAOHONGSHU = 'XIAOHONGSHU',
  WECHAT_CHANNELS = 'WECHAT_CHANNELS',
}

export enum AuthType {
  OAUTH = 'OAUTH',
  COOKIE = 'COOKIE',
}

export enum AccountStatus {
  ACTIVE = 'ACTIVE',
  EXPIRED = 'EXPIRED',
  NEEDS_REAUTH = 'NEEDS_REAUTH',
  BANNED = 'BANNED',
}

export enum UploadStatus {
  PENDING = 'PENDING',
  UPLOADING = 'UPLOADING',
  UPLOADED = 'UPLOADED',
  PUBLISHED = 'PUBLISHED',
  UNDER_REVIEW = 'UNDER_REVIEW',
  REJECTED = 'REJECTED',
  FAILED = 'FAILED',
}

export interface PlatformAccountDTO {
  id: number;
  platform: Platform;
  accountName: string;
  accountId: string;
  authType: AuthType;
  avatarUrl: string | null;
  status: AccountStatus;
}

export interface UploadRequest {
  projectId: number;
  outputVideoId: number;
  platformAccountIds: number[];
}

export interface UploadRecord {
  id: number;
  projectId: number;
  outputVideoId: number;
  platformAccountId: number;
  platform: Platform;
  status: UploadStatus;
  platformVideoId: string | null;
  platformUrl: string | null;
  scheduledAt: string | null;
  uploadedAt: string | null;
  publishedAt: string | null;
  errorMessage: string | null;
  retryCount: number;
  createdAt: string;
}
