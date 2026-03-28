-- Legacy columns that are NOT NULL but no longer mapped by entities.
-- Add DEFAULT '' so MySQL doesn't reject inserts that omit them.

ALTER TABLE source_video  MODIFY COLUMN stored_path VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE output_video  MODIFY COLUMN stored_path VARCHAR(1000) NOT NULL DEFAULT '';
ALTER TABLE bgm_track     MODIFY COLUMN stored_path VARCHAR(1000) NOT NULL DEFAULT '';
