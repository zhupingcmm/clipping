import client from './client';
import type { OutputVideo } from '../types/output';

export const outputApi = {
  list: (projectId: number) =>
    client.get<OutputVideo[]>(`/projects/${projectId}/outputs`).then((r) => r.data),

  getStreamUrl: (projectId: number, outputId: number) =>
    `/api/projects/${projectId}/outputs/${outputId}/stream`,

  getDownloadUrl: (projectId: number, outputId: number) =>
    `/api/projects/${projectId}/outputs/${outputId}/download`,

  render: (projectId: number) =>
    client
      .post<Record<string, string>>(`/projects/${projectId}/outputs/render`)
      .then((r) => r.data),

  adapt: (projectId: number) =>
    client
      .post<Record<string, string>>(`/projects/${projectId}/outputs/adapt`)
      .then((r) => r.data),
};
