import client from './client';
import type { SegmentDTO } from '../types/video';
import type { BgmTrack } from '../types/bgm';

export const aiApi = {
  transcribe: (videoId: number) =>
    client.post<Record<string, string>>(`/ai/transcribe/${videoId}`).then((r) => r.data),

  detectHighlights: (projectId: number) =>
    client.post<SegmentDTO[]>(`/ai/detect-highlights/${projectId}`).then((r) => r.data),

  generateMetadata: (projectId: number) =>
    client
      .post<Record<string, unknown>>(`/ai/generate-metadata/${projectId}`)
      .then((r) => r.data),

  suggestBgm: (projectId: number) =>
    client.post<BgmTrack[]>(`/ai/suggest-bgm/${projectId}`).then((r) => r.data),

  selectCover: (projectId: number) =>
    client.post<Record<string, string>>(`/ai/select-cover/${projectId}`).then((r) => r.data),

  detectScenes: (videoId: number) =>
    client.post(`/ai/detect-scenes/${videoId}`),
};
