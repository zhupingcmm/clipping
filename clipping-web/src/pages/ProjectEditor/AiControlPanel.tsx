import React, { useState, useEffect } from 'react';
import { Button, Card, Space, message, Typography, Tag, Divider, List, Steps, Alert } from 'antd';
import {
  AudioOutlined,
  ScissorOutlined,
  ThunderboltOutlined,
  EditOutlined,
  CustomerServiceOutlined,
  PictureOutlined,
  LockOutlined,
} from '@ant-design/icons';
import { aiApi } from '../../api/aiApi';
import type { SegmentDTO } from '../../types/video';
import type { BgmTrack } from '../../types/bgm';

const { Text } = Typography;

interface AiControlPanelProps {
  projectId: number;
  videoId?: number | null;
  hasTranscript?: boolean;
  onActionComplete?: () => void;
  /** Called specifically after transcription succeeds, so the player can reload subtitles. */
  onTranscribeComplete?: () => void;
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

const AiControlPanel: React.FC<AiControlPanelProps> = ({
  projectId,
  videoId,
  hasTranscript = false,
  onActionComplete,
  onTranscribeComplete,
}) => {
  const [currentStep, setCurrentStep] = useState(() => (hasTranscript ? 1 : 0));
  const [loading, setLoading] = useState<string | null>(null);
  const [sceneDetecting, setSceneDetecting] = useState(false);
  const [scenesDetected, setScenesDetected] = useState(false);
  const [results, setResults] = useState<AiResults>({});

  // Derived completion flags
  const step0Done = hasTranscript;
  const step1Done = scenesDetected;
  const step2Done = (results.highlights?.length ?? 0) > 0;
  const step3Done = !!results.metadata;

  // Auto-advance from step 0 once transcript arrives
  useEffect(() => {
    if (hasTranscript && currentStep === 0) {
      setCurrentStep(1);
    }
  }, [hasTranscript]);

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

  const handleDetectScenes = async () => {
    if (!videoId) return;
    setSceneDetecting(true);
    try {
      await aiApi.detectScenes(videoId);
      message.info('场景检测中，稍后自动刷新');
      setTimeout(() => onActionComplete?.(), 3000);
      setTimeout(() => {
        onActionComplete?.();
        setScenesDetected(true);
        setSceneDetecting(false);
        if (currentStep === 1) setCurrentStep(2);
      }, 8000);
    } catch {
      message.error('场景检测失败');
      setSceneDetecting(false);
    }
  };

  const stepItems = [
    {
      title: '转录',
      status: step0Done ? ('finish' as const) : currentStep === 0 ? ('process' as const) : ('wait' as const),
    },
    {
      title: '场景',
      status: step1Done ? ('finish' as const) : currentStep === 1 ? ('process' as const) : ('wait' as const),
    },
    {
      title: '高光',
      icon: !hasTranscript ? <LockOutlined /> : undefined,
      status: step2Done ? ('finish' as const) : currentStep === 2 ? ('process' as const) : ('wait' as const),
    },
    {
      title: '生成',
      icon: !hasTranscript ? <LockOutlined /> : undefined,
      status: step3Done ? ('finish' as const) : currentStep === 3 ? ('process' as const) : ('wait' as const),
    },
  ];

  const handleStepChange = (step: number) => {
    if ((step === 2 || step === 3) && !hasTranscript) return;
    setCurrentStep(step);
  };

  const renderStepContent = () => {
    switch (currentStep) {
      case 0:
        return (
          <Space direction="vertical" style={{ width: '100%' }}>
            {step0Done ? (
              <Alert type="success" showIcon message="转录完成，字幕已生成" />
            ) : (
              <Button
                block
                icon={<AudioOutlined />}
                loading={loading === '转录字幕'}
                disabled={!videoId}
                onClick={() =>
                  run('转录字幕', () => aiApi.transcribe(videoId!), () => onTranscribeComplete?.())
                }
              >
                转录字幕
              </Button>
            )}
          </Space>
        );

      case 1:
        return (
          <Space direction="vertical" style={{ width: '100%' }}>
            {step1Done ? (
              <Alert type="success" showIcon message="场景检测完成" />
            ) : (
              <Button
                block
                icon={<ScissorOutlined />}
                loading={sceneDetecting}
                disabled={!videoId}
                onClick={handleDetectScenes}
              >
                {sceneDetecting ? '检测中...' : '场景检测'}
              </Button>
            )}
          </Space>
        );

      case 2:
        if (!hasTranscript) {
          return <Alert type="warning" showIcon message="请先完成步骤 1：转录字幕" />;
        }
        return (
          <Space direction="vertical" style={{ width: '100%' }}>
            <Button
              block
              icon={<ThunderboltOutlined />}
              loading={loading === '检测高光'}
              onClick={() =>
                run('检测高光', () => aiApi.detectHighlights(projectId), (data) => {
                  setResults((prev) => ({ ...prev, highlights: data }));
                  if (currentStep === 2) setCurrentStep(3);
                })
              }
            >
              检测高光
            </Button>
            {results.highlights && results.highlights.length > 0 && (
              <Text type="secondary" style={{ fontSize: 12 }}>
                检测到 {results.highlights.length} 个高光片段
              </Text>
            )}
          </Space>
        );

      case 3:
        if (!hasTranscript) {
          return <Alert type="warning" showIcon message="请先完成步骤 1：转录字幕" />;
        }
        return (
          <Space direction="vertical" style={{ width: '100%' }}>
            <Button
              block
              icon={<EditOutlined />}
              loading={loading === '生成文案'}
              onClick={() =>
                run('生成文案', () => aiApi.generateMetadata(projectId), (data) =>
                  setResults((prev) => ({ ...prev, metadata: data as unknown as MetadataResult })),
                )
              }
            >
              生成标题 / 描述 / 标签
            </Button>
            {results.metadata && (
              <div style={{ fontSize: 12, background: '#fafafa', padding: '6px 8px', borderRadius: 4 }}>
                <div>
                  <Text strong>标题：</Text>
                  {results.metadata.title}
                </div>
                {results.metadata.description && (
                  <div style={{ marginTop: 4 }}>
                    <Text strong>描述：</Text>
                    <Text type="secondary">{results.metadata.description}</Text>
                  </div>
                )}
                {results.metadata.tags?.length > 0 && (
                  <div style={{ marginTop: 4 }}>
                    {results.metadata.tags.map((t) => (
                      <Tag key={t} style={{ marginBottom: 2 }}>
                        {t}
                      </Tag>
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
                      {track.name}
                      {track.artist ? ` — ${track.artist}` : ''}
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
                  onError={(e) => {
                    (e.target as HTMLImageElement).style.display = 'none';
                  }}
                />
              </>
            )}
          </Space>
        );

      default:
        return null;
    }
  };

  return (
    <Card title="AI 工作流" size="small">
      <Steps
        current={currentStep}
        size="small"
        onChange={handleStepChange}
        style={{ marginBottom: 16 }}
        items={stepItems}
      />
      <div style={{ minHeight: 80 }}>{renderStepContent()}</div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 12 }}>
        <Button size="small" disabled={currentStep === 0} onClick={() => setCurrentStep((s) => s - 1)}>
          上一步
        </Button>
        <Button
          size="small"
          type="primary"
          disabled={currentStep === 3 || (currentStep + 1 >= 2 && !hasTranscript)}
          onClick={() => setCurrentStep((s) => s + 1)}
        >
          下一步
        </Button>
      </div>
    </Card>
  );
};

export default AiControlPanel;
