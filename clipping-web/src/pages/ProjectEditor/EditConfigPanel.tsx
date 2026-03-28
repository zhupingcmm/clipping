import React, { useEffect, useState } from 'react';
import { Card, Select, Switch, Form, Divider, Typography } from 'antd';
import { templateApi } from '../../api/templateApi';
import { bgmApi } from '../../api/bgmApi';
import type { EditingTemplate } from '../../types/template';
import type { BgmTrack } from '../../types/bgm';
import { formatDuration } from '../../utils/formatters';

const { Text } = Typography;

const TRANSITION_OPTIONS = [
  { value: 'fade', label: '淡入淡出' },
  { value: 'slide', label: '滑动' },
  { value: 'wipe', label: '擦除' },
  { value: 'zoom', label: '缩放' },
  { value: 'none', label: '无转场' },
];

interface EditConfigPanelProps {
  projectId: number;
}

const EditConfigPanel: React.FC<EditConfigPanelProps> = ({ projectId: _projectId }) => {
  const [templates, setTemplates] = useState<EditingTemplate[]>([]);
  const [bgmTracks, setBgmTracks] = useState<BgmTrack[]>([]);

  useEffect(() => {
    templateApi.list().then(setTemplates).catch(() => {});
    bgmApi.list().then(setBgmTracks).catch(() => {});
  }, []);

  const templateOptions = templates.map((t) => ({
    value: t.id,
    label: (
      <span>
        {t.name}
        {t.isSystem && (
          <Text type="secondary" style={{ fontSize: 11, marginLeft: 6 }}>
            [系统]
          </Text>
        )}
      </span>
    ),
  }));

  const bgmOptions = bgmTracks.map((b) => ({
    value: b.id,
    label: `${b.name}${b.artist ? ` — ${b.artist}` : ''}${b.durationMs ? ` (${formatDuration(b.durationMs)})` : ''}`,
  }));

  return (
    <Card title="剪辑配置" size="small">
      <Form layout="vertical" size="small">
        <Form.Item label="剪辑模板">
          <Select
            allowClear
            placeholder="选择模板（可选）"
            options={templateOptions}
            style={{ width: '100%' }}
          />
        </Form.Item>

        <Divider style={{ margin: '8px 0' }} />

        <Form.Item label="转场效果">
          <Select options={TRANSITION_OPTIONS} defaultValue="fade" />
        </Form.Item>

        <Form.Item label="字幕">
          <Switch defaultChecked checkedChildren="开启" unCheckedChildren="关闭" />
        </Form.Item>

        <Divider style={{ margin: '8px 0' }} />

        <Form.Item label="背景音乐 (BGM)">
          <Select
            allowClear
            placeholder="选择 BGM（可选）"
            options={bgmOptions}
            style={{ width: '100%' }}
            showSearch
            filterOption={(input, option) =>
              String(option?.label ?? '').toLowerCase().includes(input.toLowerCase())
            }
          />
        </Form.Item>
      </Form>
    </Card>
  );
};

export default EditConfigPanel;
