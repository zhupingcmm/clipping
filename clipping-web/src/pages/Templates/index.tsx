import React, { useEffect, useState } from 'react';
import { Table, Button, Space, message, Popconfirm, Modal, Form, Input, Select, Tag } from 'antd';
import { PlusOutlined, DeleteOutlined, EditOutlined } from '@ant-design/icons';
import { templateApi } from '../../api/templateApi';
import type { EditingTemplate } from '../../types/template';
import type { ColumnsType } from 'antd/es/table';

const CATEGORY_OPTIONS = [
  { value: 'VLOG', label: 'Vlog' },
  { value: 'GAMING', label: '游戏' },
  { value: 'PRODUCT', label: '产品评测' },
  { value: 'EDUCATION', label: '教育' },
  { value: 'OTHER', label: '其他' },
];

const Templates: React.FC = () => {
  const [templates, setTemplates] = useState<EditingTemplate[]>([]);
  const [loading, setLoading] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form] = Form.useForm();

  const fetchTemplates = async () => {
    setLoading(true);
    try {
      const data = await templateApi.list();
      setTemplates(data);
    } catch {
      message.error('获取模板失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTemplates();
  }, []);

  const handleSubmit = async (values: Partial<EditingTemplate>) => {
    try {
      if (editingId != null) {
        await templateApi.update(editingId, values);
        message.success('模板已更新');
      } else {
        await templateApi.create(values);
        message.success('模板已创建');
      }
      setModalOpen(false);
      setEditingId(null);
      form.resetFields();
      fetchTemplates();
    } catch {
      message.error('操作失败');
    }
  };

  const handleEdit = (record: EditingTemplate) => {
    setEditingId(record.id);
    form.setFieldsValue(record);
    setModalOpen(true);
  };

  const handleDelete = async (id: number) => {
    try {
      await templateApi.delete(id);
      setTemplates((prev) => prev.filter((t) => t.id !== id));
      message.success('已删除');
    } catch {
      message.error('删除失败');
    }
  };

  const openCreate = () => {
    setEditingId(null);
    form.resetFields();
    setModalOpen(true);
  };

  const columns: ColumnsType<EditingTemplate> = [
    { title: '名称', dataIndex: 'name' },
    {
      title: '描述',
      dataIndex: 'description',
      ellipsis: true,
      render: (d) => d ?? '-',
    },
    {
      title: '分类',
      dataIndex: 'category',
      width: 100,
      render: (c) => (c ? <Tag>{c}</Tag> : '-'),
    },
    {
      title: '类型',
      dataIndex: 'isSystem',
      width: 80,
      render: (s) => (s ? <Tag color="blue">系统</Tag> : <Tag>自定义</Tag>),
    },
    {
      title: '操作',
      width: 140,
      render: (_, record) => (
        <Space>
          <Button
            size="small"
            icon={<EditOutlined />}
            onClick={() => handleEdit(record)}
            disabled={record.isSystem}
          />
          <Popconfirm title="确定删除？" onConfirm={() => handleDelete(record.id)}>
            <Button size="small" danger icon={<DeleteOutlined />} disabled={record.isSystem} />
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>剪辑模板</h2>
        <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
          新建模板
        </Button>
      </div>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={templates}
        loading={loading}
        pagination={false}
      />

      <Modal
        title={editingId != null ? '编辑模板' : '新建模板'}
        open={modalOpen}
        onCancel={() => { setModalOpen(false); setEditingId(null); }}
        onOk={() => form.submit()}
        destroyOnClose
      >
        <Form form={form} layout="vertical" onFinish={handleSubmit}>
          <Form.Item name="name" label="模板名称" rules={[{ required: true, message: '请输入模板名称' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item name="category" label="分类" rules={[{ required: true, message: '请选择分类' }]}>
            <Select options={CATEGORY_OPTIONS} />
          </Form.Item>
          <Form.Item name="config" label="配置 (JSON)">
            <Input.TextArea
              rows={6}
              placeholder='{"transition": "fade", "subtitles": true}'
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
};

export default Templates;
