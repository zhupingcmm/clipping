import client from './client';
import type { PlatformAccountDTO } from '../types/platform';

export const platformApi = {
  list: () => client.get<PlatformAccountDTO[]>('/platform-accounts').then((r) => r.data),

  create: (data: Partial<PlatformAccountDTO>) =>
    client.post<PlatformAccountDTO>('/platform-accounts', data).then((r) => r.data),

  delete: (id: number) => client.delete(`/platform-accounts/${id}`),

  verify: (id: number) =>
    client
      .post<Record<string, boolean>>(`/platform-accounts/${id}/verify`)
      .then((r) => r.data),
};
