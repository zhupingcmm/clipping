import React from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Layout, Menu } from 'antd';
import {
  HomeOutlined,
  ScissorOutlined,
  CloudUploadOutlined,
  LinkOutlined,
  DashboardOutlined,
  AppstoreOutlined,
  CustomerServiceOutlined,
} from '@ant-design/icons';
import { useUiStore } from '../../stores/uiStore';

const { Sider } = Layout;

const menuItems = [
  { key: '/', icon: <HomeOutlined />, label: '项目总览' },
  { key: '/uploads', icon: <CloudUploadOutlined />, label: '上传管理' },
  { key: '/settings/platforms', icon: <LinkOutlined />, label: '平台账号' },
  { key: '/tasks', icon: <DashboardOutlined />, label: '任务监控' },
  { key: '/templates', icon: <AppstoreOutlined />, label: '剪辑模板' },
  { key: '/bgm', icon: <CustomerServiceOutlined />, label: 'BGM 音乐库' },
];

const Sidebar: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const collapsed = useUiStore((s) => s.sidebarCollapsed);

  const selectedKey = menuItems.find((item) => location.pathname === item.key)?.key || '/';

  return (
    <Sider collapsible collapsed={collapsed} trigger={null} width={200}>
      <div
        style={{
          height: 48,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          color: '#fff',
          fontSize: collapsed ? 16 : 18,
          fontWeight: 700,
          margin: '8px 0',
        }}
      >
        <ScissorOutlined style={{ marginRight: collapsed ? 0 : 8 }} />
        {!collapsed && 'Clipping'}
      </div>
      <Menu
        theme="dark"
        mode="inline"
        selectedKeys={[selectedKey]}
        items={menuItems}
        onClick={({ key }) => navigate(key)}
      />
    </Sider>
  );
};

export default Sidebar;
