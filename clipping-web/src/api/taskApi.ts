import client from './client';
import type { TaskDTO } from '../types/task';

export const taskApi = {
  list: (projectId?: number) =>
    client
      .get<TaskDTO[]>('/tasks', {
        params: projectId ? { projectId } : undefined,
      })
      .then((r) => r.data),

  get: (id: number) => client.get<TaskDTO>(`/tasks/${id}`).then((r) => r.data),

  retry: (id: number) => client.post<TaskDTO>(`/tasks/${id}/retry`).then((r) => r.data),

  cancel: (id: number) => client.post(`/tasks/${id}/cancel`),
};
