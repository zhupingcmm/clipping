-- Align bgm_track table with updated BgmTrack entity

ALTER TABLE bgm_track
    ADD COLUMN file_path      VARCHAR(1000) NOT NULL DEFAULT '' AFTER artist,
    ADD COLUMN duration_ms    BIGINT                            AFTER file_path,
    ADD COLUMN tempo_bpm      INT                               AFTER mood,
    ADD COLUMN is_royalty_free BOOLEAN                          AFTER tempo_bpm,
    ADD COLUMN tags           JSON                              AFTER is_royalty_free;
