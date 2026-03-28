package com.clipping.service.video;

import com.clipping.config.StorageConfig;
import com.clipping.engine.FfmpegExecutor;
import com.clipping.model.entity.SourceVideo;
import com.clipping.model.entity.VideoSegment;
import com.clipping.repository.SourceVideoRepository;
import com.clipping.repository.VideoSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Clips selected video segments from source files and concatenates them into a single output file.
 *
 * <p>Pipeline:
 * <ol>
 *   <li>Load segments and their source video file paths from the database.</li>
 *   <li>For each segment, extract the time range with FFmpeg (input-side seeking for speed).</li>
 *   <li>Concatenate all clips via the FFmpeg concat demuxer (stream copy, no re-encode).</li>
 *   <li>Write the merged output to the processed directory.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClippingService {

    private final FfmpegExecutor ffmpegExecutor;
    private final VideoSegmentRepository segmentRepository;
    private final SourceVideoRepository sourceVideoRepository;
    private final StorageConfig storageConfig;

    /**
     * Clips the given segments and concatenates them into a single MP4 file.
     *
     * @param projectId  the owning project
     * @param segmentIds ordered list of segment IDs to include
     * @return absolute path to the merged output MP4
     */
    public String clipSegments(Long projectId, List<Long> segmentIds) {
        log.info("ClippingService: clipping {} segments for project {}", segmentIds.size(), projectId);

        List<VideoSegment> segments = segmentRepository.findAllById(segmentIds);
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("No segments found for ids: " + segmentIds);
        }

        // Preserve the caller-specified order
        segments.sort((a, b) -> {
            int ia = segmentIds.indexOf(a.getId());
            int ib = segmentIds.indexOf(b.getId());
            return Integer.compare(ia < 0 ? Integer.MAX_VALUE : ia, ib < 0 ? Integer.MAX_VALUE : ib);
        });

        Path tempDir = storageConfig.getTempPath()
                .resolve("clip_" + projectId + "_" + System.currentTimeMillis());
        try {
            Files.createDirectories(tempDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create temp directory", e);
        }

        List<String> clipFiles = new ArrayList<>();
        for (int i = 0; i < segments.size(); i++) {
            VideoSegment segment = segments.get(i);
            SourceVideo source = sourceVideoRepository.findById(segment.getSourceVideoId())
                    .orElseThrow(() -> new IllegalStateException(
                            "SourceVideo not found: " + segment.getSourceVideoId()));

            String clipPath = tempDir.resolve("clip_" + i + ".mp4").toString();
            extractClip(source.getFilePath(), segment.getStartMs(), segment.getEndMs(), clipPath);
            clipFiles.add(clipPath);
        }

        Path outputDir = storageConfig.getProcessedPath().resolve("project_" + projectId);
        String outputPath = outputDir.resolve("clipped_" + System.currentTimeMillis() + ".mp4").toString();
        try {
            Files.createDirectories(outputDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create output directory", e);
        }

        if (clipFiles.size() == 1) {
            try {
                Files.move(Paths.get(clipFiles.get(0)), Paths.get(outputPath));
            } catch (IOException e) {
                throw new RuntimeException("Failed to move single clip to output", e);
            }
        } else {
            concatenateClips(clipFiles, outputPath);
        }

        log.info("ClippingService: output written to {}", outputPath);
        return outputPath;
    }

    /**
     * Extracts a time range from a source video.
     * Uses input-side seeking (-ss before -i) for fast near-keyframe extraction,
     * combined with -t (duration) to trim the output.
     */
    private void extractClip(String inputPath, long startMs, long endMs, String outputPath) {
        long durationMs = endMs - startMs;
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegExecutor.getFfmpegPath());
        cmd.add("-y");
        cmd.add("-ss");
        cmd.add(formatTime(startMs));
        cmd.add("-i");
        cmd.add(inputPath);
        cmd.add("-t");
        cmd.add(formatTime(durationMs));
        cmd.add("-c");
        cmd.add("copy");
        cmd.add(outputPath);

        var result = ffmpegExecutor.execute(cmd);
        if (!result.isSuccess()) {
            throw new RuntimeException("FFmpeg clip extraction failed: " + result.getStderr());
        }
    }

    /**
     * Concatenates multiple MP4 clips using the FFmpeg concat demuxer (no re-encode).
     */
    private void concatenateClips(List<String> clipFiles, String outputPath) {
        try {
            Path listFile = Files.createTempFile("ffconcat_", ".txt");
            StringBuilder sb = new StringBuilder();
            for (String clip : clipFiles) {
                sb.append("file '").append(clip.replace("\\", "/").replace("'", "\\'")).append("'\n");
            }
            Files.writeString(listFile, sb.toString());

            List<String> cmd = new ArrayList<>();
            cmd.add(ffmpegExecutor.getFfmpegPath());
            cmd.add("-y");
            cmd.add("-f");
            cmd.add("concat");
            cmd.add("-safe");
            cmd.add("0");
            cmd.add("-i");
            cmd.add(listFile.toString());
            cmd.add("-c");
            cmd.add("copy");
            cmd.add(outputPath);

            var result = ffmpegExecutor.execute(cmd);
            Files.deleteIfExists(listFile);

            if (!result.isSuccess()) {
                throw new RuntimeException("FFmpeg concat failed: " + result.getStderr());
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write FFmpeg concat list", e);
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
