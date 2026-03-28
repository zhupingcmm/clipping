import { create } from 'zustand';
import type { ProjectDTO } from '../types/project';

interface ProjectState {
  projects: ProjectDTO[];
  currentProject: ProjectDTO | null;
  loading: boolean;
  setProjects: (projects: ProjectDTO[]) => void;
  setCurrentProject: (project: ProjectDTO | null) => void;
  setLoading: (loading: boolean) => void;
  updateProject: (project: ProjectDTO) => void;
  removeProject: (id: number) => void;
}

export const useProjectStore = create<ProjectState>((set) => ({
  projects: [],
  currentProject: null,
  loading: false,
  setProjects: (projects) => set({ projects }),
  setCurrentProject: (currentProject) => set({ currentProject }),
  setLoading: (loading) => set({ loading }),
  updateProject: (project) =>
    set((state) => ({
      projects: state.projects.map((p) => (p.id === project.id ? project : p)),
      currentProject: state.currentProject?.id === project.id ? project : state.currentProject,
    })),
  removeProject: (id) =>
    set((state) => ({
      projects: state.projects.filter((p) => p.id !== id),
      currentProject: state.currentProject?.id === id ? null : state.currentProject,
    })),
}));
