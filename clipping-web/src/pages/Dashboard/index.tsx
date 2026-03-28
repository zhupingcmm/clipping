import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Card, Row, Col, Button, Modal, Form, Input, Empty, Spin, message, Popconfirm } from 'antd';
import { PlusOutlined, DeleteOutlined, PlayCircleOutlined } from '@ant-design/icons';
import { projectApi } from '../../api/projectApi';
import { useProjectStore } from '../../stores/projectStore';
import StatusBadge from '../../components/StatusBadge';
import { formatRelativeTime } from '../../utils/formatters';
import type { CreateProjectRequest } from '../../types/project';

const Dashboard: React.FC = () => {
  const navigate = useNavigate();
  const { projects, setProjects, removeProject, loading, setLoading } = useProjectStore();
  const [modalOpen, setModalOpen] = useState(false);
  const [form] = Form.useForm();

  const fetchProjects = async () => {
    setLoading(true);
    try {
      const data = await projectApi.list();
      setProjects(data);
    } catch {
      message.error('获取项目列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchProjects();
  }, []);

  const handleCreate = async (values: CreateProjectRequest) => {
    try {
      await projectApi.create(values);
      message.success('项目创建成功');
      setModalOpen(false);
      form.resetFields();
      fetchProjects();
    } catch {
      message.error('创建失败');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await projectApi.delete(id);
      removeProject(id);
      message.success('已删除');
    } catch {
      message.error('删除失败');
    }
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>项目总览</h2>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setModalOpen(true)}>
          新建项目
        </Button>
      </div>

      <Spin spinning={loading}>
        {projects.length === 0 ? (
          <Empty description="暂无项目，点击右上角创建" />
        ) : (
          <Row gutter={[16, 16]}>
            {projects.map((project) => (
              <Col xs={24} sm={12} lg={8} xl={6} key={project.id}>
                <Card
                  hoverable
                  onClick={() => navigate(`/projects/${project.id}`)}
                  actions={[
                    <PlayCircleOutlined key="open" onClick={(e) => { e.stopPropagation(); navigate(`/projects/${project.id}`); }} />,
                    <Popconfirm
                      key="delete"
                      title="确定删除此项目？"
                      onConfirm={(e) => { e?.stopPropagation(); handleDelete(project.id); }}
                      onCancel={(e) => e?.stopPropagation()}
                    >
                      <DeleteOutlined onClick={(e) => e.stopPropagation()} />
                    </Popconfirm>,
                  ]}
                >
                  <Card.Meta
                    title={project.name}
                    description={
                      <div>
                        <p style={{ marginBottom: 8, color: '#666', minHeight: 22 }}>
                          {project.description || '无描述'}
                        </p>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                          <StatusBadge type="project" status={project.status} />
                          <span style={{ fontSize: 12, color: '#999' }}>
                            {formatRelativeTime(project.createdAt)}
                          </span>
                        </div>
                      </div>
                    }
                  />
                </Card>
              </Col>
            ))}
          </Row>
        )}
      </Spin>

      <Modal
        title="新建项目"
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => form.submit()}
      >
        <Form form={form} layout="vertical" onFinish={handleCreate}>
          <Form.Item name="name" label="项目名称" rules={[{ required: true, message: '请输入项目名称' }]}>
            <Input placeholder="如：Vlog 第42期" />
          </Form.Item>
          <Form.Item name="description" label="项目描述">
            <Input.TextArea rows={3} placeholder="简要描述项目内容" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
};

export default Dashboard;
