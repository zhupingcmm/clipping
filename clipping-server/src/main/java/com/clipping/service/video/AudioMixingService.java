package com.clipping.service.video;

import com.clipping.config.StorageConfig;
import com.clipping.engine.FfmpegExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Mixes a background music (BGM) track into a video using the FFmpeg {@code amix} audio filter.
 *
 * <p>The original speech/audio is kept at full volume while the BGM is mixed in at the
 * specified volume multiplier. The BGM loops if it is shorter than the video, and is
 * truncated once the video ends ({@code duration=first} on amix).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AudioMixingService {

    private final FfmpegExecutor ffmpegExecutor;
    private final StorageConfig storageConfig;

    /**
     * Mixes a BGM audio track into the video.
     *
     * @param videoPath absolute path to the input video
     * @param bgmPath   absolute path to the BGM audio file (mp3, aac, wav, etc.)
     * @param volume    BGM volume multiplier (0.0 = silent, 1.0 = original level; typical range 0.1–0.3)
     * @return absolute path to the output video with BGM mixed in
     */
    public String mixBgm(String videoPath, String bgmPath, double volume) {
        log.info("AudioMixingService: mixing BGM '{}' into '{}' at volume {}", bgmPath, videoPath, volume);

        String outputPath = storageConfig.getTempPath()
                .resolve("bgm_" + System.currentTimeMillis() + ".mp4")
                .toString();

        try {
            Files.createDirectories(Paths.get(outputPath).getParent());
        } catch (IOException e) {
            throw new RuntimeException("Failed to create output directory", e);
        }

        // Filter graph:
        //  [1:a] is BGM; apply volume, then loop indefinitely (size=large integer)
        //  amix inputs=2: merge speech (0:a) + looped BGM; duration=first clips to video length
        //  normalize=0: disable loudness normalization so speech level is not affected
        String filterComplex = String.format(
                "[1:a]volume=%.2f,aloop=loop=-1:size=2147483647[bgm];[0:a][bgm]amix=inputs=2:duration=first:normalize=0[aout]",
                volume
        );

        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegExecutor.getFfmpegPath());
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(videoPath);
        cmd.add("-i");
        cmd.add(bgmPath);
        cmd.add("-filter_complex");
        cmd.add(filterComplex);
        cmd.add("-map");
        cmd.add("0:v");
        cmd.add("-map");
        cmd.add("[aout]");
        cmd.add("-c:v");
        cmd.add("copy");
        cmd.add("-c:a");
        cmd.add("aac");
        cmd.add("-b:a");
        cmd.add("192k");
        cmd.add(outputPath);

        var result = ffmpegExecutor.execute(cmd);
        if (!result.isSuccess()) {
            throw new RuntimeException("FFmpeg BGM mixing failed: " + result.getStderr());
        }

        log.info("AudioMixingService: output written to {}", outputPath);
        return outputPath;
    }
}
