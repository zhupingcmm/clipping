package com.clipping.service.ai;

import com.clipping.client.OpenAiClient;
import com.clipping.config.StorageConfig;
import com.clipping.engine.FfmpegExecutor;
import com.clipping.model.entity.SourceVideo;
import com.clipping.model.enums.VideoStatus;
import com.clipping.repository.SourceVideoRepository;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Transcribes a source video using the OpenAI Whisper API.
 *
 * <p>Pipeline:
 * <ol>
 *   <li>Extract audio from the video to a temporary MP3 file via FFmpeg.</li>
 *   <li>Upload the audio file to the Whisper API and receive a verbose JSON response.</li>
 *   <li>Parse the response to extract the plain transcript text and generate SRT content.</li>
 *   <li>Save both transcript and SRT to the {@link SourceVideo} record in the database.</li>
 * </ol>
 *
 * <p>Requires {@code OPENAI_API_KEY} to be set. Throws {@link IllegalStateException} if missing.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TranscriptionService {

    private final OpenAiClient openAiClient;
    private final FfmpegExecutor ffmpegExecutor;
    private final SourceVideoRepository sourceVideoRepository;
    private final StorageConfig storageConfig;

    /**
     * Transcribes the source video identified by {@code videoId} and persists the result.
     *
     * @param videoId ID of the SourceVideo to transcribe
     * @return plain transcript text
     */
    @Transactional
    public String transcribe(Long videoId) {
        log.info("[Transcription] ===== START videoId={} =====", videoId);
        long totalStart = System.currentTimeMillis();

        SourceVideo video = sourceVideoRepository.findById(videoId)
                .orElseThrow(() -> new IllegalArgumentException("SourceVideo not found: " + videoId));
        log.info("[Transcription] 视频文件: {}, 时长: {} ms", video.getFilePath(), video.getDurationMs());

        // Extract audio to a temp MP3 file
        Path audioFile = storageConfig.getTempPath()
                .resolve("audio_" + videoId + "_" + System.currentTimeMillis() + ".mp3");
        log.info("[Transcription] Step 1/4 提取音频 -> {}", audioFile);
        long audioStart = System.currentTimeMillis();
        extractAudio(video.getFilePath(), audioFile.toString());
        long audioSizeBytes = audioFile.toFile().length();
        log.info("[Transcription] Step 1/4 音频提取完成, 耗时: {} ms, 文件大小: {} KB",
                System.currentTimeMillis() - audioStart, audioSizeBytes / 1024);

        try {
            // Call Whisper API
            log.info("[Transcription] Step 2/4 调用 Whisper API, 文件: {}, 大小: {} KB",
                    audioFile.getFileName(), audioSizeBytes / 1024);
            long whisperStart = System.currentTimeMillis();
            String whisperJson = openAiClient.transcribeAudio(audioFile.toFile());
            log.info("[Transcription] Step 2/4 Whisper API 返回, 耗时: {} ms, 响应长度: {} chars",
                    System.currentTimeMillis() - whisperStart, whisperJson.length());

            // Parse response
            log.info("[Transcription] Step 3/4 解析 Whisper 响应");
            JsonObject response = JsonParser.parseString(whisperJson).getAsJsonObject();
            String transcript = response.get("text").getAsString().trim();
            JsonArray segments = response.getAsJsonArray("segments");
            int segmentCount = segments != null ? segments.size() : 0;
            log.info("[Transcription] Step 3/4 解析完成, 转录文本: {} chars, 时间戳分段: {} 条",
                    transcript.length(), segmentCount);
            log.debug("[Transcription] 转录内容预览: {}...",
                    transcript.length() > 100 ? transcript.substring(0, 100) : transcript);

            log.info("[Transcription] Step 4/4 生成 SRT 字幕并持久化");
            String srtContent = buildSrt(segments);
            int srtLines = srtContent.isEmpty() ? 0 : srtContent.split("\n\n").length;

            // Persist to DB
            video.setTranscript(transcript);
            video.setTranscriptSrt(srtContent);
            sourceVideoRepository.save(video);
            log.info("[Transcription] Step 4/4 SRT 已保存, 共 {} 条字幕", srtLines);

            log.info("[Transcription] ===== DONE videoId={}, 总耗时: {} ms =====",
                    videoId, System.currentTimeMillis() - totalStart);
            return transcript;

        } catch (IOException e) {
            log.error("[Transcription] ===== FAILED videoId={}, 耗时: {} ms, 错误: {} =====",
                    videoId, System.currentTimeMillis() - totalStart, e.getMessage(), e);
            throw new RuntimeException("Transcription failed: " + e.getMessage(), e);
        } finally {
            try {
                Files.deleteIfExists(audioFile);
                log.debug("[Transcription] 临时音频文件已清理: {}", audioFile);
            } catch (IOException ignored) {
            }
        }
    }

    /**
     * Extracts the audio track from a video file and saves it as MP3.
     */
    private void extractAudio(String videoPath, String audioOutputPath) {
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegExecutor.getFfmpegPath());
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(videoPath);
        cmd.add("-vn");           // no video
        cmd.add("-acodec");
        cmd.add("libmp3lame");
        cmd.add("-q:a");
        cmd.add("2");             // VBR quality ~190 kbps
        cmd.add(audioOutputPath);

        log.debug("[Transcription] FFmpeg 命令: {}", String.join(" ", cmd));
        var result = ffmpegExecutor.execute(cmd);
        if (!result.isSuccess()) {
            log.error("[Transcription] FFmpeg 音频提取失败, stderr:\n{}", result.getStderr());
            throw new RuntimeException("FFmpeg audio extraction failed: " + result.getStderr());
        }
        log.debug("[Transcription] FFmpeg 音频提取 stdout: {}", result.getStderr());
    }

    /**
     * Converts Whisper verbose_json {@code segments} array into SRT subtitle format.
     *
     * @param segments the "segments" array from the Whisper verbose_json response
     * @return SRT-formatted string
     */
    private String buildSrt(JsonArray segments) {
        if (segments == null || segments.isEmpty()) {
            return "";
        }

        StringBuilder srt = new StringBuilder();
        int index = 1;
        for (JsonElement elem : segments) {
            JsonObject seg = elem.getAsJsonObject();
            double start = seg.get("start").getAsDouble();
            double end = seg.get("end").getAsDouble();
            String text = seg.get("text").getAsString().trim();

            if (text.isEmpty()) continue;

            srt.append(index++).append("\n");
            srt.append(formatSrtTime(start)).append(" --> ").append(formatSrtTime(end)).append("\n");
            srt.append(text).append("\n\n");
        }
        return srt.toString();
    }

    /** Formats a seconds value as SRT timestamp: {@code HH:MM:SS,mmm}. */
    private static String formatSrtTime(double seconds) {
        long totalMs = (long) (seconds * 1000);
        long h = totalMs / 3_600_000;
        long m = (totalMs % 3_600_000) / 60_000;
        long s = (totalMs % 60_000) / 1000;
        long ms = totalMs % 1000;
        return String.format("%02d:%02d:%02d,%03d", h, m, s, ms);
    }
}
