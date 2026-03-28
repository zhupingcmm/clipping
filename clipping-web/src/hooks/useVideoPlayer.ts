import { useRef, useCallback } from 'react';

interface VideoPlayerControls {
  videoRef: React.RefObject<HTMLVideoElement>;
  play: () => void;
  pause: () => void;
  seek: (timeSeconds: number) => void;
  currentTime: () => number;
}

// 原生 HTML5 video 控制 hook
export function useVideoPlayer(): VideoPlayerControls {
  const videoRef = useRef<HTMLVideoElement>(null);

  const play = useCallback(() => { videoRef.current?.play(); }, []);
  const pause = useCallback(() => { videoRef.current?.pause(); }, []);
  const seek = useCallback((timeSeconds: number) => {
    if (videoRef.current) videoRef.current.currentTime = timeSeconds;
  }, []);
  const currentTime = useCallback((): number => {
    return videoRef.current?.currentTime ?? 0;
  }, []);

  return { videoRef, play, pause, seek, currentTime };
}
