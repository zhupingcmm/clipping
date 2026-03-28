import React from 'react';
import { Tag } from 'antd';
import { STATUS_COLORS } from '../utils/constants';
import {
  PROJECT_STATUS_LABELS,
  TASK_STATUS_LABELS,
  UPLOAD_STATUS_LABELS,
} from '../utils/constants';
import { ProjectStatus } from '../types/project';
import { TaskStatus } from '../types/task';
import { UploadStatus, AccountStatus } from '../types/platform';

const ACCOUNT_STATUS_LABELS: Record<AccountStatus, string> = {
  [AccountStatus.ACTIVE]: '正常',
  [AccountStatus.EXPIRED]: '已过期',
  [AccountStatus.NEEDS_REAUTH]: '需重新授权',
  [AccountStatus.BANNED]: '已封禁',
};

interface StatusBadgeProps {
  status: string;
  type?: 'project' | 'task' | 'upload' | 'account';
}

function resolveLabel(status: string, type?: StatusBadgeProps['type']): string {
  if (type === 'project' && status in ProjectStatus) {
    return PROJECT_STATUS_LABELS[status as ProjectStatus] ?? status;
  }
  if (type === 'task' && status in TaskStatus) {
    return TASK_STATUS_LABELS[status as TaskStatus] ?? status;
  }
  if (type === 'upload' && status in UploadStatus) {
    return UPLOAD_STATUS_LABELS[status as UploadStatus] ?? status;
  }
  if (type === 'account' && status in AccountStatus) {
    return ACCOUNT_STATUS_LABELS[status as AccountStatus] ?? status;
  }

  // Auto-detect from all label maps when type is not specified
  if (status in ProjectStatus) return PROJECT_STATUS_LABELS[status as ProjectStatus] ?? status;
  if (status in TaskStatus) return TASK_STATUS_LABELS[status as TaskStatus] ?? status;
  if (status in UploadStatus) return UPLOAD_STATUS_LABELS[status as UploadStatus] ?? status;
  if (status in AccountStatus) return ACCOUNT_STATUS_LABELS[status as AccountStatus] ?? status;
  return status;
}

const StatusBadge: React.FC<StatusBadgeProps> = ({ status, type }) => {
  const color = STATUS_COLORS[status] ?? 'default';
  const label = resolveLabel(status, type);
  return <Tag color={color}>{label}</Tag>;
};

export default StatusBadge;
