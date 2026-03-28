import React from 'react';
import { Tag } from 'antd';
import { Platform } from '../types/platform';
import { PLATFORM_LABELS, PLATFORM_COLORS } from '../utils/constants';

interface PlatformIconProps {
  platform: Platform;
}

const PlatformIcon: React.FC<PlatformIconProps> = ({ platform }) => {
  return <Tag color={PLATFORM_COLORS[platform]}>{PLATFORM_LABELS[platform]}</Tag>;
};

export default PlatformIcon;
