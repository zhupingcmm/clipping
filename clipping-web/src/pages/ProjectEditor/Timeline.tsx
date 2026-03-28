import React from 'react';
import { Empty, Tooltip, Tag } from 'antd';
import type { SegmentDTO } from '../../types/video';
import { SegmentType } from '../../types/video';
import { formatDuration } from '../../utils/formatters';

interface TimelineProps {
  segments: SegmentDTO[];
  totalDurationMs: number;
  onToggleSelect: (id: number, selected: boolean) => void;
}

const SEGMENT_TYPE_COLORS: Record<SegmentType, string> = {
  [SegmentType.HIGHLIGHT]: '#52c41a',
  [SegmentType.SCENE]: '#1677ff',
  [SegmentType.FILLER]: '#bfbfbf',
  [SegmentType.SILENCE]: '#ff4d4f',
};

const SEGMENT_TYPE_LABELS: Record<SegmentType, string> = {
  [SegmentType.HIGHLIGHT]: '高光',
  [SegmentType.SCENE]: '场景',
  [SegmentType.FILLER]: '填充',
  [SegmentType.SILENCE]: '静音',
};

const Timeline: React.FC<TimelineProps> = ({ segments, totalDurationMs, onToggleSelect }) => {
  if (segments.length === 0) {
    return <Empty description="暂无片段，请先执行 AI 分析" image={Empty.PRESENTED_IMAGE_SIMPLE} />;
  }

  const effectiveDuration = totalDurationMs > 0
    ? totalDurationMs
    : Math.max(...segments.map((s) => s.endMs), 1);

  const selectedCount = segments.filter((s) => s.selected).length;

  return (
    <div>
      {/* Legend + summary */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 8, flexWrap: 'wrap' }}>
        <span style={{ fontSize: 13, color: '#666' }}>
          共 {segments.length} 个片段 · 已选 {selectedCount} 个
        </span>
        {Object.values(SegmentType).map((t) => (
          <Tag key={t} color={SEGMENT_TYPE_COLORS[t]} style={{ marginRight: 0 }}>
            {SEGMENT_TYPE_LABELS[t]}
          </Tag>
        ))}
      </div>

      {/* Proportional visual bar */}
      <div
        style={{
          position: 'relative',
          height: 40,
          background: '#f0f0f0',
          borderRadius: 4,
          overflow: 'hidden',
          marginBottom: 12,
        }}
      >
        {segments.map((seg) => {
          const left = (seg.startMs / effectiveDuration) * 100;
          const width = Math.max(((seg.endMs - seg.startMs) / effectiveDuration) * 100, 0.3);
          const color = SEGMENT_TYPE_COLORS[seg.segmentType];

          return (
            <Tooltip
              key={seg.id}
              title={`${SEGMENT_TYPE_LABELS[seg.segmentType]} | ${formatDuration(seg.startMs)} – ${formatDuration(seg.endMs)}${seg.label ? ` | ${seg.label}` : ''}`}
            >
              <div
                onClick={() => onToggleSelect(seg.id, !seg.selected)}
                style={{
                  position: 'absolute',
                  left: `${left}%`,
                  width: `${width}%`,
                  height: '100%',
                  background: color,
                  opacity: seg.selected ? 1 : 0.3,
                  cursor: 'pointer',
                  borderRight: '1px solid rgba(255,255,255,0.3)',
                  transition: 'opacity 0.2s',
                }}
              />
            </Tooltip>
          );
        })}
      </div>

      {/* Time ruler */}
      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11, color: '#999', marginBottom: 8 }}>
        <span>0:00</span>
        <span>{formatDuration(effectiveDuration / 2)}</span>
        <span>{formatDuration(effectiveDuration)}</span>
      </div>

      {/* Segment list */}
      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
        {segments.map((seg) => {
          const color = SEGMENT_TYPE_COLORS[seg.segmentType];
          return (
            <Tooltip
              key={seg.id}
              title={seg.transcript?.slice(0, 80) ?? seg.label ?? SEGMENT_TYPE_LABELS[seg.segmentType]}
            >
              <div
                onClick={() => onToggleSelect(seg.id, !seg.selected)}
                style={{
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: 4,
                  padding: '2px 8px',
                  borderLeft: `3px solid ${color}`,
                  background: seg.selected ? '#e6f4ff' : '#fafafa',
                  border: `1px solid ${seg.selected ? '#91caff' : '#d9d9d9'}`,
                  borderRadius: 4,
                  fontSize: 12,
                  cursor: 'pointer',
                  userSelect: 'none',
                }}
              >
                <span style={{ color }}>{SEGMENT_TYPE_LABELS[seg.segmentType]}</span>
                <span style={{ color: '#555' }}>{formatDuration(seg.startMs)}</span>
                <span style={{ color: '#bbb' }}>–</span>
                <span style={{ color: '#555' }}>{formatDuration(seg.endMs)}</span>
                {seg.score != null && seg.score > 0 && (
                  <span style={{ color: '#fa8c16', marginLeft: 2 }}>{seg.score.toFixed(1)}</span>
                )}
              </div>
            </Tooltip>
          );
        })}
      </div>
    </div>
  );
};

export default Timeline;
