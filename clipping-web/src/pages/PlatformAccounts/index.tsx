import React, { useEffect, useState } from 'react';
import { Table, Button, Space, message, Popconfirm, Tag, Modal, Form, Select, Input } from 'antd';
import { PlusOutlined, DeleteOutlined, CheckCircleOutlined } from '@ant-design/icons';
import { platformApi } from '../../api/platformApi';
import PlatformIcon from '../../components/PlatformIcon';
import type { PlatformAccountDTO } from '../../types/platform';
import { Platform, AuthType, AccountStatus } from '../../types/platform';
import { PLATFORM_LABELS } from '../../utils/constants';
import type { ColumnsType } from 'antd/es/table';

const STATUS_COLOR: Record<AccountStatus, string> = {
  [AccountStatus.ACTIVE]: 'success',
  [AccountStatus.EXPIRED]: 'warning',
  [AccountStatus.NEEDS_REAUTH]: 'error',
  [AccountStatus.BANNED]: 'error',
};

const PlatformAccounts: React.FC = () => {
  const [accounts, setAccounts] = useState<PlatformAccountDTO[]>([]);
  const [loading, setLoading] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [form] = Form.useForm();

  const fetchAccounts = async () => {
    setLoading(true);
    try {
      const data = await platformApi.list();
      setAccounts(data);
    } catch {
      message.error('获取账号列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAccounts();
  }, []);

  const handleAdd = async (values: { platform: Platform; accountName: string; authType: AuthType }) => {
    try {
      await platformApi.create(values);
      message.success('账号添加成功');
      setModalOpen(false);
      form.resetFields();
      fetchAccounts();
    } catch {
      message.error('添加失败');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await platformApi.delete(id);
      setAccounts((prev) => prev.filter((a) => a.id !== id));
      message.success('已删除');
    } catch {
      message.error('删除失败');
    }
  };

  const handleVerify = async (id: number) => {
    try {
      const result = await platformApi.verify(id);
      message.info(result.verified ? '账号验证通过' : '账号验证失败，请重新授权');
      fetchAccounts();
    } catch {
      message.error('验证失败');
    }
  };

  const columns: ColumnsType<PlatformAccountDTO> = [
    {
      title: '平台',
      dataIndex: 'platform',
      width: 120,
      render: (p) => <PlatformIcon platform={p} />,
    },
    { title: '账号名', dataIndex: 'accountName' },
    {
      title: '授权方式',
      dataIndex: 'authType',
      width: 100,
      render: (t) => (t === AuthType.OAUTH ? 'OAuth' : 'Cookie'),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (s: AccountStatus) => <Tag color={STATUS_COLOR[s]}>{s}</Tag>,
    },
    {
      title: '操作',
      width: 160,
      render: (_, record) => (
        <Space>
          <Button size="small" icon={<CheckCircleOutlined />} onClick={() => handleVerify(record.id)}>
            验证
          </Button>
          <Popconfirm title="确定删除？" onConfirm={() => handleDelete(record.id)}>
            <Button size="small" danger icon={<DeleteOutlined />} />
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>平台账号管理</h2>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setModalOpen(true)}>
          绑定账号
        </Button>
      </div>
      <Table rowKey="id" columns={columns} dataSource={accounts} loading={loading} pagination={false} />

      <Modal title="绑定平台账号" open={modalOpen} onCancel={() => setModalOpen(false)} onOk={() => form.submit()}>
        <Form form={form} layout="vertical" onFinish={handleAdd}>
          <Form.Item name="platform" label="平台" rules={[{ required: true }]}>
            <Select
              options={Object.values(Platform).map((p) => ({ value: p, label: PLATFORM_LABELS[p] }))}
            />
          </Form.Item>
          <Form.Item name="accountName" label="账号名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="authType" label="授权方式" rules={[{ required: true }]}>
            <Select
              options={[
                { value: AuthType.OAUTH, label: 'OAuth 授权' },
                { value: AuthType.COOKIE, label: 'Cookie 登录' },
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
};

export default PlatformAccounts;
