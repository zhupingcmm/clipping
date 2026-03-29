import client from './client';
import type { VideoUploadResponse } from '../types/video';

export const videoApi = {
  upload: (projectId: number, file: File, onProgress?: (percent: number) => void) => {
    const formData = new FormData();
    formData.append('file', file);
    return client
      .post<VideoUploadResponse>(`/projects/${projectId}/videos`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 600000,
        onUploadProgress: (e) => {
          if (e.total && onProgress) {
            onProgress(Math.round((e.loaded / e.total) * 100));
          }
        },
      })
      .then((r) => r.data);
  },

  list: (projectId: number) =>
    client.get<VideoUploadResponse[]>(`/projects/${projectId}/videos`).then((r) => r.data),

  delete: (projectId: number, videoId: number) =>
    client.delete(`/projects/${projectId}/videos/${videoId}`),

  getStreamUrl: (projectId: number, videoId: number) =>
    `/api/projects/${projectId}/videos/${videoId}/stream`,

  getSubtitleUrl: (projectId: number, videoId: number, version = 0) =>
    `/api/projects/${projectId}/videos/${videoId}/subtitle?v=${version}`,

  analyze: (projectId: number, videoId: number) =>
    client
      .post<Record<string, string>>(`/projects/${projectId}/videos/${videoId}/analyze`)
      .then((r) => r.data),
};
