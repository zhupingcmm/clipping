import { useEffect } from 'react';
import { useWebSocket } from './useWebSocket';
import { useTaskStore } from '../stores/taskStore';

export function useTaskProgress(taskId: number | null) {
  const { subscribe } = useWebSocket();
  const updateProgress = useTaskStore((s) => s.updateProgress);
  const updateTask = useTaskStore((s) => s.updateTask);

  useEffect(() => {
    if (!taskId) return;

    const unsub = subscribe(`/topic/tasks/${taskId}/progress`, (body) => {
      try {
        const data = JSON.parse(body);
        if (typeof data.progress === 'number') {
          updateProgress(taskId, data.progress);
        }
        if (data.status) {
          updateTask({ ...data, id: taskId });
        }
      } catch {
        // ignore parse errors
      }
    });

    return unsub;
  }, [taskId, subscribe, updateProgress, updateTask]);
}
