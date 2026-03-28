package com.clipping.service.video;

import com.clipping.config.StorageConfig;
import com.clipping.engine.FfmpegExecutor;
import com.google.gson.JsonParser;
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
 * Adds video transitions between clips using the FFmpeg {@code xfade} filter.
 *
 * <p>Each adjacent pair of clips is joined with a 0.5-second crossfade transition.
 * Supported transition names match FFmpeg xfade options: {@code fade}, {@code wipeleft},
 * {@code wiperight}, {@code dissolve}, {@code slideright}, etc.
 *
 * <p>Requires FFmpeg ≥ 4.3. Falls back to simple concat (no transition) on failure.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransitionService {

    private static final double TRANSITION_DURATION = 0.5;

    private final FfmpegExecutor ffmpegExecutor;
    private final StorageConfig storageConfig;

    /**
     * Joins multiple clips with an xfade transition between each adjacent pair.
     *
     * @param clipPaths      ordered list of absolute paths to input MP4 clips
     * @param transitionType xfade transition type (e.g. "fade", "wipeleft"); defaults to "fade"
     * @return absolute path to the merged output MP4 with transitions
     */
    public String addTransitions(List<String> clipPaths, String transitionType) {
        log.info("TransitionService: adding '{}' transitions to {} clips", transitionType, clipPaths.size());

        if (clipPaths.isEmpty()) {
            throw new IllegalArgumentException("No clip paths provided");
        }
        if (clipPaths.size() == 1) {
            return clipPaths.get(0);
        }

        String transition = (transitionType != null && !transitionType.isBlank()) ? transitionType : "fade";

        String outputPath = storageConfig.getTempPath()
                .resolve("transition_" + System.currentTimeMillis() + ".mp4")
                .toString();
        try {
            Files.createDirectories(Paths.get(outputPath).getParent());
        } catch (IOException e) {
            throw new RuntimeException("Failed to create output directory", e);
        }

        // Probe clip durations to compute xfade offsets
        List<Double> durations = probeClipDurations(clipPaths);

        boolean xfadeSuccess = tryXfade(clipPaths, durations, transition, outputPath);
        if (!xfadeSuccess) {
            log.warn("xfade failed; falling back to simple concat without transitions");
            fallbackConcat(clipPaths, outputPath);
        }

        log.info("TransitionService: output written to {}", outputPath);
        return outputPath;
    }

    /**
     * Builds and runs the xfade filter_complex command.
     * Returns true if FFmpeg succeeds, false otherwise.
     */
    private boolean tryXfade(List<String> clipPaths, List<Double> durations,
                              String transition, String outputPath) {
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegExecutor.getFfmpegPath());
        cmd.add("-y");
        for (String clip : clipPaths) {
            cmd.add("-i");
            cmd.add(clip);
        }

        // Build chained xfade filter for video streams
        // offset_n = sum(duration_0..n-1) - n * TRANSITION_DURATION
        StringBuilder fc = new StringBuilder();
        double offset = durations.get(0) - TRANSITION_DURATION;
        fc.append(String.format("[0:v][1:v]xfade=transition=%s:duration=%.1f:offset=%.3f[v01]",
                transition, TRANSITION_DURATION, offset));

        String prevLabel = "v01";
        for (int i = 2; i < clipPaths.size(); i++) {
            offset += durations.get(i - 1) - TRANSITION_DURATION;
            String nextLabel = "v" + (i - 1) + i;
            fc.append(String.format(";[%s][%d:v]xfade=transition=%s:duration=%.1f:offset=%.3f[%s]",
                    prevLabel, i, transition, TRANSITION_DURATION, offset, nextLabel));
            prevLabel = nextLabel;
        }

        // Audio: simple concat across all clips
        for (int i = 0; i < clipPaths.size(); i++) {
            fc.append(";[").append(i).append(":a]");
        }
        fc.append("concat=n=").append(clipPaths.size()).append(":v=0:a=1[aout]");

        cmd.add("-filter_complex");
        cmd.add(fc.toString());
        cmd.add("-map");
        cmd.add("[" + prevLabel + "]");
        cmd.add("-map");
        cmd.add("[aout]");
        cmd.add("-c:v");
        cmd.add("libx264");
        cmd.add("-crf");
        cmd.add("18");
        cmd.add("-preset");
        cmd.add("fast");
        cmd.add("-c:a");
        cmd.add("aac");
        cmd.add(outputPath);

        var result = ffmpegExecutor.execute(cmd);
        return result.isSuccess();
    }

    /**
     * Probes each clip's duration via ffprobe JSON output.
     * Returns a list of durations in seconds (defaults to 5.0 if probe fails).
     */
    private List<Double> probeClipDurations(List<String> clipPaths) {
        // Derive ffprobe path from ffmpeg path
        String ffprobePath = ffmpegExecutor.getFfmpegPath()
                .replace("ffmpeg.exe", "ffprobe.exe")
                .replace("ffmpeg", "ffprobe");

        List<Double> durations = new ArrayList<>();
        for (String clip : clipPaths) {
            double duration = 5.0;
            List<String> cmd = new ArrayList<>();
            cmd.add(ffprobePath);
            cmd.add("-v");
            cmd.add("quiet");
            cmd.add("-print_format");
            cmd.add("json");
            cmd.add("-show_format");
            cmd.add(clip);

            var result = ffmpegExecutor.execute(cmd);
            if (result.isSuccess() && result.getStdout() != null && !result.getStdout().isBlank()) {
                try {
                    var json = JsonParser.parseString(result.getStdout()).getAsJsonObject();
                    String d = json.getAsJsonObject("format").get("duration").getAsString();
                    duration = Double.parseDouble(d);
                } catch (Exception e) {
                    log.warn("Failed to parse duration for clip {}: {}", clip, e.getMessage());
                }
            }
            durations.add(duration);
        }
        return durations;
    }

    /** Simple stream-copy concat fallback when xfade is unavailable or fails. */
    private void fallbackConcat(List<String> clipPaths, String outputPath) {
        try {
            Path listFile = Files.createTempFile("ffconcat_", ".txt");
            StringBuilder sb = new StringBuilder();
            for (String clip : clipPaths) {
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
                throw new RuntimeException("FFmpeg concat fallback failed: " + result.getStderr());
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write concat list", e);
        }
    }
}
