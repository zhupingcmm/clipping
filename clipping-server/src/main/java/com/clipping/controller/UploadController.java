package com.clipping.controller;

import com.clipping.model.dto.UploadRequest;
import com.clipping.model.entity.UploadRecord;
import com.clipping.repository.UploadRecordRepository;
import com.clipping.service.platform.PlatformUploadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {

    private final PlatformUploadService platformUploadService;
    private final UploadRecordRepository uploadRecordRepository;

    @PostMapping
    public ResponseEntity<List<UploadRecord>> upload(@RequestBody UploadRequest request) {
        List<UploadRecord> records = platformUploadService.upload(request);
        return ResponseEntity.ok(records);
    }

    @GetMapping("/records")
    public ResponseEntity<List<UploadRecord>> listRecords() {
        List<UploadRecord> records = uploadRecordRepository.findAll();
        return ResponseEntity.ok(records);
    }

    @PostMapping("/records/{id}/retry")
    public ResponseEntity<Map<String, String>> retryUpload(@PathVariable Long id) {
        log.info("Retrying upload for record: {}", id);
        // TODO: implement retry logic
        return ResponseEntity.ok(Map.of("message", "Retry started for upload record " + id));
    }
}
