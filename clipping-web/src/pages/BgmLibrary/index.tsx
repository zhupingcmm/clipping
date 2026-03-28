import React, { useEffect, useState } from 'react';
import { Table, Button, Space, message, Popconfirm, Modal, Form, Input, Select, Upload, Tag } from 'antd';
import { PlusOutlined, DeleteOutlined, PlayCircleOutlined, PauseCircleOutlined } from '@ant-design/icons';
import { bgmApi } from '../../api/bgmApi';
import { formatDuration } from '../../utils/formatters';
import type { BgmTrack } from '../../types/bgm';
import type { ColumnsType } from 'antd/es/table';

const MOOD_OPTIONS = [
  { value: 'cheerful', label: '欢快' },
  { value: 'calm', label: '舒缓' },
  { value: 'epic', label: '史诗' },
  { value: 'romantic', label: '浪漫' },
  { value: 'sad', label: '悲伤' },
  { value: 'energetic', label: '活力' },
];

const BgmLibrary: React.FC = () => {
  const [tracks, setTracks] = useState<BgmTrack[]>([]);
  const [loading, setLoading] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [filterMood, setFilterMood] = useState<string | undefined>(undefined);
  const [playingId, setPlayingId] = useState<number | null>(null);
  const [audioRef] = useState(() => new Audio());
  const [form] = Form.useForm();
  const [uploadFile, setUploadFile] = useState<File | null>(null);

  const fetchTracks = async (mood?: string) => {
    setLoading(true);
    try {
      const data = await bgmApi.list(mood);
      setTracks(data);
    } catch {
      message.error('获取 BGM 列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTracks();
    return () => {
      audioRef.pause();
    };
  }, []);

  const handleMoodFilter = (mood: string | undefined) => {
    setFilterMood(mood);
    fetchTracks(mood);
  };

  const togglePlay = (track: BgmTrack) => {
    if (playingId === track.id) {
      audioRef.pause();
      setPlayingId(null);
    } else {
      audioRef.src = bgmApi.getStreamUrl(track.id);
      audioRef.play().catch(() => message.error('播放失败'));
      setPlayingId(track.id);
      audioRef.onended = () => setPlayingId(null);
    }
  };

  const handleUpload = async (values: { name: string; mood: string; genre: string }) => {
    if (!uploadFile) {
      message.error('请选择音频文件');
      return;
    }
    try {
      await bgmApi.upload(uploadFile, values.name, values.mood, values.genre);
      message.success('BGM 上传成功');
      setModalOpen(false);
      form.resetFields();
      setUploadFile(null);
      fetchTracks(filterMood);
    } catch {
      message.error('上传失败');
    }
  };

  const handleDelete = async (id: number) => {
    if (playingId === id) {
      audioRef.pause();
      setPlayingId(null);
    }
    try {
      await bgmApi.delete(id);
      setTracks((prev) => prev.filter((t) => t.id !== id));
      message.success('已删除');
    } catch {
      message.error('删除失败');
    }
  };

  const columns: ColumnsType<BgmTrack> = [
    {
      title: '',
      width: 40,
      render: (_, record) => (
        <Button
          type="text"
          size="small"
          icon={playingId === record.id ? <PauseCircleOutlined /> : <PlayCircleOutlined />}
          onClick={() => togglePlay(record)}
        />
      ),
    },
    { title: '曲名', dataIndex: 'name' },
    { title: '艺术家', dataIndex: 'artist', width: 120, render: (v) => v ?? '-' },
    {
      title: '情绪',
      dataIndex: 'mood',
      width: 80,
      render: (m) => (m ? <Tag>{m}</Tag> : '-'),
    },
    { title: '流派', dataIndex: 'genre', width: 80, render: (v) => v ?? '-' },
    { title: 'BPM', dataIndex: 'tempoBpm', width: 60, render: (v) => v ?? '-' },
    {
      title: '时长',
      dataIndex: 'durationMs',
      width: 80,
      render: (ms) => (ms != null ? formatDuration(ms) : '-'),
    },
    {
      title: '操作',
      width: 60,
      render: (_, record) => (
        <Popconfirm title="确定删除？" onConfirm={() => handleDelete(record.id)}>
          <Button size="small" danger icon={<DeleteOutlined />} />
        </Popconfirm>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <Space>
          <h2 style={{ margin: 0 }}>BGM 音乐库</h2>
          <Select
            allowClear
            placeholder="按情绪筛选"
            style={{ width: 120 }}
            options={MOOD_OPTIONS}
            value={filterMood}
            onChange={handleMoodFilter}
          />
        </Space>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setModalOpen(true)}>
          上传 BGM
        </Button>
      </div>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={tracks}
        loading={loading}
        pagination={{ pageSize: 20 }}
      />

      <Modal
        title="上传 BGM"
        open={modalOpen}
        onCancel={() => { setModalOpen(false); setUploadFile(null); }}
        onOk={() => form.submit()}
        destroyOnClose
      >
        <Form form={form} layout="vertical" onFinish={handleUpload}>
          <Form.Item label="音频文件" required>
            <Upload
              accept=".mp3,.wav,.flac,.aac,.ogg"
              maxCount={1}
              beforeUpload={(file) => { setUploadFile(file); return false; }}
              onRemove={() => setUploadFile(null)}
            >
              <Button>选择文件</Button>
            </Upload>
          </Form.Item>
          <Form.Item name="name" label="曲名" rules={[{ required: true, message: '请输入曲名' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="mood" label="情绪" rules={[{ required: true, message: '请选择情绪' }]}>
            <Select options={MOOD_OPTIONS} />
          </Form.Item>
          <Form.Item name="genre" label="流派" rules={[{ required: true, message: '请输入流派' }]}>
            <Input placeholder="如 Pop、Electronic、Classical" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
};

export default BgmLibrary;
