package com.clipping.controller;

import com.clipping.model.dto.SegmentDTO;
import com.clipping.service.SegmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/projects/{projectId}/segments")
@RequiredArgsConstructor
public class SegmentController {

    private final SegmentService segmentService;

    @GetMapping
    public ResponseEntity<List<SegmentDTO>> list(@PathVariable Long projectId,
                                                  @RequestParam Long videoId) {
        List<SegmentDTO> segments = segmentService.findByVideo(videoId);
        return ResponseEntity.ok(segments);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateSelection(@PathVariable Long projectId,
                                                 @PathVariable Long id,
                                                 @RequestBody Map<String, Boolean> body) {
        Boolean selected = body.get("selected");
        segmentService.updateSelection(id, selected != null && selected);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/batch")
    public ResponseEntity<Void> batchUpdate(@PathVariable Long projectId,
                                             @RequestBody List<SegmentDTO> segments) {
        segmentService.batchUpdate(segments);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/auto-select")
    public ResponseEntity<Map<String, String>> autoSelect(@PathVariable Long projectId) {
        log.info("Auto-select triggered for project: {}", projectId);
        // TODO: implement AI auto-select
        return ResponseEntity.ok(Map.of("message", "Auto-select started for project " + projectId));
    }
}
