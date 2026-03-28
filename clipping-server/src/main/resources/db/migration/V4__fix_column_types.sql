-- Fix column type mismatches between DB (DOUBLE) and entities (BigDecimal → DECIMAL)

ALTER TABLE source_video
    MODIFY COLUMN fps DECIMAL(38, 2);

ALTER TABLE video_segment
    MODIFY COLUMN score DECIMAL(38, 2);
