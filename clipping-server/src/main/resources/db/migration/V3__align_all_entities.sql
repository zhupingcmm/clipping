-- Align all tables with their refactored entities

-- project: add template_id, config
ALTER TABLE project
    ADD COLUMN template_id BIGINT AFTER status,
    ADD COLUMN config      JSON   AFTER template_id;

-- source_video: add file_path, duration_ms, metadata, transcript_srt
ALTER TABLE source_video
    ADD COLUMN file_path       VARCHAR(1000) NOT NULL DEFAULT '' AFTER original_name,
    ADD COLUMN duration_ms     BIGINT                            AFTER file_size,
    ADD COLUMN metadata        JSON                              AFTER format,
    ADD COLUMN transcript_srt  TEXT                              AFTER transcript;

-- video_segment: add start_ms, end_ms, segment_type
ALTER TABLE video_segment
    ADD COLUMN start_ms     BIGINT      NOT NULL DEFAULT 0          AFTER source_video_id,
    ADD COLUMN end_ms       BIGINT      NOT NULL DEFAULT 0          AFTER start_ms,
    ADD COLUMN segment_type VARCHAR(50) NOT NULL DEFAULT 'HIGHLIGHT' AFTER end_ms;

-- processing_task: add priority, input_params, output_result, retry_count, max_retries
ALTER TABLE processing_task
    ADD COLUMN priority      INT  NOT NULL DEFAULT 0 AFTER task_type,
    ADD COLUMN input_params  JSON                    AFTER progress,
    ADD COLUMN output_result JSON                    AFTER input_params,
    ADD COLUMN retry_count   INT  NOT NULL DEFAULT 0 AFTER output_result,
    ADD COLUMN max_retries   INT  NOT NULL DEFAULT 3 AFTER retry_count;

-- output_video: add platform, file_path, duration_ms, tags, cover_path, subtitle_path, bgm_id
ALTER TABLE output_video
    ADD COLUMN platform      VARCHAR(50)   AFTER project_id,
    ADD COLUMN file_path     VARCHAR(1000) NOT NULL DEFAULT '' AFTER platform,
    ADD COLUMN duration_ms   BIGINT                           AFTER file_size,
    ADD COLUMN tags          JSON                             AFTER description,
    ADD COLUMN cover_path    VARCHAR(1000)                    AFTER tags,
    ADD COLUMN subtitle_path VARCHAR(1000)                    AFTER cover_path,
    ADD COLUMN bgm_id        BIGINT                           AFTER subtitle_path;

-- platform_account: add auth_type, access_token, refresh_token, token_expires_at, session_data, avatar_url
ALTER TABLE platform_account
    ADD COLUMN auth_type       VARCHAR(50) NOT NULL DEFAULT 'COOKIE' AFTER account_id,
    ADD COLUMN access_token    TEXT                                   AFTER auth_type,
    ADD COLUMN refresh_token   TEXT                                   AFTER access_token,
    ADD COLUMN token_expires_at DATETIME                              AFTER refresh_token,
    ADD COLUMN session_data    TEXT                                   AFTER token_expires_at,
    ADD COLUMN avatar_url      VARCHAR(500)                           AFTER session_data;

-- upload_record: add project_id, uploaded_at, retry_count
ALTER TABLE upload_record
    ADD COLUMN project_id   BIGINT NOT NULL DEFAULT 0 AFTER id,
    ADD COLUMN uploaded_at  DATETIME                  AFTER published_at,
    ADD COLUMN retry_count  INT    NOT NULL DEFAULT 0 AFTER uploaded_at;
