import client from './client';
import type { ProjectDTO, CreateProjectRequest } from '../types/project';

export const projectApi = {
  list: () => client.get<ProjectDTO[]>('/projects').then((r) => r.data),

  get: (id: number) => client.get<ProjectDTO>(`/projects/${id}`).then((r) => r.data),

  create: (data: CreateProjectRequest) =>
    client.post<ProjectDTO>('/projects', data).then((r) => r.data),

  update: (id: number, data: CreateProjectRequest) =>
    client.put<ProjectDTO>(`/projects/${id}`, data).then((r) => r.data),

  delete: (id: number) => client.delete(`/projects/${id}`),

  startProcessing: (id: number) =>
    client.post<Record<string, string>>(`/projects/${id}/process`).then((r) => r.data),

  getStatus: (id: number) =>
    client.get<Record<string, string>>(`/projects/${id}/status`).then((r) => r.data),
};
