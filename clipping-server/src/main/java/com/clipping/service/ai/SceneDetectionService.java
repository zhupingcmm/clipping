package com.clipping.service.ai;

import com.clipping.engine.FfmpegExecutor;
import com.clipping.engine.ProcessResult;
import com.clipping.model.entity.SourceVideo;
import com.clipping.model.entity.VideoSegment;
import com.clipping.model.enums.SegmentType;
import com.clipping.repository.SourceVideoRepository;
import com.clipping.repository.VideoSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detects scene changes in a source video using FFmpeg's scene filter.
 *
 * <p>Uses {@code fps=1,select='gt(scene,0.3)'} — downsampling to 1 fps first cuts the number
 * of decoded frames by ~30×, making detection fast enough for practical use while keeping
 * accuracy within ±1 second.
 *
 * <p>{@link #detectScenesAsync} is fire-and-forget: it returns immediately and the caller
 * should poll {@code GET /segments} to see results.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SceneDetectionService {

    private static final double SCENE_THRESHOLD = 0.3;
    private static final Pattern PTS_TIME_PATTERN = Pattern.compile("pts_time:(\\d+(?:\\.\\d+)?)");

    private final FfmpegExecutor ffmpegExecutor;
    private final SourceVideoRepository sourceVideoRepository;
    private final VideoSegmentRepository segmentRepository;

    /**
     * Fire-and-forget entry point. Returns immediately; detection runs in the background.
     * Callers should refresh {@code GET /segments} after a short delay to pick up results.
     *
     * @param videoId source video ID
     */
    @Async
    public void detectScenesAsync(Long videoId) {
        try {
            detectScenes(videoId);
        } catch (Exception e) {
            log.error("[SceneDetection] 异步检测失败 videoId={}: {}", videoId, e.getMessage(), e);
        }
    }

    /**
     * Synchronous core: detects scenes and persists them as {@link VideoSegment} entities.
     * Existing SCENE segments for this video are replaced.
     */
    @Transactional
    public void detectScenes(Long videoId) {
        log.info("[SceneDetection] ===== START videoId={} =====", videoId);
        long totalStart = System.currentTimeMillis();

        SourceVideo video = sourceVideoRepository.findById(videoId)
                .orElseThrow(() -> new IllegalArgumentException("Video not found: " + videoId));

        long durationMs = video.getDurationMs() != null ? video.getDurationMs() : 0;

        List<Long> cutPointsMs = detectCutPoints(video.getFilePath(), durationMs);
        log.info("[SceneDetection] 检测到 {} 个切换点, videoId={}", cutPointsMs.size() - 2, videoId);

        // Replace existing SCENE segments for this video
        List<VideoSegment> existing = segmentRepository.findBySourceVideoId(videoId);
        existing.stream()
                .filter(s -> s.getSegmentType() == SegmentType.SCENE)
                .forEach(segmentRepository::delete);

        int saved = 0;
        for (int i = 0; i < cutPointsMs.size() - 1; i++) {
            long startMs = cutPointsMs.get(i);
            long endMs = cutPointsMs.get(i + 1);
            if (endMs - startMs < 500) continue;

            segmentRepository.save(VideoSegment.builder()
                    .sourceVideoId(videoId)
                    .startMs(startMs)
                    .endMs(endMs)
                    .segmentType(SegmentType.SCENE)
                    .score(BigDecimal.ONE)
                    .label("场景 " + (i + 1))
                    .selected(false)
                    .sortOrder(i)
                    .build());
            saved++;
        }

        log.info("[SceneDetection] ===== DONE videoId={}, {} 个场景, 耗时 {} ms =====",
                videoId, saved, System.currentTimeMillis() - totalStart);
    }

    /**
     * Runs FFmpeg scene detection and returns an ordered list of cut-point timestamps in ms.
     * The list always starts with 0 and ends with {@code durationMs} (when non-zero).
     */
    private List<Long> detectCutPoints(String videoPath, long durationMs) {
        // fps=1 downsamples to 1 frame/s before scene scoring — ~30× faster than full-rate
        List<String> cmd = List.of(
                ffmpegExecutor.getFfmpegPath(),
                "-y",
                "-i", videoPath,
                "-vf", "fps=1,select='gt(scene," + SCENE_THRESHOLD + ")',showinfo",
                "-an",
                "-f", "null",
                "-"
        );

        ProcessResult result = ffmpegExecutor.execute(cmd);
        // showinfo output goes to stderr; null muxer may return exit code 1 on some platforms
        List<Double> timestamps = parseTimestamps(result.getStderr());

        List<Long> cutPoints = new ArrayList<>();
        cutPoints.add(0L);
        for (double ts : timestamps) {
            long ms = (long) (ts * 1000);
            if (ms > 0 && (durationMs == 0 || ms < durationMs)) {
                cutPoints.add(ms);
            }
        }
        if (durationMs > 0) {
            cutPoints.add(durationMs);
        }
        return cutPoints;
    }

    /**
     * Parses {@code pts_time:N.NNN} values from FFmpeg showinfo stderr output.
     */
    private List<Double> parseTimestamps(String stderr) {
        List<Double> timestamps = new ArrayList<>();
        Matcher matcher = PTS_TIME_PATTERN.matcher(stderr);
        while (matcher.find()) {
            timestamps.add(Double.parseDouble(matcher.group(1)));
        }
        return timestamps;
    }
}
