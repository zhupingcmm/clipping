package com.clipping.controller;

import com.clipping.model.entity.BgmTrack;
import com.clipping.model.entity.VideoSegment;
import com.clipping.service.ai.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiDirectorController {

    private final AiDirectorService aiDirectorService;
    private final TranscriptionService transcriptionService;
    private final ContentAnalysisService contentAnalysisService;
    private final BgmMatchingService bgmMatchingService;
    private final CoverSelectionService coverSelectionService;
    private final SceneDetectionService sceneDetectionService;

    @PostMapping("/transcribe/{videoId}")
    public ResponseEntity<Map<String, String>> transcribe(@PathVariable Long videoId) {
        log.info("[API] POST /api/ai/transcribe/{} 收到请求", videoId);
        long start = System.currentTimeMillis();
        String transcription = transcriptionService.transcribe(videoId);
        log.info("[API] POST /api/ai/transcribe/{} 完成, 耗时: {} ms, 转录: {} chars",
                videoId, System.currentTimeMillis() - start, transcription.length());
        return ResponseEntity.ok(Map.of("transcription", transcription));
    }

    @PostMapping("/detect-highlights/{projectId}")
    public ResponseEntity<List<VideoSegment>> detectHighlights(@PathVariable Long projectId) {
        log.info("[API] POST /api/ai/detect-highlights/{} 收到请求", projectId);
        long start = System.currentTimeMillis();
        List<VideoSegment> highlights = contentAnalysisService.detectHighlights(projectId);
        log.info("[API] POST /api/ai/detect-highlights/{} 完成, 耗时: {} ms, 返回 {} 个片段",
                projectId, System.currentTimeMillis() - start, highlights.size());
        return ResponseEntity.ok(highlights);
    }

    @PostMapping("/generate-metadata/{projectId}")
    public ResponseEntity<Map<String, Object>> generateMetadata(@PathVariable Long projectId) {
        log.info("[API] POST /api/ai/generate-metadata/{} 收到请求", projectId);
        return ResponseEntity.ok(Map.of(
                "message", "Metadata generation started for project " + projectId
        ));
    }

    @PostMapping("/suggest-bgm/{projectId}")
    public ResponseEntity<List<BgmTrack>> suggestBgm(@PathVariable Long projectId) {
        log.info("[API] POST /api/ai/suggest-bgm/{} 收到请求", projectId);
        long start = System.currentTimeMillis();
        List<BgmTrack> suggestions = bgmMatchingService.suggestBgm(projectId);
        log.info("[API] POST /api/ai/suggest-bgm/{} 完成, 耗时: {} ms, 返回 {} 条推荐",
                projectId, System.currentTimeMillis() - start, suggestions.size());
        return ResponseEntity.ok(suggestions);
    }

    @PostMapping("/select-cover/{projectId}")
    public ResponseEntity<Map<String, String>> selectCover(@PathVariable Long projectId) {
        log.info("[API] POST /api/ai/select-cover/{} 收到请求", projectId);
        long start = System.currentTimeMillis();
        String coverPath = coverSelectionService.selectCover(projectId);
        log.info("[API] POST /api/ai/select-cover/{} 完成, 耗时: {} ms, 封面路径: {}",
                projectId, System.currentTimeMillis() - start, coverPath);
        return ResponseEntity.ok(Map.of("coverPath", coverPath));
    }

    @PostMapping("/detect-scenes/{videoId}")
    public ResponseEntity<Void> detectScenes(@PathVariable Long videoId) {
        log.info("[API] POST /api/ai/detect-scenes/{} 收到请求，异步执行", videoId);
        sceneDetectionService.detectScenesAsync(videoId);
        return ResponseEntity.accepted().build();
    }
}
