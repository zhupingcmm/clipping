package com.clipping.controller;

import com.clipping.model.entity.BgmTrack;
import com.clipping.service.BgmService;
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

@Slf4j
@RestController
@RequestMapping("/api/bgm")
@RequiredArgsConstructor
public class BgmController {

    private final BgmService bgmService;

    @GetMapping
    public ResponseEntity<List<BgmTrack>> list(@RequestParam(required = false) String mood) {
        List<BgmTrack> tracks;
        if (mood != null && !mood.isBlank()) {
            tracks = bgmService.findByMood(mood);
        } else {
            tracks = bgmService.findAll();
        }
        return ResponseEntity.ok(tracks);
    }

    @PostMapping
    public ResponseEntity<BgmTrack> upload(@RequestParam("file") MultipartFile file,
                                            @RequestParam(required = false) String name,
                                            @RequestParam(required = false) String mood,
                                            @RequestParam(required = false) String genre) throws IOException {
        BgmTrack metadata = BgmTrack.builder()
                .name(name != null ? name : file.getOriginalFilename())
                .mood(mood)
                .genre(genre)
                .build();
        BgmTrack saved = bgmService.upload(file, metadata);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        bgmService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/stream")
    public ResponseEntity<ResourceRegion> stream(@PathVariable Long id,
                                                  @RequestHeader HttpHeaders headers) throws IOException {
        Path filePath = bgmService.getFilePath(id);
        Resource resource = new FileSystemResource(filePath);
        long fileLength = Files.size(filePath);

        long chunkSize = 512 * 1024; // 512KB chunks for audio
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
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .body(region);
    }
}
