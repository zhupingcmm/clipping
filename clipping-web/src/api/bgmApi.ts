import client from './client';
import type { BgmTrack } from '../types/bgm';

export const bgmApi = {
  list: (mood?: string) =>
    client
      .get<BgmTrack[]>('/bgm', { params: mood ? { mood } : undefined })
      .then((r) => r.data),

  upload: (file: File, name: string, mood: string, genre: string) => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('name', name);
    formData.append('mood', mood);
    formData.append('genre', genre);
    return client
      .post<BgmTrack>('/bgm', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data);
  },

  delete: (id: number) => client.delete(`/bgm/${id}`),

  getStreamUrl: (id: number) => `/api/bgm/${id}/stream`,
};
