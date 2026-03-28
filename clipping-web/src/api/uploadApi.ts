import client from './client';
import type { UploadRequest, UploadRecord } from '../types/platform';

export const uploadApi = {
  upload: (data: UploadRequest) =>
    client.post<UploadRecord[]>('/upload', data).then((r) => r.data),

  listRecords: () => client.get<UploadRecord[]>('/upload/records').then((r) => r.data),

  retry: (id: number) =>
    client.post<Record<string, string>>(`/upload/records/${id}/retry`).then((r) => r.data),
};
