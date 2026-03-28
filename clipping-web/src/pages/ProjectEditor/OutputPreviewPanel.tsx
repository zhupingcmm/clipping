import React, { useEffect, useState } from 'react';
import { Card, List, Button, Empty, Tag, Space, message } from 'antd';
import { DownloadOutlined, PlayCircleOutlined, ScissorOutlined, ApiOutlined } from '@ant-design/icons';
import { outputApi } from '../../api/outputApi';
import type { OutputVideo } from '../../types/output';
import { PLATFORM_LABELS } from '../../utils/constants';
import { Platform } from '../../types/platform';
import { formatDuration, formatFileSize } from '../../utils/formatters';

interface OutputPreviewPanelProps {
  projectId: number;
}

const OutputPreviewPanel: React.FC<OutputPreviewPanelProps> = ({ projectId }) => {
  const [outputs, setOutputs] = useState<OutputVideo[]>([]);
  const [renderLoading, setRenderLoading] = useState(false);
  const [adaptLoading, setAdaptLoading] = useState(false);

  const fetchOutputs = async () => {
    try {
      const data = await outputApi.list(projectId);
      setOutputs(data);
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    fetchOutputs();
  }, [projectId]);

  const handleRender = async () => {
    setRenderLoading(true);
    try {
      await outputApi.render(projectId);
      message.success('渲染任务已提交');
      fetchOutputs();
    } catch {
      message.error('渲染失败');
    } finally {
      setRenderLoading(false);
    }
  };

  const handleAdapt = async () => {
    setAdaptLoading(true);
    try {
      await outputApi.adapt(projectId);
      message.success('平台适配任务已提交');
      fetchOutputs();
    } catch {
      message.error('适配失败');
    } finally {
      setAdaptLoading(false);
    }
  };

  const getPlatformLabel = (platform?: string): string => {
    if (!platform) return '母版';
    return PLATFORM_LABELS[platform as Platform] ?? platform;
  };

  return (
    <Card
      title="输出预览"
      size="small"
      extra={
        <Space size="small">
          <Button
            size="small"
            icon={<ScissorOutlined />}
            loading={renderLoading}
            onClick={handleRender}
          >
            渲染
          </Button>
          <Button
            size="small"
            icon={<ApiOutlined />}
            loading={adaptLoading}
            onClick={handleAdapt}
          >
            适配
          </Button>
        </Space>
      }
    >
      {outputs.length === 0 ? (
        <Empty description="暂无输出视频，请先渲染" image={Empty.PRESENTED_IMAGE_SIMPLE} />
      ) : (
        <List
          size="small"
          dataSource={outputs}
          renderItem={(item) => (
            <List.Item
              actions={[
                <Button
                  key="play"
                  size="small"
                  type="text"
                  icon={<PlayCircleOutlined />}
                  href={outputApi.getStreamUrl(projectId, item.id)}
                  target="_blank"
                />,
                <Button
                  key="download"
                  size="small"
                  type="text"
                  icon={<DownloadOutlined />}
                  href={outputApi.getDownloadUrl(projectId, item.id)}
                />,
              ]}
            >
              <Space wrap>
                <Tag color={item.platform ? undefined : 'gold'}>
                  {getPlatformLabel(item.platform)}
                </Tag>
                {item.width && item.height && (
                  <span style={{ fontSize: 12, color: '#555' }}>
                    {item.width}×{item.height}
                  </span>
                )}
                {item.durationMs != null && (
                  <span style={{ fontSize: 12, color: '#999' }}>
                    {formatDuration(item.durationMs)}
                  </span>
                )}
                {item.fileSize != null && (
                  <span style={{ fontSize: 12, color: '#999' }}>
                    {formatFileSize(item.fileSize)}
                  </span>
                )}
              </Space>
            </List.Item>
          )}
        />
      )}
    </Card>
  );
};

export default OutputPreviewPanel;
