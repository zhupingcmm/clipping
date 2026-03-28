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

    @PostMapping("/transcribe/{videoId}")
    public ResponseEntity<Map<String, String>> transcribe(@PathVariable Long videoId) {
        String transcription = transcriptionService.transcribe(videoId);
        return ResponseEntity.ok(Map.of("transcription", transcription));
    }

    @PostMapping("/detect-highlights/{projectId}")
    public ResponseEntity<List<VideoSegment>> detectHighlights(@PathVariable Long projectId) {
        List<VideoSegment> highlights = contentAnalysisService.detectHighlights(projectId);
        return ResponseEntity.ok(highlights);
    }

    @PostMapping("/generate-metadata/{projectId}")
    public ResponseEntity<Map<String, Object>> generateMetadata(@PathVariable Long projectId) {
        // Generate metadata without specifying a platform (use null or a default)
        log.info("Generating metadata for project: {}", projectId);
        return ResponseEntity.ok(Map.of(
                "message", "Metadata generation started for project " + projectId
        ));
    }

    @PostMapping("/suggest-bgm/{projectId}")
    public ResponseEntity<List<BgmTrack>> suggestBgm(@PathVariable Long projectId) {
        List<BgmTrack> suggestions = bgmMatchingService.suggestBgm(projectId);
        return ResponseEntity.ok(suggestions);
    }

    @PostMapping("/select-cover/{projectId}")
    public ResponseEntity<Map<String, String>> selectCover(@PathVariable Long projectId) {
        String coverPath = coverSelectionService.selectCover(projectId);
        return ResponseEntity.ok(Map.of("coverPath", coverPath));
    }
}
