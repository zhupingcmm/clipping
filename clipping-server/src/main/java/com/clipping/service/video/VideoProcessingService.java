package com.clipping.service.video;

import com.clipping.model.entity.BgmTrack;
import com.clipping.model.entity.OutputVideo;
import com.clipping.model.entity.SourceVideo;
import com.clipping.model.entity.VideoSegment;
import com.clipping.model.enums.Platform;
import com.clipping.repository.BgmTrackRepository;
import com.clipping.repository.OutputVideoRepository;
import com.clipping.repository.SourceVideoRepository;
import com.clipping.repository.VideoSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Orchestrates the full video rendering pipeline for a project.
 *
 * <p>Pipeline steps:
 * <ol>
 *   <li><b>Clip</b> — extract and concatenate selected segments ({@link ClippingService})</li>
 *   <li><b>Transitions</b> — apply xfade transitions between clips ({@link TransitionService})</li>
 *   <li><b>Subtitles</b> — burn SRT subtitles into the video ({@link SubtitleService})</li>
 *   <li><b>BGM</b> — mix background music at 20% volume ({@link AudioMixingService})</li>
 *   <li><b>Platform Adaptation</b> — scale/pad to each platform's resolution ({@link PlatformAdaptationService})</li>
 * </ol>
 *
 * <p>Each adapted output is saved as an {@link OutputVideo} record in the database.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VideoProcessingService {

    private static final double DEFAULT_BGM_VOLUME = 0.2;
    private static final String DEFAULT_TRANSITION = "fade";

    private final ClippingService clippingService;
    private final TransitionService transitionService;
    private final SubtitleService subtitleService;
    private final AudioMixingService audioMixingService;
    private final PlatformAdaptationService platformAdaptationService;
    private final VideoSegmentRepository segmentRepository;
    private final SourceVideoRepository sourceVideoRepository;
    private final BgmTrackRepository bgmTrackRepository;
    private final OutputVideoRepository outputVideoRepository;

    /**
     * Renders the project for all supported platforms using default settings.
     * Selected segments must already exist in the database.
     *
     * @param projectId the project to render
     */
    @Transactional
    public void processProject(Long projectId) {
        log.info("VideoProcessingService: starting pipeline for project {}", projectId);

        // Step 1: Collect selected segments
        List<VideoSegment> selected = findSelectedSegments(projectId);
        if (selected.isEmpty()) {
            log.warn("VideoProcessingService: no selected segments for project {}, aborting", projectId);
            return;
        }

        List<Long> segmentIds = selected.stream().map(VideoSegment::getId).toList();
        log.info("VideoProcessingService: step 1 - clipping {} segments", segmentIds.size());
        String clippedPath = clippingService.clipSegments(projectId, segmentIds);

        // Step 2: Add transitions
        log.info("VideoProcessingService: step 2 - adding transitions");
        String withTransitions = transitionService.addTransitions(List.of(clippedPath), DEFAULT_TRANSITION);

        // Step 3: Burn subtitles (if any segment has a transcript)
        String withSubtitles = withTransitions;
        String combinedSrt = buildCombinedSrt(selected);
        if (!combinedSrt.isBlank()) {
            log.info("VideoProcessingService: step 3 - burning subtitles");
            withSubtitles = subtitleService.burnSubtitles(withTransitions, combinedSrt);
        } else {
            log.info("VideoProcessingService: step 3 - skipping subtitles (no transcript)");
        }

        // Step 4: Mix BGM (use the first available royalty-free track)
        String withBgm = withSubtitles;
        List<BgmTrack> bgmTracks = bgmTrackRepository.findAll().stream()
                .filter(t -> Boolean.TRUE.equals(t.getIsRoyaltyFree()))
                .limit(1)
                .toList();
        if (!bgmTracks.isEmpty()) {
            BgmTrack bgm = bgmTracks.get(0);
            log.info("VideoProcessingService: step 4 - mixing BGM '{}'", bgm.getName());
            withBgm = audioMixingService.mixBgm(withSubtitles, bgm.getFilePath(), DEFAULT_BGM_VOLUME);
        } else {
            log.info("VideoProcessingService: step 4 - skipping BGM (no tracks in library)");
        }

        // Step 5: Adapt for each platform and save output records
        for (Platform platform : Platform.values()) {
            log.info("VideoProcessingService: step 5 - adapting for {}", platform);
            try {
                String adaptedPath = platformAdaptationService.adaptForPlatform(withBgm, platform);
                saveOutputVideo(projectId, platform, adaptedPath);
            } catch (Exception e) {
                log.error("VideoProcessingService: platform adaptation failed for {}: {}", platform, e.getMessage());
            }
        }

        log.info("VideoProcessingService: completed pipeline for project {}", projectId);
    }

    /**
     * Renders for a specific platform only, using the given segment IDs and optional BGM.
     *
     * @param projectId  the project
     * @param segmentIds ordered list of selected segment IDs
     * @param bgmId      optional BGM track ID (null = no BGM)
     * @param platform   target platform
     * @return the created OutputVideo record
     */
    @Transactional
    public OutputVideo renderForPlatform(Long projectId, List<Long> segmentIds,
                                         Long bgmId, Platform platform) {
        log.info("VideoProcessingService: rendering project {} for {}", projectId, platform);

        // Clip
        String clippedPath = clippingService.clipSegments(projectId, segmentIds);

        // Transitions
        String withTransitions = transitionService.addTransitions(List.of(clippedPath), DEFAULT_TRANSITION);

        // Subtitles
        List<VideoSegment> segments = segmentRepository.findAllById(segmentIds);
        String srt = buildCombinedSrt(segments);
        String withSubtitles = srt.isBlank()
                ? withTransitions
                : subtitleService.burnSubtitles(withTransitions, srt);

        // BGM
        String withBgm = withSubtitles;
        if (bgmId != null) {
            bgmTrackRepository.findById(bgmId).ifPresent(bgm ->
                    log.info("VideoProcessingService: will mix BGM '{}'", bgm.getName())
            );
            BgmTrack bgm = bgmTrackRepository.findById(bgmId)
                    .orElseThrow(() -> new IllegalArgumentException("BGM track not found: " + bgmId));
            withBgm = audioMixingService.mixBgm(withSubtitles, bgm.getFilePath(), DEFAULT_BGM_VOLUME);
        }

        // Platform adaptation
        String finalPath = platformAdaptationService.adaptForPlatform(withBgm, platform);
        return saveOutputVideo(projectId, platform, finalPath);
    }

    private List<VideoSegment> findSelectedSegments(Long projectId) {
        return sourceVideoRepository.findByProjectId(projectId).stream()
                .flatMap(v -> segmentRepository.findBySourceVideoIdAndSelectedTrue(v.getId()).stream())
                .sorted((a, b) -> {
                    if (a.getSortOrder() != null && b.getSortOrder() != null) {
                        return Integer.compare(a.getSortOrder(), b.getSortOrder());
                    }
                    return Long.compare(a.getId(), b.getId());
                })
                .toList();
    }

    /**
     * Assembles a combined SRT file from the transcript fields of all segments.
     * Timestamps are adjusted by each segment's start offset.
     */
    private String buildCombinedSrt(List<VideoSegment> segments) {
        StringBuilder srt = new StringBuilder();
        int index = 1;
        long cumulativeMs = 0;

        for (VideoSegment seg : segments) {
            if (seg.getTranscript() == null || seg.getTranscript().isBlank()) {
                cumulativeMs += (seg.getEndMs() - seg.getStartMs());
                continue;
            }
            long durationMs = seg.getEndMs() - seg.getStartMs();
            srt.append(index++).append("\n");
            srt.append(formatSrtTime(cumulativeMs))
                    .append(" --> ")
                    .append(formatSrtTime(cumulativeMs + durationMs))
                    .append("\n");
            srt.append(seg.getTranscript().trim()).append("\n\n");
            cumulativeMs += durationMs;
        }
        return srt.toString();
    }

    private OutputVideo saveOutputVideo(Long projectId, Platform platform, String filePath) {
        OutputVideo output = OutputVideo.builder()
                .projectId(projectId)
                .platform(platform.name())
                .filePath(filePath)
                .build();
        return outputVideoRepository.save(output);
    }

    private static String formatSrtTime(long ms) {
        long h = ms / 3_600_000;
        long m = (ms % 3_600_000) / 60_000;
        long s = (ms % 60_000) / 1000;
        long millis = ms % 1000;
        return String.format("%02d:%02d:%02d,%03d", h, m, s, millis);
    }
}
