-- =====================================================
-- Clipping - Initial Database Schema (MySQL)
-- =====================================================

-- app_user
CREATE TABLE app_user (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    email           VARCHAR(100),
    nickname        VARCHAR(50),
    avatar_url      VARCHAR(500),
    role            VARCHAR(20)  NOT NULL DEFAULT 'USER',
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_app_user_username ON app_user(username);
CREATE INDEX idx_app_user_email ON app_user(email);

-- project
CREATE TABLE project (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    name            VARCHAR(200) NOT NULL,
    description     TEXT,
    status          VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_project_user FOREIGN KEY (user_id) REFERENCES app_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_project_user_id ON project(user_id);
CREATE INDEX idx_project_status ON project(status);

-- source_video
CREATE TABLE source_video (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id      BIGINT        NOT NULL,
    original_name   VARCHAR(500)  NOT NULL,
    stored_path     VARCHAR(1000) NOT NULL,
    file_size       BIGINT        NOT NULL,
    duration        DOUBLE,
    width           INT,
    height          INT,
    fps             DOUBLE,
    codec           VARCHAR(50),
    format          VARCHAR(20),
    thumbnail_path  VARCHAR(1000),
    transcript      TEXT,
    transcript_segments JSON,
    status          VARCHAR(30)   NOT NULL DEFAULT 'UPLOADED',
    error_message   TEXT,
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_source_video_project FOREIGN KEY (project_id) REFERENCES project(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_source_video_project_id ON source_video(project_id);
CREATE INDEX idx_source_video_status ON source_video(status);

-- video_segment
CREATE TABLE video_segment (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    source_video_id BIGINT           NOT NULL,
    project_id      BIGINT           NOT NULL,
    start_time      DOUBLE           NOT NULL,
    end_time        DOUBLE           NOT NULL,
    duration        DOUBLE           NOT NULL,
    label           VARCHAR(200),
    transcript      TEXT,
    score           DOUBLE,
    tags            JSON,
    sort_order      INT              NOT NULL DEFAULT 0,
    selected        BOOLEAN          NOT NULL DEFAULT FALSE,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_video_segment_source_video FOREIGN KEY (source_video_id) REFERENCES source_video(id),
    CONSTRAINT fk_video_segment_project FOREIGN KEY (project_id) REFERENCES project(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_video_segment_source_video_id ON video_segment(source_video_id);
CREATE INDEX idx_video_segment_project_id ON video_segment(project_id);
CREATE INDEX idx_video_segment_selected ON video_segment(selected);

-- processing_task
CREATE TABLE processing_task (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id      BIGINT       NOT NULL,
    source_video_id BIGINT,
    task_type       VARCHAR(50)  NOT NULL,
    status          VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    progress        INT          NOT NULL DEFAULT 0,
    parameters      JSON,
    result          JSON,
    error_message   TEXT,
    started_at      DATETIME,
    completed_at    DATETIME,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_processing_task_project FOREIGN KEY (project_id) REFERENCES project(id),
    CONSTRAINT fk_processing_task_source_video FOREIGN KEY (source_video_id) REFERENCES source_video(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_processing_task_project_id ON processing_task(project_id);
CREATE INDEX idx_processing_task_source_video_id ON processing_task(source_video_id);
CREATE INDEX idx_processing_task_status ON processing_task(status);
CREATE INDEX idx_processing_task_task_type ON processing_task(task_type);

-- output_video
CREATE TABLE output_video (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id      BIGINT        NOT NULL,
    title           VARCHAR(500)  NOT NULL,
    description     TEXT,
    stored_path     VARCHAR(1000) NOT NULL,
    file_size       BIGINT,
    duration        DOUBLE,
    width           INT,
    height          INT,
    format          VARCHAR(20),
    thumbnail_path  VARCHAR(1000),
    template_id     BIGINT,
    render_params   JSON,
    status          VARCHAR(30)   NOT NULL DEFAULT 'RENDERING',
    error_message   TEXT,
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_output_video_project FOREIGN KEY (project_id) REFERENCES project(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_output_video_project_id ON output_video(project_id);
CREATE INDEX idx_output_video_status ON output_video(status);

-- platform_account
CREATE TABLE platform_account (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    platform        VARCHAR(30)  NOT NULL,
    account_name    VARCHAR(200) NOT NULL,
    account_id      VARCHAR(200),
    credentials     JSON,
    status          VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
    last_login_at   DATETIME,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_platform_account_user FOREIGN KEY (user_id) REFERENCES app_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_platform_account_user_id ON platform_account(user_id);
CREATE INDEX idx_platform_account_platform ON platform_account(platform);
CREATE UNIQUE INDEX idx_platform_account_user_platform ON platform_account(user_id, platform, account_id);

-- upload_record
CREATE TABLE upload_record (
    id                  BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    output_video_id     BIGINT       NOT NULL,
    platform_account_id BIGINT       NOT NULL,
    platform            VARCHAR(30)  NOT NULL,
    title               VARCHAR(500),
    description         TEXT,
    tags                JSON,
    platform_video_id   VARCHAR(200),
    platform_url        VARCHAR(1000),
    status              VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    error_message       TEXT,
    scheduled_at        DATETIME,
    published_at        DATETIME,
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_upload_record_output_video FOREIGN KEY (output_video_id) REFERENCES output_video(id),
    CONSTRAINT fk_upload_record_platform_account FOREIGN KEY (platform_account_id) REFERENCES platform_account(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_upload_record_output_video_id ON upload_record(output_video_id);
CREATE INDEX idx_upload_record_platform_account_id ON upload_record(platform_account_id);
CREATE INDEX idx_upload_record_status ON upload_record(status);

-- editing_template
CREATE TABLE editing_template (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    description     TEXT,
    category        VARCHAR(50),
    thumbnail_url   VARCHAR(500),
    config          JSON         NOT NULL,
    is_system       BOOLEAN      NOT NULL DEFAULT FALSE,
    user_id         BIGINT,
    usage_count     INT          NOT NULL DEFAULT 0,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_editing_template_user FOREIGN KEY (user_id) REFERENCES app_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_editing_template_category ON editing_template(category);
CREATE INDEX idx_editing_template_is_system ON editing_template(is_system);
CREATE INDEX idx_editing_template_user_id ON editing_template(user_id);

-- bgm_track
CREATE TABLE bgm_track (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(200)  NOT NULL,
    artist          VARCHAR(200),
    stored_path     VARCHAR(1000) NOT NULL,
    duration        DOUBLE,
    file_size       BIGINT,
    genre           VARCHAR(50),
    mood            VARCHAR(50),
    bpm             INT,
    is_system       BOOLEAN       NOT NULL DEFAULT FALSE,
    user_id         BIGINT,
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bgm_track_user FOREIGN KEY (user_id) REFERENCES app_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_bgm_track_genre ON bgm_track(genre);
CREATE INDEX idx_bgm_track_mood ON bgm_track(mood);
CREATE INDEX idx_bgm_track_is_system ON bgm_track(is_system);
CREATE INDEX idx_bgm_track_user_id ON bgm_track(user_id);

-- =====================================================
-- Default Data
-- =====================================================

-- Default admin user (password: admin123, BCrypt hash)
INSERT INTO app_user (username, password_hash, email, nickname, role, enabled)
VALUES ('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'admin@clipping.local', 'Administrator', 'ADMIN', TRUE);

-- System editing templates
INSERT INTO editing_template (name, description, category, config, is_system)
VALUES (
    'Vlog',
    'Standard vlog editing template with intro, content sections, and outro',
    'VLOG',
    '{"aspectRatio": "16:9", "resolution": {"width": 1920, "height": 1080}, "transitions": ["fade", "dissolve"], "textStyle": {"font": "NotoSansSC", "titleSize": 48, "subtitleSize": 24}, "sections": ["intro", "content", "outro"], "defaultBgm": true}',
    TRUE
);

INSERT INTO editing_template (name, description, category, config, is_system)
VALUES (
    'Product Review',
    'Product review template with product showcase, comparison, and verdict sections',
    'REVIEW',
    '{"aspectRatio": "16:9", "resolution": {"width": 1920, "height": 1080}, "transitions": ["cut", "slide"], "textStyle": {"font": "NotoSansSC", "titleSize": 52, "subtitleSize": 28}, "sections": ["intro", "overview", "detail", "comparison", "verdict"], "overlays": ["rating", "priceTag"], "defaultBgm": true}',
    TRUE
);

INSERT INTO editing_template (name, description, category, config, is_system)
VALUES (
    'Gaming',
    'Gaming highlight template with kill feeds, commentary overlay, and highlight markers',
    'GAMING',
    '{"aspectRatio": "16:9", "resolution": {"width": 1920, "height": 1080}, "transitions": ["glitch", "zoom"], "textStyle": {"font": "NotoSansSC", "titleSize": 56, "subtitleSize": 26}, "sections": ["intro", "highlights", "outro"], "overlays": ["killFeed", "commentary", "webcam"], "speed": {"highlights": 1.0, "filler": 2.0}, "defaultBgm": true}',
    TRUE
);
