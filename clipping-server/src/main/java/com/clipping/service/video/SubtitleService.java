package com.clipping.service.video;

import com.clipping.config.StorageConfig;
import com.clipping.engine.FfmpegExecutor;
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
 * Burns SRT subtitles directly into a video file (hard subtitles) using the FFmpeg
 * {@code subtitles} video filter.
 *
 * <p>Hard subtitles are rendered into the video stream so no separate subtitle track
 * is required when uploading to social media platforms.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubtitleService {

    private final FfmpegExecutor ffmpegExecutor;
    private final StorageConfig storageConfig;

    /**
     * Accepts SRT content as a string, writes it to a temp file, and burns it onto the video.
     *
     * @param videoPath  absolute path to the input video
     * @param srtContent SRT-formatted subtitle text
     * @return absolute path to the output video with burned-in subtitles
     */
    public String burnSubtitles(String videoPath, String srtContent) {
        log.info("SubtitleService: burning subtitles onto {}", videoPath);

        Path srtFile;
        try {
            srtFile = Files.createTempFile("subtitles_", ".srt");
            Files.writeString(srtFile, srtContent);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write SRT temp file", e);
        }

        try {
            return burnSubtitlesFromFile(videoPath, srtFile.toString());
        } finally {
            try {
                Files.deleteIfExists(srtFile);
            } catch (IOException ignored) {
            }
        }
    }

    /**
     * Burns subtitles from an existing SRT file path onto the video.
     *
     * @param videoPath absolute path to the input video
     * @param srtPath   absolute path to an existing SRT file
     * @return absolute path to the output video with burned-in subtitles
     */
    public String burnSubtitlesFromFile(String videoPath, String srtPath) {
        log.info("SubtitleService: burning subtitles from {} onto {}", srtPath, videoPath);

        String outputPath = deriveOutputPath(videoPath);

        try {
            Files.createDirectories(Paths.get(outputPath).getParent());
        } catch (IOException e) {
            throw new RuntimeException("Failed to create output directory", e);
        }

        // On Windows, FFmpeg subtitles filter requires forward slashes and escaped drive-letter colon
        String escapedSrtPath = srtPath.replace("\\", "/").replace(":", "\\:");

        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegExecutor.getFfmpegPath());
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(videoPath);
        cmd.add("-vf");
        cmd.add("subtitles=" + escapedSrtPath);
        cmd.add("-c:a");
        cmd.add("copy");
        cmd.add(outputPath);

        var result = ffmpegExecutor.execute(cmd);
        if (!result.isSuccess()) {
            throw new RuntimeException("FFmpeg subtitle burn failed: " + result.getStderr());
        }

        log.info("SubtitleService: output written to {}", outputPath);
        return outputPath;
    }

    private String deriveOutputPath(String inputPath) {
        Path input = Paths.get(inputPath);
        String filename = input.getFileName().toString();
        int dot = filename.lastIndexOf('.');
        String base = dot > 0 ? filename.substring(0, dot) : filename;
        String ext = dot > 0 ? filename.substring(dot) : ".mp4";
        return storageConfig.getTempPath()
                .resolve(base + "_subtitled" + ext)
                .toString();
    }
}
