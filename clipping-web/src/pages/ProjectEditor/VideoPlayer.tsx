import React, { useRef, useState } from 'react';
import { Button, Space, Typography } from 'antd';
import { PlayCircleOutlined, PauseCircleOutlined, StepBackwardOutlined } from '@ant-design/icons';
import { videoApi } from '../../api/videoApi';
import { formatDuration } from '../../utils/formatters';

interface VideoPlayerProps {
  projectId: number;
  videoId: number;
  /** Increment this value after transcription completes to reload the subtitle track. */
  subtitleVersion?: number;
}

const VideoPlayer: React.FC<VideoPlayerProps> = ({ projectId, videoId, subtitleVersion = 0 }) => {
  const videoRef = useRef<HTMLVideoElement>(null);
  const [currentTime, setCurrentTime] = useState(0);

  const src = videoApi.getStreamUrl(projectId, videoId);
  const subtitleUrl = videoApi.getSubtitleUrl(projectId, videoId, subtitleVersion);

  const play = () => videoRef.current?.play();
  const pause = () => videoRef.current?.pause();
  const seekToStart = () => {
    if (videoRef.current) videoRef.current.currentTime = 0;
  };

  return (
    <div style={{ background: '#000', borderRadius: 4, overflow: 'hidden' }}>
      <video
        ref={videoRef}
        src={src}
        controls
        style={{ width: '100%', display: 'block', maxHeight: 420 }}
        onTimeUpdate={() => setCurrentTime(videoRef.current?.currentTime ?? 0)}
      >
        {/* Subtitle track — loads WebVTT from server; silently no-ops if transcript not yet ready (404) */}
        <track
          key={subtitleVersion}
          kind="subtitles"
          srcLang="zh"
          label="中文字幕"
          src={subtitleUrl}
          default
        />
      </video>
      <div style={{ padding: '6px 8px', background: '#141414' }}>
        <Space size="small">
          <Button size="small" icon={<PlayCircleOutlined />} onClick={play}>播放</Button>
          <Button size="small" icon={<PauseCircleOutlined />} onClick={pause}>暂停</Button>
          <Button size="small" icon={<StepBackwardOutlined />} onClick={seekToStart}>回到开头</Button>
          <Typography.Text style={{ fontSize: 12, color: '#999' }}>
            当前：{formatDuration(currentTime * 1000)}
          </Typography.Text>
          {subtitleVersion > 0 && (
            <Typography.Text style={{ fontSize: 12, color: '#52c41a' }}>
              字幕已加载
            </Typography.Text>
          )}
        </Space>
      </div>
    </div>
  );
};

export default VideoPlayer;
