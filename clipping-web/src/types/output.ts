export interface OutputVideo {
  id: number;
  projectId: number;
  platform?: string;
  filePath: string;
  fileSize?: number;
  durationMs?: number;
  width?: number;
  height?: number;
  format?: string;
  title?: string;
  description?: string;
  tags?: string[];
  coverPath?: string;
  subtitlePath?: string;
  bgmId?: number;
  createdAt: string;
}
