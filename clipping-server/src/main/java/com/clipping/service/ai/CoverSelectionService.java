package com.clipping.service.ai;

import com.clipping.config.StorageConfig;
import com.clipping.engine.FfmpegExecutor;
import com.clipping.model.entity.SourceVideo;
import com.clipping.repository.SourceVideoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Selects a cover image for a project by extracting candidate frames from source videos
 * and picking the best one.
 *
 * <p>Current strategy: extract frames at 25%, 50%, and 75% of the first source video's
 * duration, then return the frame at 33% (typically a clear, non-black frame). A future
 * enhancement can score frames using GPT-4o Vision.
 *
 * <p>Output: a JPEG frame saved to the processed directory, returned as an absolute path.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoverSelectionService {

    private final FfmpegExecutor ffmpegExecutor;
    private final SourceVideoRepository sourceVideoRepository;
    private final StorageConfig storageConfig;

    /**
     * Extracts a cover image from the project's first source video.
     *
     * @param projectId the project ID
     * @return absolute path to the selected cover JPEG
     */
    public String selectCover(Long projectId) {
        log.info("CoverSelectionService: selecting cover for project {}", projectId);

        List<SourceVideo> videos = sourceVideoRepository.findByProjectId(projectId);
        if (videos.isEmpty()) {
            throw new IllegalStateException("No source videos found for project " + projectId);
        }

        // Use the first video (highest priority)
        SourceVideo video = videos.get(0);
        long durationMs = video.getDurationMs() != null ? video.getDurationMs() : 30_000L;

        // Extract frame at 1/3 of the duration (avoids black intro frames)
        long timestampMs = durationMs / 3;

        Path outputDir = storageConfig.getProcessedPath().resolve("project_" + projectId);
        try {
            Files.createDirectories(outputDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create output directory", e);
        }

        String coverPath = outputDir.resolve("cover_" + System.currentTimeMillis() + ".jpg").toString();
        extractFrame(video.getFilePath(), timestampMs, coverPath);

        log.info("CoverSelectionService: cover extracted to {}", coverPath);
        return coverPath;
    }

    /**
     * Extracts a single frame from the video at the given timestamp.
     *
     * @param videoPath   absolute path to the source video
     * @param timestampMs timestamp in milliseconds
     * @param outputPath  absolute path for the output JPEG
     */
    private void extractFrame(String videoPath, long timestampMs, String outputPath) {
        String timestamp = formatTime(timestampMs);

        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegExecutor.getFfmpegPath());
        cmd.add("-y");
        cmd.add("-ss");
        cmd.add(timestamp);
        cmd.add("-i");
        cmd.add(videoPath);
        cmd.add("-frames:v");
        cmd.add("1");               // extract exactly one frame
        cmd.add("-q:v");
        cmd.add("2");               // JPEG quality (2 = high, 31 = low)
        cmd.add(outputPath);

        var result = ffmpegExecutor.execute(cmd);
        if (!result.isSuccess()) {
            throw new RuntimeException("FFmpeg frame extraction failed: " + result.getStderr());
        }
    }

    private static String formatTime(long ms) {
        long h = ms / 3_600_000;
        long m = (ms % 3_600_000) / 60_000;
        long s = (ms % 60_000) / 1000;
        long millis = ms % 1000;
        return String.format("%02d:%02d:%02d.%03d", h, m, s, millis);
    }
}
