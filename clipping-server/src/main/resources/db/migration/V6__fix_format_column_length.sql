-- ffprobe 返回的 format_name 可能包含多个格式，如 "mov,mp4,m4a,3gp,3g2,mj2"，超出原有 VARCHAR(20) 限制
ALTER TABLE source_video MODIFY COLUMN format VARCHAR(100);
ALTER TABLE output_video MODIFY COLUMN format VARCHAR(100);
