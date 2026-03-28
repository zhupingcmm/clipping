import { create } from 'zustand';
import type { TaskDTO } from '../types/task';

interface TaskState {
  tasks: TaskDTO[];
  setTasks: (tasks: TaskDTO[]) => void;
  updateTask: (task: TaskDTO) => void;
  updateProgress: (taskId: number, progress: number) => void;
}

export const useTaskStore = create<TaskState>((set) => ({
  tasks: [],
  setTasks: (tasks) => set({ tasks }),
  updateTask: (task) =>
    set((state) => ({
      tasks: state.tasks.map((t) => (t.id === task.id ? task : t)),
    })),
  updateProgress: (taskId, progress) =>
    set((state) => ({
      tasks: state.tasks.map((t) => (t.id === taskId ? { ...t, progress } : t)),
    })),
}));
