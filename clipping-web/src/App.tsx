import React from 'react';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { ConfigProvider } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import AppLayout from './components/Layout/AppLayout';
import Dashboard from './pages/Dashboard';
import ProjectEditor from './pages/ProjectEditor';
import UploadManagement from './pages/UploadManagement';
import PlatformAccounts from './pages/PlatformAccounts';
import TaskMonitor from './pages/TaskMonitor';
import Templates from './pages/Templates';
import BgmLibrary from './pages/BgmLibrary';

const App: React.FC = () => {
  return (
    <ConfigProvider locale={zhCN}>
      <BrowserRouter>
        <Routes>
          <Route element={<AppLayout />}>
            <Route path="/" element={<Dashboard />} />
            <Route path="/projects/:id" element={<ProjectEditor />} />
            <Route path="/uploads" element={<UploadManagement />} />
            <Route path="/settings/platforms" element={<PlatformAccounts />} />
            <Route path="/tasks" element={<TaskMonitor />} />
            <Route path="/templates" element={<Templates />} />
            <Route path="/bgm" element={<BgmLibrary />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </ConfigProvider>
  );
};

export default App;
