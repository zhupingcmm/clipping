import React, { useState } from 'react';
import { Button, Card, Space, message, Typography, Tag, Divider, List } from 'antd';
import {
  AudioOutlined,
  ThunderboltOutlined,
  EditOutlined,
  CustomerServiceOutlined,
  PictureOutlined,
} from '@ant-design/icons';
import { aiApi } from '../../api/aiApi';
import type { SegmentDTO } from '../../types/video';
import type { BgmTrack } from '../../types/bgm';

const { Text } = Typography;

interface AiControlPanelProps {
  projectId: number;
  videoId?: number | null;
  onActionComplete?: () => void;
}

interface MetadataResult {
  title: string;
  description: string;
  tags: string[];
}

interface AiResults {
  highlights?: SegmentDTO[];
  metadata?: MetadataResult;
  bgmTracks?: BgmTrack[];
  coverPath?: string;
}

const AiControlPanel: React.FC<AiControlPanelProps> = ({ projectId, videoId, onActionComplete }) => {
  const [loading, setLoading] = useState<string | null>(null);
  const [results, setResults] = useState<AiResults>({});

  const run = async <T,>(label: string, fn: () => Promise<T>, onResult?: (data: T) => void) => {
    setLoading(label);
    try {
      const data = await fn();
      message.success(`${label}完成`);
      onResult?.(data);
      onActionComplete?.();
    } catch {
      message.error(`${label}失败`);
    } finally {
      setLoading(null);
    }
  };

  return (
    <Card title="AI 控制面板" size="small">
      <Space direction="vertical" style={{ width: '100%' }}>
        <Button
          block
          icon={<AudioOutlined />}
          loading={loading === '转录字幕'}
          disabled={!videoId}
          onClick={() => run('转录字幕', () => aiApi.transcribe(videoId!))}
        >
          转录字幕
        </Button>

        <Button
          block
          icon={<ThunderboltOutlined />}
          loading={loading === '检测高光'}
          onClick={() =>
            run('检测高光', () => aiApi.detectHighlights(projectId), (data) =>
              setResults((prev) => ({ ...prev, highlights: data })),
            )
          }
        >
          检测高光
        </Button>
        {results.highlights && results.highlights.length > 0 && (
          <Text type="secondary" style={{ fontSize: 12 }}>
            检测到 {results.highlights.length} 个高光片段
          </Text>
        )}

        <Button
          block
          icon={<EditOutlined />}
          loading={loading === '生成文案'}
          onClick={() =>
            run('生成文案', () => aiApi.generateMetadata(projectId), (data) =>
              setResults((prev) => ({
                ...prev,
                metadata: data as unknown as MetadataResult,
              })),
            )
          }
        >
          生成标题 / 描述 / 标签
        </Button>
        {results.metadata && (
          <div style={{ fontSize: 12, background: '#fafafa', padding: '6px 8px', borderRadius: 4 }}>
            <div><Text strong>标题：</Text>{results.metadata.title}</div>
            {results.metadata.description && (
              <div style={{ marginTop: 4 }}>
                <Text strong>描述：</Text>
                <Text type="secondary">{results.metadata.description}</Text>
              </div>
            )}
            {results.metadata.tags?.length > 0 && (
              <div style={{ marginTop: 4 }}>
                {results.metadata.tags.map((t) => (
                  <Tag key={t} style={{ marginBottom: 2 }}>{t}</Tag>
                ))}
              </div>
            )}
          </div>
        )}

        <Button
          block
          icon={<CustomerServiceOutlined />}
          loading={loading === '推荐BGM'}
          onClick={() =>
            run('推荐BGM', () => aiApi.suggestBgm(projectId), (data) =>
              setResults((prev) => ({ ...prev, bgmTracks: data })),
            )
          }
        >
          推荐 BGM
        </Button>
        {results.bgmTracks && results.bgmTracks.length > 0 && (
          <List
            size="small"
            dataSource={results.bgmTracks.slice(0, 3)}
            renderItem={(track) => (
              <List.Item style={{ padding: '2px 0' }}>
                <Text style={{ fontSize: 12 }}>
                  {track.name}{track.artist ? ` — ${track.artist}` : ''}
                  {track.mood ? <Tag style={{ marginLeft: 4 }}>{track.mood}</Tag> : null}
                </Text>
              </List.Item>
            )}
          />
        )}

        <Button
          block
          icon={<PictureOutlined />}
          loading={loading === '选择封面'}
          onClick={() =>
            run('选择封面', () => aiApi.selectCover(projectId), (data) =>
              setResults((prev) => ({ ...prev, coverPath: data.coverPath })),
            )
          }
        >
          选择封面
        </Button>
        {results.coverPath && (
          <>
            <Divider style={{ margin: '4px 0' }} />
            <img
              src={`/api${results.coverPath}`}
              alt="封面预览"
              style={{ width: '100%', borderRadius: 4, maxHeight: 120, objectFit: 'cover' }}
              onError={(e) => { (e.target as HTMLImageElement).style.display = 'none'; }}
            />
          </>
        )}
      </Space>
    </Card>
  );
};

export default AiControlPanel;
