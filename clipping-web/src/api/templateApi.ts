import client from './client';
import type { EditingTemplate } from '../types/template';

export const templateApi = {
  list: () => client.get<EditingTemplate[]>('/templates').then((r) => r.data),

  create: (data: Partial<EditingTemplate>) =>
    client.post<EditingTemplate>('/templates', data).then((r) => r.data),

  update: (id: number, data: Partial<EditingTemplate>) =>
    client.put<EditingTemplate>(`/templates/${id}`, data).then((r) => r.data),

  delete: (id: number) => client.delete(`/templates/${id}`),
};
