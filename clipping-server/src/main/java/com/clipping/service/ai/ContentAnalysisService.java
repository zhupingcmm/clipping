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
        log.info("[HighlightDetection] ===== START projectId={} =====", projectId);
        long totalStart = System.currentTimeMillis();

        List<SourceVideo> videos = sourceVideoRepository.findByProjectId(projectId);
        log.info("[HighlightDetection] 项目共 {} 个视频", videos.size());
        List<VideoSegment> allHighlights = new ArrayList<>();

        for (SourceVideo video : videos) {
            if (video.getTranscript() == null || video.getTranscript().isBlank()) {
                log.warn("[HighlightDetection] videoId={} 无转录文本，跳过高光检测（请先执行转录）", video.getId());
                continue;
            }
            log.info("[HighlightDetection] 处理 videoId={}, 转录文本: {} chars", video.getId(), video.getTranscript().length());
            List<VideoSegment> highlights = detectHighlightsForVideo(video);
            log.info("[HighlightDetection] videoId={} 检测到 {} 个高光片段", video.getId(), highlights.size());
            allHighlights.addAll(highlights);
        }

        log.info("[HighlightDetection] ===== DONE projectId={}, 合计 {} 个高光片段, 总耗时: {} ms =====",
                projectId, allHighlights.size(), System.currentTimeMillis() - totalStart);
        return allHighlights;
    }

    private List<VideoSegment> detectHighlightsForVideo(SourceVideo video) {
        String userPrompt = String.format(
                "Video transcript:\n%s\n\nVideo duration: %d ms",
                video.getTranscript(),
                video.getDurationMs() != null ? video.getDurationMs() : 0
        );

        log.info("[HighlightDetection] 调用 GPT, videoId={}, prompt 长度: {} chars", video.getId(), userPrompt.length());
        long gptStart = System.currentTimeMillis();
        try {
            String response = openAiClient.chatComplete(HIGHLIGHT_SYSTEM_PROMPT, userPrompt);
            log.info("[HighlightDetection] GPT 返回, videoId={}, 耗时: {} ms, 响应长度: {} chars",
                    video.getId(), System.currentTimeMillis() - gptStart, response.length());
            log.debug("[HighlightDetection] GPT 原始响应: {}", response);
            return parseAndSaveHighlights(response, video.getId());
        } catch (IOException e) {
            log.error("[HighlightDetection] GPT 调用失败, videoId={}, 耗时: {} ms, 错误: {}",
                    video.getId(), System.currentTimeMillis() - gptStart, e.getMessage(), e);
            throw new RuntimeException("Highlight detection failed: " + e.getMessage(), e);
        }
    }

    private List<VideoSegment> parseAndSaveHighlights(String gptResponse, Long sourceVideoId) {
        // Strip potential markdown code fences
        String json = gptResponse.trim()
                .replaceFirst("^```(?:json)?\\s*", "")
                .replaceFirst("\\s*```$", "");

        JsonArray array = JsonParser.parseString(json).getAsJsonArray();
        log.info("[HighlightDetection] 解析到 {} 个片段, sourceVideoId={}", array.size(), sourceVideoId);
        List<VideoSegment> segments = new ArrayList<>();

        for (int i = 0; i < array.size(); i++) {
            JsonObject item = array.get(i).getAsJsonObject();
            long startMs = item.get("start_ms").getAsLong();
            long endMs = item.get("end_ms").getAsLong();
            double score = item.has("score") ? item.get("score").getAsDouble() : 0.8;
            String reason = item.has("reason") ? item.get("reason").getAsString() : "";

            log.info("[HighlightDetection]   片段[{}]: {}-{} ms, score={}, reason={}",
                    i, startMs, endMs, String.format("%.2f", score), reason);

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
        log.info("[HighlightDetection] 片段持久化完成, sourceVideoId={}, 共 {} 条", sourceVideoId, segments.size());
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
        log.info("[TitleGeneration] ===== START projectId={}, platform={} =====", projectId, platform);
        long start = System.currentTimeMillis();
        String title = generateMetadata(projectId, platform).get("title");
        log.info("[TitleGeneration] ===== DONE projectId={}, platform={}, 耗时: {} ms, 标题: [{}] =====",
                projectId, platform, System.currentTimeMillis() - start, title);
        return title;
    }

    /**
     * Generates a platform-specific description for the project using GPT-4o.
     *
     * @param projectId the project ID
     * @param platform  target platform
     * @return generated description string
     */
    public String generateDescription(Long projectId, Platform platform) {
        log.info("[DescriptionGeneration] ===== START projectId={}, platform={} =====", projectId, platform);
        long start = System.currentTimeMillis();
        String desc = generateMetadata(projectId, platform).get("description");
        log.info("[DescriptionGeneration] ===== DONE projectId={}, platform={}, 耗时: {} ms, 描述长度: {} chars =====",
                projectId, platform, System.currentTimeMillis() - start, desc != null ? desc.length() : 0);
        return desc;
    }

    /**
     * Generates platform-specific tags for the project using GPT-4o.
     *
     * @param projectId the project ID
     * @param platform  target platform
     * @return list of tag strings
     */
    public List<String> generateTags(Long projectId, Platform platform) {
        log.info("[TagGeneration] ===== START projectId={}, platform={} =====", projectId, platform);
        long start = System.currentTimeMillis();
        String tagsJson = generateMetadata(projectId, platform).get("tagsJson");
        List<String> tags = new ArrayList<>();
        if (tagsJson != null) {
            JsonArray arr = JsonParser.parseString(tagsJson).getAsJsonArray();
            arr.forEach(e -> tags.add(e.getAsString()));
        }
        log.info("[TagGeneration] ===== DONE projectId={}, platform={}, 耗时: {} ms, 标签: {} =====",
                projectId, platform, System.currentTimeMillis() - start, tags);
        return tags;
    }

    /**
     * Calls GPT-4o once to generate all metadata fields for a platform.
     * Returns a map with keys: title, description, tagsJson.
     */
    private java.util.Map<String, String> generateMetadata(Long projectId, Platform platform) {
        String transcript = aggregateTranscript(projectId);
        log.info("[MetadataGeneration] projectId={}, platform={}, 转录文本合计: {} chars",
                projectId, platform, transcript.length());

        String userPrompt = String.format(
                "Platform: %s\nTranscript:\n%s",
                platform.name(), transcript
        );

        log.info("[MetadataGeneration] 调用 GPT, prompt 长度: {} chars", userPrompt.length());
        long gptStart = System.currentTimeMillis();
        try {
            String response = openAiClient.chatComplete(METADATA_SYSTEM_PROMPT, userPrompt);
            log.info("[MetadataGeneration] GPT 返回, 耗时: {} ms, 响应长度: {} chars",
                    System.currentTimeMillis() - gptStart, response.length());
            log.debug("[MetadataGeneration] GPT 原始响应: {}", response);

            String json = response.trim()
                    .replaceFirst("^```(?:json)?\\s*", "")
                    .replaceFirst("\\s*```$", "");

            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            String title = obj.has("title") ? obj.get("title").getAsString() : "";
            String description = obj.has("description") ? obj.get("description").getAsString() : "";
            String tagsJson = obj.has("tags") ? obj.getAsJsonArray("tags").toString() : "[]";
            log.info("[MetadataGeneration] 解析结果: title=[{}], description={} chars, tags={}",
                    title, description.length(), tagsJson);
            return java.util.Map.of("title", title, "description", description, "tagsJson", tagsJson);
        } catch (IOException e) {
            log.error("[MetadataGeneration] GPT 调用失败, projectId={}, platform={}, 耗时: {} ms, 错误: {}",
                    projectId, platform, System.currentTimeMillis() - gptStart, e.getMessage(), e);
            throw new RuntimeException("Metadata generation failed: " + e.getMessage(), e);
        }
    }

    private String aggregateTranscript(Long projectId) {
        List<SourceVideo> videos = sourceVideoRepository.findByProjectId(projectId);
        log.debug("[MetadataGeneration] 汇总转录文本, 项目 {} 共 {} 个视频", projectId, videos.size());
        StringBuilder sb = new StringBuilder();
        int withTranscript = 0;
        for (SourceVideo v : videos) {
            if (v.getTranscript() != null && !v.getTranscript().isBlank()) {
                sb.append(v.getTranscript()).append("\n");
                withTranscript++;
            } else {
                log.warn("[MetadataGeneration] videoId={} 无转录文本，已跳过", v.getId());
            }
        }
        if (sb.isEmpty()) {
            log.error("[MetadataGeneration] projectId={} 下所有视频均无转录文本", projectId);
            throw new IllegalStateException("No transcripts found for project " + projectId + ". Run transcription first.");
        }
        log.debug("[MetadataGeneration] 有效转录视频: {}/{}, 合并后总长度: {} chars",
                withTranscript, videos.size(), sb.length());
        return sb.toString().trim();
    }
}
