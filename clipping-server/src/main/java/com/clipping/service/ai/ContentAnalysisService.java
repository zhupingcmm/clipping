package com.clipping.service.ai;

import com.clipping.client.OpenAiClient;
import com.clipping.model.entity.SourceVideo;
import com.clipping.model.entity.VideoSegment;
import com.clipping.model.enums.Platform;
import com.clipping.model.enums.SegmentType;
import com.clipping.repository.SourceVideoRepository;
import com.clipping.repository.VideoSegmentRepository;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Analyzes video content using GPT-4o to detect highlight segments and generate
 * platform-specific titles, descriptions, and tags.
 *
 * <p>All methods require a transcript to already exist on the source video(s).
 * Run {@link TranscriptionService#transcribe} first.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentAnalysisService {

    private static final String HIGHLIGHT_SYSTEM_PROMPT = """
            You are a professional video editor. Analyze the provided video transcript and identify the most compelling highlight segments.
            Return ONLY a valid JSON array with NO additional text, in this exact format:
            [{"start_ms": 3000, "end_ms": 18000, "score": 0.92, "reason": "exciting moment description"}]
            Rules:
            - start_ms and end_ms are integers in milliseconds
            - score is a float between 0 and 1 (higher = better highlight)
            - Include 3-8 highlights
            - Each highlight should be at least 5 seconds and at most 60 seconds
            """;

    private static final String METADATA_SYSTEM_PROMPT = """
            You are a professional social media content creator specializing in short video platforms.
            Based on the provided video transcript, generate engaging metadata for the specified platform.
            Return ONLY a valid JSON object with NO additional text, in this exact format:
            {"title": "...", "description": "...", "tags": ["tag1", "tag2", "tag3"]}
            Platform-specific guidelines:
            - DOUYIN: catchy title ≤30 chars, description ≤200 chars, 5-10 trending tags
            - BILIBILI: descriptive title ≤80 chars, detailed description ≤500 chars, 5-10 tags
            - KUAISHOU: simple relatable title ≤30 chars, description ≤150 chars, 5-8 tags
            - XIAOHONGSHU: lifestyle title with emoji ≤30 chars, description ≤500 chars, 8-15 tags with # prefix
            - WECHAT_CHANNELS: professional title ≤30 chars, description ≤200 chars, 5-8 tags
            All content should be in Chinese.
            """;

    private final OpenAiClient openAiClient;
    private final SourceVideoRepository sourceVideoRepository;
    private final VideoSegmentRepository segmentRepository;

    /**
     * Detects highlight segments for all source videos in the project using GPT-4o.
     * Creates and persists {@link VideoSegment} entities for each detected highlight.
     *
     * @param projectId the project ID
     * @return list of newly created highlight segments
     */
    @Transactional
    public List<VideoSegment> detectHighlights(Long projectId) {
        log.info("ContentAnalysisService: detecting highlights for project {}", projectId);

        List<SourceVideo> videos = sourceVideoRepository.findByProjectId(projectId);
        List<VideoSegment> allHighlights = new ArrayList<>();

        for (SourceVideo video : videos) {
            if (video.getTranscript() == null || video.getTranscript().isBlank()) {
                log.warn("Video {} has no transcript, skipping highlight detection", video.getId());
                continue;
            }
            List<VideoSegment> highlights = detectHighlightsForVideo(video);
            allHighlights.addAll(highlights);
        }

        log.info("ContentAnalysisService: detected {} highlights for project {}", allHighlights.size(), projectId);
        return allHighlights;
    }

    private List<VideoSegment> detectHighlightsForVideo(SourceVideo video) {
        String userPrompt = String.format(
                "Video transcript:\n%s\n\nVideo duration: %d ms",
                video.getTranscript(),
                video.getDurationMs() != null ? video.getDurationMs() : 0
        );

        try {
            String response = openAiClient.chatComplete(HIGHLIGHT_SYSTEM_PROMPT, userPrompt);
            return parseAndSaveHighlights(response, video.getId());
        } catch (IOException e) {
            log.error("GPT highlight detection failed for video {}", video.getId(), e);
            throw new RuntimeException("Highlight detection failed: " + e.getMessage(), e);
        }
    }

    private List<VideoSegment> parseAndSaveHighlights(String gptResponse, Long sourceVideoId) {
        // Strip potential markdown code fences
        String json = gptResponse.trim()
                .replaceFirst("^```(?:json)?\\s*", "")
                .replaceFirst("\\s*```$", "");

        JsonArray array = JsonParser.parseString(json).getAsJsonArray();
        List<VideoSegment> segments = new ArrayList<>();

        for (int i = 0; i < array.size(); i++) {
            JsonObject item = array.get(i).getAsJsonObject();
            long startMs = item.get("start_ms").getAsLong();
            long endMs = item.get("end_ms").getAsLong();
            double score = item.has("score") ? item.get("score").getAsDouble() : 0.8;
            String reason = item.has("reason") ? item.get("reason").getAsString() : "";

            VideoSegment segment = VideoSegment.builder()
                    .sourceVideoId(sourceVideoId)
                    .startMs(startMs)
                    .endMs(endMs)
                    .segmentType(SegmentType.HIGHLIGHT)
                    .score(BigDecimal.valueOf(score))
                    .label(reason)
                    .selected(false)
                    .sortOrder(i)
                    .build();

            segments.add(segmentRepository.save(segment));
        }
        return segments;
    }

    /**
     * Generates a platform-specific title for the project using GPT-4o.
     *
     * @param projectId the project ID
     * @param platform  target platform
     * @return generated title string
     */
    public String generateTitle(Long projectId, Platform platform) {
        log.info("ContentAnalysisService: generating title for project {} on {}", projectId, platform);
        return generateMetadata(projectId, platform).get("title");
    }

    /**
     * Generates a platform-specific description for the project using GPT-4o.
     *
     * @param projectId the project ID
     * @param platform  target platform
     * @return generated description string
     */
    public String generateDescription(Long projectId, Platform platform) {
        log.info("ContentAnalysisService: generating description for project {} on {}", projectId, platform);
        return generateMetadata(projectId, platform).get("description");
    }

    /**
     * Generates platform-specific tags for the project using GPT-4o.
     *
     * @param projectId the project ID
     * @param platform  target platform
     * @return list of tag strings
     */
    public List<String> generateTags(Long projectId, Platform platform) {
        log.info("ContentAnalysisService: generating tags for project {} on {}", projectId, platform);
        String tagsJson = generateMetadata(projectId, platform).get("tagsJson");
        List<String> tags = new ArrayList<>();
        if (tagsJson != null) {
            JsonArray arr = JsonParser.parseString(tagsJson).getAsJsonArray();
            arr.forEach(e -> tags.add(e.getAsString()));
        }
        return tags;
    }

    /**
     * Calls GPT-4o once to generate all metadata fields for a platform.
     * Returns a map with keys: title, description, tagsJson.
     */
    private java.util.Map<String, String> generateMetadata(Long projectId, Platform platform) {
        String transcript = aggregateTranscript(projectId);

        String userPrompt = String.format(
                "Platform: %s\nTranscript:\n%s",
                platform.name(), transcript
        );

        try {
            String response = openAiClient.chatComplete(METADATA_SYSTEM_PROMPT, userPrompt);
            String json = response.trim()
                    .replaceFirst("^```(?:json)?\\s*", "")
                    .replaceFirst("\\s*```$", "");

            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            return java.util.Map.of(
                    "title", obj.has("title") ? obj.get("title").getAsString() : "",
                    "description", obj.has("description") ? obj.get("description").getAsString() : "",
                    "tagsJson", obj.has("tags") ? obj.getAsJsonArray("tags").toString() : "[]"
            );
        } catch (IOException e) {
            log.error("GPT metadata generation failed for project {} / {}", projectId, platform, e);
            throw new RuntimeException("Metadata generation failed: " + e.getMessage(), e);
        }
    }

    private String aggregateTranscript(Long projectId) {
        List<SourceVideo> videos = sourceVideoRepository.findByProjectId(projectId);
        StringBuilder sb = new StringBuilder();
        for (SourceVideo v : videos) {
            if (v.getTranscript() != null && !v.getTranscript().isBlank()) {
                sb.append(v.getTranscript()).append("\n");
            }
        }
        if (sb.isEmpty()) {
            throw new IllegalStateException("No transcripts found for project " + projectId + ". Run transcription first.");
        }
        return sb.toString().trim();
    }
}
