package com.clipping.service;

import com.clipping.config.StorageConfig;
import com.clipping.model.entity.BgmTrack;
import com.clipping.repository.BgmTrackRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BgmService {

    private final BgmTrackRepository bgmTrackRepository;
    private final StorageConfig storageConfig;

    public List<BgmTrack> findAll() {
        return bgmTrackRepository.findAll();
    }

    public List<BgmTrack> findByMood(String mood) {
        return bgmTrackRepository.findByMood(mood);
    }

    @Transactional
    public BgmTrack upload(MultipartFile file, BgmTrack metadata) throws IOException {
        String originalName = file.getOriginalFilename();
        String extension = originalName != null && originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.'))
                : ".mp3";
        String storedName = UUID.randomUUID() + extension;

        Path bgmDir = storageConfig.getBgmPath();
        Files.createDirectories(bgmDir);
        Path targetPath = bgmDir.resolve(storedName);
        file.transferTo(targetPath.toFile());

        metadata.setFilePath(targetPath.toString());
        BgmTrack saved = bgmTrackRepository.save(metadata);
        log.info("Uploaded BGM track: {}", saved.getId());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        BgmTrack track = bgmTrackRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("BGM track not found: " + id));
        try {
            Files.deleteIfExists(Path.of(track.getFilePath()));
        } catch (IOException e) {
            log.warn("Failed to delete BGM file: {}", track.getFilePath(), e);
        }
        bgmTrackRepository.deleteById(id);
        log.info("Deleted BGM track: {}", id);
    }

    public Path getFilePath(Long id) {
        BgmTrack track = bgmTrackRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("BGM track not found: " + id));
        return Path.of(track.getFilePath());
    }
}
