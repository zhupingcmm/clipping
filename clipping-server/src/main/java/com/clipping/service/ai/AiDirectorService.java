package com.clipping.service.ai;

import com.clipping.model.entity.BgmTrack;
import com.clipping.model.entity.VideoSegment;
import com.clipping.model.enums.Platform;
import com.clipping.repository.SourceVideoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Orchestrates the full AI 导演 (AI Director) pipeline for a project.
 *
 * <p>The pipeline runs the following steps in order:
 * <ol>
 *   <li><b>Transcription</b> — Whisper API speech-to-text for all source videos</li>
 *   <li><b>Highlight Detection</b> — GPT-4o identifies the most compelling segments</li>
 *   <li><b>BGM Matching</b> — GPT analyzes mood, queries the BGM library</li>
 *   <li><b>Cover Selection</b> — FFmpeg frame extraction to pick a cover image</li>
 * </ol>
 *
 * <p>Each step is independent and its failure is logged without aborting subsequent steps
 * (except Transcription, which is a prerequisite for Highlight Detection).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiDirectorService {

    private final TranscriptionService transcriptionService;
    private final ContentAnalysisService contentAnalysisService;
    private final BgmMatchingService bgmMatchingService;
    private final CoverSelectionService coverSelectionService;
    private final SourceVideoRepository sourceVideoRepository;

    /**
     * Runs the complete AI pipeline for the given project.
     * Results (transcripts, segments, cover path) are persisted to the database by each sub-service.
     *
     * @param projectId the project to process
     */
    public void processProject(Long projectId) {
        log.info("AI Director: starting full AI pipeline for project {}", projectId);

        // Step 1: Transcribe all source videos
        List<Long> videoIds = sourceVideoRepository.findByProjectId(projectId)
                .stream()
                .map(v -> v.getId())
                .toList();

        for (Long videoId : videoIds) {
            try {
                log.info("AI Director: transcribing video {} for project {}", videoId, projectId);
                transcriptionService.transcribe(videoId);
            } catch (Exception e) {
                log.error("AI Director: transcription failed for video {}: {}", videoId, e.getMessage());
                // Continue with remaining videos
            }
        }

        // Step 2: Detect highlights (requires transcripts from step 1)
        List<VideoSegment> highlights = List.of();
        try {
            log.info("AI Director: detecting highlights for project {}", projectId);
            highlights = contentAnalysisService.detectHighlights(projectId);
            log.info("AI Director: detected {} highlights for project {}", highlights.size(), projectId);
        } catch (Exception e) {
            log.error("AI Director: highlight detection failed for project {}: {}", projectId, e.getMessage());
        }

        // Step 3: Suggest BGM
        try {
            log.info("AI Director: matching BGM for project {}", projectId);
            List<BgmTrack> bgm = bgmMatchingService.suggestBgm(projectId);
            log.info("AI Director: {} BGM tracks suggested for project {}", bgm.size(), projectId);
        } catch (Exception e) {
            log.error("AI Director: BGM matching failed for project {}: {}", projectId, e.getMessage());
        }

        // Step 4: Select cover
        try {
            log.info("AI Director: selecting cover for project {}", projectId);
            String coverPath = coverSelectionService.selectCover(projectId);
            log.info("AI Director: cover selected at {} for project {}", coverPath, projectId);
        } catch (Exception e) {
            log.error("AI Director: cover selection failed for project {}: {}", projectId, e.getMessage());
        }

        log.info("AI Director: completed pipeline for project {}", projectId);
    }

    /**
     * Generates platform-specific metadata (title, description, tags) for a project.
     *
     * @param projectId the project ID
     * @param platform  target platform
     * @return map containing title, description, and tags
     */
    public java.util.Map<String, Object> generateMetadata(Long projectId, Platform platform) {
        log.info("AI Director: generating metadata for project {} on {}", projectId, platform);
        return java.util.Map.of(
                "title", contentAnalysisService.generateTitle(projectId, platform),
                "description", contentAnalysisService.generateDescription(projectId, platform),
                "tags", contentAnalysisService.generateTags(projectId, platform)
        );
    }
}
