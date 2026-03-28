import React, { useEffect } from 'react';
import { Table, Button, Space, message, Popconfirm } from 'antd';
import { ReloadOutlined } from '@ant-design/icons';
import { taskApi } from '../../api/taskApi';
import { useTaskStore } from '../../stores/taskStore';
import StatusBadge from '../../components/StatusBadge';
import ProgressBar from '../../components/ProgressBar';
import { TASK_TYPE_LABELS } from '../../utils/constants';
import { TaskStatus } from '../../types/task';
import { formatDateTime } from '../../utils/formatters';
import type { TaskDTO } from '../../types/task';
import type { ColumnsType } from 'antd/es/table';

const TaskMonitor: React.FC = () => {
  const { tasks, setTasks } = useTaskStore();
  const [loading, setLoading] = React.useState(false);

  const fetchTasks = async () => {
    setLoading(true);
    try {
      const data = await taskApi.list();
      setTasks(data);
    } catch {
      message.error('获取任务列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTasks();
    const interval = setInterval(fetchTasks, 5000);
    return () => clearInterval(interval);
  }, []);

  const handleRetry = async (id: number) => {
    try {
      await taskApi.retry(id);
      message.success('重试已提交');
      fetchTasks();
    } catch {
      message.error('重试失败');
    }
  };

  const handleCancel = async (id: number) => {
    try {
      await taskApi.cancel(id);
      message.success('已取消');
      fetchTasks();
    } catch {
      message.error('取消失败');
    }
  };

  const columns: ColumnsType<TaskDTO> = [
    { title: 'ID', dataIndex: 'id', width: 60 },
    {
      title: '类型',
      dataIndex: 'taskType',
      width: 120,
      render: (t) => TASK_TYPE_LABELS[t as keyof typeof TASK_TYPE_LABELS] || t,
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (s) => <StatusBadge type="task" status={s} />,
    },
    {
      title: '进度',
      dataIndex: 'progress',
      width: 180,
      render: (p, record) => (
        <ProgressBar
          percent={p}
          status={record.status === TaskStatus.FAILED ? 'exception' : 'active'}
        />
      ),
    },
    {
      title: '创建时间',
      dataIndex: 'createdAt',
      width: 180,
      render: (t) => formatDateTime(t),
    },
    {
      title: '错误信息',
      dataIndex: 'errorMessage',
      ellipsis: true,
      render: (msg) => msg || '-',
    },
    {
      title: '操作',
      width: 140,
      render: (_, record) => (
        <Space>
          {record.status === TaskStatus.FAILED && (
            <Button size="small" onClick={() => handleRetry(record.id)}>
              重试
            </Button>
          )}
          {(record.status === TaskStatus.RUNNING || record.status === TaskStatus.QUEUED) && (
            <Popconfirm title="确定取消？" onConfirm={() => handleCancel(record.id)}>
              <Button size="small" danger>
                取消
              </Button>
            </Popconfirm>
          )}
        </Space>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>任务监控</h2>
        <Button icon={<ReloadOutlined />} onClick={fetchTasks}>
          刷新
        </Button>
      </div>
      <Table
        rowKey="id"
        columns={columns}
        dataSource={tasks}
        loading={loading}
        pagination={{ pageSize: 20 }}
      />
    </div>
  );
};

export default TaskMonitor;
