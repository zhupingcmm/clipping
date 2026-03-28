import React, { useEffect, useState } from 'react';
import { Table, Button, message, Space } from 'antd';
import { ReloadOutlined } from '@ant-design/icons';
import { uploadApi } from '../../api/uploadApi';
import StatusBadge from '../../components/StatusBadge';
import PlatformIcon from '../../components/PlatformIcon';
import { formatDateTime } from '../../utils/formatters';
import type { UploadRecord } from '../../types/platform';
import { UploadStatus } from '../../types/platform';
import type { ColumnsType } from 'antd/es/table';

const UploadManagement: React.FC = () => {
  const [records, setRecords] = useState<UploadRecord[]>([]);
  const [loading, setLoading] = useState(false);

  const fetchRecords = async () => {
    setLoading(true);
    try {
      const data = await uploadApi.listRecords();
      setRecords(data);
    } catch {
      message.error('获取上传记录失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchRecords();
  }, []);

  const handleRetry = async (id: number) => {
    try {
      await uploadApi.retry(id);
      message.success('重试已提交');
      fetchRecords();
    } catch {
      message.error('重试失败');
    }
  };

  const columns: ColumnsType<UploadRecord> = [
    {
      title: '平台',
      dataIndex: 'platform',
      width: 100,
      render: (p) => <PlatformIcon platform={p} />,
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (s) => <StatusBadge type="upload" status={s} />,
    },
    {
      title: '平台链接',
      dataIndex: 'platformUrl',
      ellipsis: true,
      render: (url) =>
        url ? (
          <a href={url} target="_blank" rel="noopener noreferrer">
            查看
          </a>
        ) : (
          '-'
        ),
    },
    {
      title: '上传时间',
      dataIndex: 'uploadedAt',
      width: 180,
      render: (t) => (t ? formatDateTime(t) : '-'),
    },
    {
      title: '错误信息',
      dataIndex: 'errorMessage',
      ellipsis: true,
      render: (msg) => msg || '-',
    },
    {
      title: '操作',
      width: 80,
      render: (_, record) =>
        record.status === UploadStatus.FAILED ? (
          <Button size="small" onClick={() => handleRetry(record.id)}>
            重试
          </Button>
        ) : null,
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>上传管理</h2>
        <Button icon={<ReloadOutlined />} onClick={fetchRecords}>
          刷新
        </Button>
      </div>
      <Table
        rowKey="id"
        columns={columns}
        dataSource={records}
        loading={loading}
        pagination={{ pageSize: 20 }}
      />
    </div>
  );
};

export default UploadManagement;
