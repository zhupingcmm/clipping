package com.clipping.controller;

import com.clipping.model.dto.VideoUploadResponse;
import com.clipping.service.VideoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourceRegion;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/projects/{projectId}/videos")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;

    @PostMapping
    public ResponseEntity<VideoUploadResponse> upload(@PathVariable Long projectId,
                                                       @RequestParam("file") MultipartFile file) throws IOException {
        VideoUploadResponse response = videoService.upload(projectId, file);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<VideoUploadResponse>> list(@PathVariable Long projectId) {
        List<VideoUploadResponse> videos = videoService.findByProject(projectId);
        return ResponseEntity.ok(videos);
    }

    @DeleteMapping("/{videoId}")
    public ResponseEntity<Void> delete(@PathVariable Long projectId, @PathVariable Long videoId) {
        videoService.delete(videoId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{videoId}/stream")
    public ResponseEntity<ResourceRegion> stream(@PathVariable Long projectId,
                                                  @PathVariable Long videoId,
                                                  @RequestHeader HttpHeaders headers) throws IOException {
        Path filePath = videoService.getFilePath(videoId);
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

    /**
     * Returns the WebVTT subtitle file for the video's transcript.
     * 404 if no transcript has been generated yet.
     */
    @GetMapping(value = "/{videoId}/subtitle", produces = "text/vtt;charset=UTF-8")
    public ResponseEntity<String> subtitle(@PathVariable Long projectId,
                                            @PathVariable Long videoId) {
        try {
            String vtt = videoService.getSubtitleVtt(videoId);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                    .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                    .body(vtt);
        } catch (RuntimeException e) {
            if ("NO_TRANSCRIPT".equals(e.getMessage())) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @PostMapping("/{videoId}/analyze")
    public ResponseEntity<Map<String, String>> analyze(@PathVariable Long projectId,
                                                        @PathVariable Long videoId) {
        Path filePath = videoService.getFilePath(videoId);
        videoService.analyzeAsync(videoId, filePath.toString());
        return ResponseEntity.ok(Map.of("message", "Analysis started for video " + videoId));
    }
}
