import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Row, Col, Button, Space, List, message, Spin, Popconfirm } from 'antd';
import {
  ArrowLeftOutlined,
  PlayCircleOutlined,
  CloudUploadOutlined,
  DeleteOutlined,
} from '@ant-design/icons';
import { projectApi } from '../../api/projectApi';
import { videoApi } from '../../api/videoApi';
import { segmentApi } from '../../api/segmentApi';
import { outputApi } from '../../api/outputApi';
import { useProjectStore } from '../../stores/projectStore';
import VideoUploader from '../../components/VideoUploader';
import VideoPlayer from './VideoPlayer';
import Timeline from './Timeline';
import AiControlPanel from './AiControlPanel';
import EditConfigPanel from './EditConfigPanel';
import OutputPreviewPanel from './OutputPreviewPanel';
import type { VideoUploadResponse, SegmentDTO } from '../../types/video';
import { formatDuration, formatFileSize } from '../../utils/formatters';

const ProjectEditor: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const projectId = Number(id);
  const { currentProject, setCurrentProject } = useProjectStore();

  const [videos, setVideos] = useState<VideoUploadResponse[]>([]);
  const [segments, setSegments] = useState<SegmentDTO[]>([]);
  const [selectedVideoId, setSelectedVideoId] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);
  // Incremented after transcription to force the subtitle track to reload
  const [subtitleVersion, setSubtitleVersion] = useState(0);

  const fetchProject = async () => {
    try {
      const project = await projectApi.get(projectId);
      setCurrentProject(project);
    } catch {
      message.error('获取项目失败');
      navigate('/');
    }
  };

  const fetchVideos = async () => {
    try {
      const data = await videoApi.list(projectId);
      setVideos(data);
      if (data.length > 0 && !selectedVideoId) {
        setSelectedVideoId(data[0].id);
      }
    } catch {
      // ignore
    }
  };

  const fetchSegments = async () => {
    try {
      const data = await segmentApi.list(projectId, selectedVideoId ?? undefined);
      setSegments(data);
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    const init = async () => {
      setLoading(true);
      await fetchProject();
      await fetchVideos();
      setLoading(false);
    };
    init();
  }, [projectId]);

  useEffect(() => {
    if (selectedVideoId) {
      fetchSegments();
      setSubtitleVersion(0); // reset so we probe fresh when transcription hasn't run yet
    }
  }, [selectedVideoId]);

  const handleToggleSegment = async (segmentId: number, selected: boolean) => {
    try {
      await segmentApi.updateSelection(projectId, segmentId, selected);
      setSegments((prev) => prev.map((s) => (s.id === segmentId ? { ...s, selected } : s)));
    } catch {
      message.error('更新失败');
    }
  };

  const handleDeleteVideo = async (videoId: number) => {
    try {
      await videoApi.delete(projectId, videoId);
      setVideos((prev) => prev.filter((v) => v.id !== videoId));
      if (selectedVideoId === videoId) {
        setSelectedVideoId(null);
      }
      message.success('视频已删除');
    } catch {
      message.error('删除失败');
    }
  };

  const handleRender = async () => {
    try {
      await outputApi.render(projectId);
      message.success('渲染任务已提交');
    } catch {
      message.error('渲染失败');
    }
  };

  if (loading) return <Spin size="large" style={{ display: 'block', margin: '100px auto' }} />;

  return (
    <div>
      {/* Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <Space>
          <Button icon={<ArrowLeftOutlined />} onClick={() => navigate('/')}>
            返回
          </Button>
          <h2 style={{ margin: 0 }}>{currentProject?.name}</h2>
        </Space>
        <Space>
          <Button type="primary" icon={<PlayCircleOutlined />} onClick={handleRender}>
            渲染
          </Button>
          <Button icon={<CloudUploadOutlined />} onClick={() => navigate('/uploads')}>
            上传
          </Button>
        </Space>
      </div>

      <Row gutter={16}>
        {/* Left: Source videos */}
        <Col span={4}>
          <div style={{ marginBottom: 12, fontWeight: 600 }}>源视频</div>
          <List
            size="small"
            bordered
            dataSource={videos}
            renderItem={(v) => (
              <List.Item
                style={{
                  cursor: 'pointer',
                  background: selectedVideoId === v.id ? '#e6f4ff' : undefined,
                }}
                onClick={() => setSelectedVideoId(v.id)}
                actions={[
                  <Popconfirm
                    key="del"
                    title="确定删除？"
                    onConfirm={(e) => { e?.stopPropagation(); handleDeleteVideo(v.id); }}
                  >
                    <DeleteOutlined onClick={(e) => e.stopPropagation()} />
                  </Popconfirm>,
                ]}
              >
                <div style={{ fontSize: 12, overflow: 'hidden', textOverflow: 'ellipsis' }}>
                  <div>{v.originalName}</div>
                  <div style={{ color: '#999' }}>
                    {formatDuration(v.durationMs)} | {formatFileSize(v.fileSize)}
                  </div>
                </div>
              </List.Item>
            )}
            footer={<VideoUploader projectId={projectId} onSuccess={fetchVideos} />}
          />
        </Col>

        {/* Center: Player + Timeline */}
        <Col span={14}>
          {selectedVideoId ? (
            <VideoPlayer projectId={projectId} videoId={selectedVideoId} subtitleVersion={subtitleVersion} />
          ) : (
            <div style={{ height: 300, display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#000', color: '#666' }}>
              请先上传或选择视频
            </div>
          )}
          <div style={{ marginTop: 12 }}>
            <Timeline
              segments={segments}
              totalDurationMs={videos.find((v) => v.id === selectedVideoId)?.durationMs ?? 0}
              onToggleSelect={handleToggleSegment}
            />
          </div>
        </Col>

        {/* Right: AI + Config panels */}
        <Col span={6}>
          <Space direction="vertical" style={{ width: '100%' }} size={12}>
            <AiControlPanel
              projectId={projectId}
              videoId={selectedVideoId}
              hasTranscript={videos.find((v) => v.id === selectedVideoId)?.hasTranscript ?? false}
              onActionComplete={() => { fetchSegments(); fetchVideos(); }}
              onTranscribeComplete={() => setSubtitleVersion((v) => v + 1)}
            />
            <EditConfigPanel projectId={projectId} />
            <OutputPreviewPanel projectId={projectId} />
          </Space>
        </Col>
      </Row>
    </div>
  );
};

export default ProjectEditor;
