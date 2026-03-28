import client from './client';
import type { SegmentDTO } from '../types/video';

export const segmentApi = {
  list: (projectId: number, videoId?: number) =>
    client
      .get<SegmentDTO[]>(`/projects/${projectId}/segments`, {
        params: videoId ? { videoId } : undefined,
      })
      .then((r) => r.data),

  updateSelection: (projectId: number, segmentId: number, selected: boolean) =>
    client.put(`/projects/${projectId}/segments/${segmentId}`, { selected }),

  batchUpdate: (projectId: number, segments: SegmentDTO[]) =>
    client.put(`/projects/${projectId}/segments/batch`, segments),

  autoSelect: (projectId: number) =>
    client
      .post<Record<string, string>>(`/projects/${projectId}/segments/auto-select`)
      .then((r) => r.data),
};
