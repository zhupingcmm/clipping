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
        log.info("TranscriptionService: transcribing video {}", videoId);

        SourceVideo video = sourceVideoRepository.findById(videoId)
                .orElseThrow(() -> new IllegalArgumentException("SourceVideo not found: " + videoId));

        // Extract audio to a temp MP3 file
        Path audioFile = storageConfig.getTempPath()
                .resolve("audio_" + videoId + "_" + System.currentTimeMillis() + ".mp3");
        extractAudio(video.getFilePath(), audioFile.toString());

        try {
            // Call Whisper API
            String whisperJson = openAiClient.transcribeAudio(audioFile.toFile());

            // Parse response
            JsonObject response = JsonParser.parseString(whisperJson).getAsJsonObject();
            String transcript = response.get("text").getAsString().trim();
            String srtContent = buildSrt(response.getAsJsonArray("segments"));

            // Persist to DB
            video.setTranscript(transcript);
            video.setTranscriptSrt(srtContent);
            sourceVideoRepository.save(video);

            log.info("TranscriptionService: completed transcription for video {}, {} chars", videoId, transcript.length());
            return transcript;

        } catch (IOException e) {
            log.error("TranscriptionService: Whisper API call failed for video {}", videoId, e);
            throw new RuntimeException("Transcription failed: " + e.getMessage(), e);
        } finally {
            try {
                Files.deleteIfExists(audioFile);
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

        var result = ffmpegExecutor.execute(cmd);
        if (!result.isSuccess()) {
            throw new RuntimeException("FFmpeg audio extraction failed: " + result.getStderr());
        }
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
