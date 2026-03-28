package com.clipping.controller;

import com.clipping.model.entity.OutputVideo;
import com.clipping.service.OutputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourceRegion;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/projects/{projectId}/outputs")
@RequiredArgsConstructor
public class OutputController {

    private final OutputService outputService;

    @GetMapping
    public ResponseEntity<List<OutputVideo>> list(@PathVariable Long projectId) {
        List<OutputVideo> outputs = outputService.findByProject(projectId);
        return ResponseEntity.ok(outputs);
    }

    @GetMapping("/{id}/stream")
    public ResponseEntity<ResourceRegion> stream(@PathVariable Long projectId,
                                                  @PathVariable Long id,
                                                  @RequestHeader HttpHeaders headers) throws IOException {
        Path filePath = outputService.getFilePath(id);
        Resource resource = new FileSystemResource(filePath);
        long fileLength = Files.size(filePath);

        long chunkSize = 1024 * 1024; // 1MB chunks
        List<HttpRange> ranges = headers.getRange();

        ResourceRegion region;
        if (ranges.isEmpty()) {
            long rangeLength = Math.min(chunkSize, fileLength);
            region = new ResourceRegion(resource, 0, rangeLength);
        } else {
            HttpRange range = ranges.get(0);
            long start = range.getRangeStart(fileLength);
            long end = range.getRangeEnd(fileLength);
            long rangeLength = Math.min(chunkSize, end - start + 1);
            region = new ResourceRegion(resource, start, rangeLength);
        }

        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                .contentType(MediaType.parseMediaType("video/mp4"))
                .body(region);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long projectId,
                                              @PathVariable Long id) throws IOException {
        Path filePath = outputService.getFilePath(id);
        Resource resource = new FileSystemResource(filePath);
        String filename = filePath.getFileName().toString();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentLength(Files.size(filePath))
                .body(resource);
    }

    @PostMapping("/render")
    public ResponseEntity<Map<String, String>> render(@PathVariable Long projectId) {
        log.info("Render triggered for project: {}", projectId);
        // TODO: implement render pipeline
        return ResponseEntity.ok(Map.of("message", "Render started for project " + projectId));
    }

    @PostMapping("/adapt")
    public ResponseEntity<Map<String, String>> adapt(@PathVariable Long projectId) {
        log.info("Platform adaptation triggered for project: {}", projectId);
        // TODO: implement platform adaptation
        return ResponseEntity.ok(Map.of("message", "Platform adaptation started for project " + projectId));
    }
}
