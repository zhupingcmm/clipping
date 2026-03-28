package com.clipping.service.video;

import com.clipping.config.StorageConfig;
import com.clipping.engine.FfmpegExecutor;
import com.clipping.model.enums.Platform;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapts a video to the resolution and aspect ratio required by each social media platform.
 *
 * <p>Platform target resolutions:
 * <ul>
 *   <li>DOUYIN — 9:16 vertical, 1080×1920</li>
 *   <li>BILIBILI — 16:9 landscape, 1920×1080</li>
 *   <li>KUAISHOU — 9:16 vertical, 1080×1920</li>
 *   <li>XIAOHONGSHU — 3:4 portrait, 1080×1440</li>
 *   <li>WECHAT_CHANNELS — 9:16 vertical, 1080×1920</li>
 * </ul>
 *
 * <p>Uses FFmpeg {@code scale} + {@code pad} to letterbox/pillarbox the video so
 * no content is cropped.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformAdaptationService {

    private final FfmpegExecutor ffmpegExecutor;
    private final StorageConfig storageConfig;

    /**
     * Re-encodes the video to match the target platform's resolution and aspect ratio.
     *
     * @param videoPath absolute path to the input video
     * @param platform  target platform
     * @return absolute path to the adapted output video
     */
    public String adaptForPlatform(String videoPath, Platform platform) {
        log.info("PlatformAdaptationService: adapting {} for {}", videoPath, platform);

        int[] dims = platformDimensions(platform);
        int targetW = dims[0];
        int targetH = dims[1];

        String outputPath = storageConfig.getTempPath()
                .resolve("adapted_" + platform.name().toLowerCase() + "_" + System.currentTimeMillis() + ".mp4")
                .toString();

        try {
            Files.createDirectories(Paths.get(outputPath).getParent());
        } catch (IOException e) {
            throw new RuntimeException("Failed to create output directory", e);
        }

        // Scale preserving aspect ratio to fit within target dimensions,
        // then pad to exact dimensions with black bars
        String scaleFilter = String.format(
                "scale=%d:%d:force_original_aspect_ratio=decrease,pad=%d:%d:(ow-iw)/2:(oh-ih)/2:black",
                targetW, targetH, targetW, targetH
        );

        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegExecutor.getFfmpegPath());
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(videoPath);
        cmd.add("-vf");
        cmd.add(scaleFilter);
        cmd.add("-c:v");
        cmd.add("libx264");
        cmd.add("-crf");
        cmd.add("18");
        cmd.add("-preset");
        cmd.add("fast");
        cmd.add("-c:a");
        cmd.add("aac");
        cmd.add("-b:a");
        cmd.add("192k");
        cmd.add(outputPath);

        var result = ffmpegExecutor.execute(cmd);
        if (!result.isSuccess()) {
            throw new RuntimeException("FFmpeg platform adaptation failed: " + result.getStderr());
        }

        log.info("PlatformAdaptationService: output written to {}", outputPath);
        return outputPath;
    }

    private int[] platformDimensions(Platform platform) {
        return switch (platform) {
            case BILIBILI -> new int[]{1920, 1080};       // 16:9 landscape
            case XIAOHONGSHU -> new int[]{1080, 1440};    // 3:4 portrait
            default -> new int[]{1080, 1920};              // 9:16 vertical (Douyin, Kuaishou, WeChat)
        };
    }
}
