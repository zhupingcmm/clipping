import React from 'react';
import { Checkbox, Tooltip } from 'antd';
import type { SegmentDTO } from '../../types/video';
import { SegmentType } from '../../types/video';
import { formatDuration } from '../../utils/formatters';

interface SegmentBlockProps {
  segment: SegmentDTO;
  onToggle: (id: number, selected: boolean) => void;
}

const TYPE_COLORS: Record<SegmentType, string> = {
  [SegmentType.HIGHLIGHT]: '#52c41a',
  [SegmentType.SCENE]: '#1677ff',
  [SegmentType.FILLER]: '#d9d9d9',
  [SegmentType.SILENCE]: '#f5f5f5',
};

const SegmentBlock: React.FC<SegmentBlockProps> = ({ segment, onToggle }) => {
  const duration = segment.endMs - segment.startMs;

  return (
    <Tooltip title={segment.label || segment.transcript?.slice(0, 60)}>
      <div
        style={{
          display: 'inline-flex',
          alignItems: 'center',
          gap: 6,
          padding: '4px 8px',
          borderLeft: `3px solid ${TYPE_COLORS[segment.segmentType]}`,
          background: segment.selected ? '#e6f4ff' : '#fafafa',
          borderRadius: 4,
          fontSize: 12,
          cursor: 'pointer',
        }}
        onClick={() => onToggle(segment.id, !segment.selected)}
      >
        <Checkbox checked={segment.selected} onClick={(e) => e.stopPropagation()} onChange={(e) => onToggle(segment.id, e.target.checked)} />
        <span>{formatDuration(segment.startMs)}</span>
        <span style={{ color: '#999' }}>-</span>
        <span>{formatDuration(segment.endMs)}</span>
        <span style={{ color: '#999' }}>({formatDuration(duration)})</span>
        {segment.score != null && segment.score > 0 && (
          <span style={{ color: '#fa8c16' }}>{segment.score.toFixed(1)}</span>
        )}
      </div>
    </Tooltip>
  );
};

export default SegmentBlock;
