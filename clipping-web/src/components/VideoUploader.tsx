import React, { useState } from 'react';
import { Upload, message, Progress } from 'antd';
import { InboxOutlined } from '@ant-design/icons';
import { videoApi } from '../api/videoApi';
import type { VideoUploadResponse } from '../types/video';

const { Dragger } = Upload;

interface VideoUploaderProps {
  projectId: number;
  onUploaded?: (video: VideoUploadResponse) => void;
  /** Legacy alias kept for backward compatibility */
  onSuccess?: () => void;
}

const ACCEPTED_TYPES = '.mp4,.mov,.avi,.mkv,.webm';

const VideoUploader: React.FC<VideoUploaderProps> = ({ projectId, onUploaded, onSuccess }) => {
  const [uploadPercent, setUploadPercent] = useState<number | null>(null);

  return (
    <div>
      <Dragger
        accept={ACCEPTED_TYPES}
        multiple={false}
        showUploadList={false}
        customRequest={async ({ file, onSuccess: onReqSuccess, onError }) => {
          setUploadPercent(0);
          try {
            const video = await videoApi.upload(projectId, file as File, (pct) => {
              setUploadPercent(pct);
            });
            onReqSuccess?.(null);
            message.success('视频上传成功');
            onUploaded?.(video);
            onSuccess?.();
          } catch (err) {
            onError?.(err as Error);
            message.error('视频上传失败');
          } finally {
            setUploadPercent(null);
          }
        }}
      >
        <p className="ant-upload-drag-icon">
          <InboxOutlined />
        </p>
        <p className="ant-upload-text">点击或拖拽视频文件到此区域上传</p>
        <p className="ant-upload-hint">支持 MP4、MOV、AVI、MKV、WebM 格式</p>
      </Dragger>

      {uploadPercent !== null && (
        <Progress
          percent={uploadPercent}
          status={uploadPercent < 100 ? 'active' : 'success'}
          size="small"
          style={{ marginTop: 8 }}
        />
      )}
    </div>
  );
};

export default VideoUploader;
