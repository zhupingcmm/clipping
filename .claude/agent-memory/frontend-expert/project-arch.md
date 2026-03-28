---
name: clipping-web project architecture
description: Tech stack, file layout, API patterns, and conventions for the clipping-web frontend
type: project
---

## Stack
- React 18 + TypeScript (Vite build, ESM)
- Ant Design 5.x (Chinese locale via `zhCN`)
- Zustand 5 for state (`useProjectStore`, `useTaskStore`, `useUiStore`)
- Axios instance at `src/api/client.ts` — base URL `/api`, proxy to `http://localhost:8080`
- React Router v6 with layout route wrapping all pages in `AppLayout`
- @stomp/stompjs + sockjs-client WebSocket at `/ws`
- video.js 8 for video playback

## Key file paths
- `src/api/` — all API modules, each call `.then(r => r.data)` and returns unwrapped type
- `src/types/` — pure TypeScript types/enums (bgm, output, platform, project, task, template, video)
- `src/stores/` — Zustand stores (projectStore, taskStore, uiStore)
- `src/utils/constants.ts` — PLATFORM_LABELS, TASK_TYPE_LABELS, STATUS_COLORS (flat string-keyed map)
- `src/utils/formatters.ts` — formatDuration(ms), formatFileSize(bytes), formatDateTime(str), formatRelativeTime(str)
- `src/hooks/useWebSocket.ts` — returns `{ subscribe, unsubscribe, connected }`
- `src/hooks/useVideoPlayer.ts` — returns `{ videoRef, playerRef, play, pause, seek, currentTime }`
- `src/components/StatusBadge.tsx` — `status: string`, optional `type` prop
- `src/components/VideoUploader.tsx` — `projectId`, `onUploaded?: (video) => void`, `onSuccess?: () => void`

## Conventions
- All UI text in Chinese
- Page components live under `src/pages/<PageName>/index.tsx`
- Sub-components co-located in page directory (e.g. ProjectEditor/Timeline.tsx)
- Ant Design Table columns typed as `ColumnsType<T>` from `antd/es/table`
- STATUS_COLORS uses plain string keys (not enum computed keys) to avoid duplicate-key TS errors
- `useRef<HTMLVideoElement>(null)` (not `null` union) to satisfy video element `ref` prop type

## API patterns
- All API functions unwrap axios response: `.then(r => r.data)`
- Upload endpoints (video, bgm) use FormData with `Content-Type: multipart/form-data`
- Stream/download URLs are plain strings: `/api/projects/{id}/videos/{videoId}/stream`
- WebSocket topics follow: `/topic/tasks/{taskId}/progress`

**Why:** Video clipping SPA, backend at localhost:8080, Vite dev proxy for `/api` and `/ws`.
**How to apply:** Follow these patterns when adding new features; keep Chinese UI text throughout.
