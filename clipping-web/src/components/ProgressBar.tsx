import React from 'react';
import { Progress } from 'antd';

interface ProgressBarProps {
  percent: number;
  status?: 'active' | 'success' | 'exception' | 'normal';
}

const ProgressBar: React.FC<ProgressBarProps> = ({ percent, status = 'active' }) => {
  const computedStatus = percent >= 100 ? 'success' : status;
  return <Progress percent={percent} status={computedStatus} size="small" />;
};

export default ProgressBar;
