package com.clipping.service;

import com.clipping.model.entity.OutputVideo;
import com.clipping.repository.OutputVideoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutputService {

    private final OutputVideoRepository outputVideoRepository;

    public List<OutputVideo> findByProject(Long projectId) {
        return outputVideoRepository.findByProjectId(projectId);
    }

    public Path getFilePath(Long outputId) {
        OutputVideo video = outputVideoRepository.findById(outputId)
                .orElseThrow(() -> new RuntimeException("Output video not found: " + outputId));
        return Path.of(video.getFilePath());
    }

    public OutputVideo save(OutputVideo video) {
        OutputVideo saved = outputVideoRepository.save(video);
        log.info("Saved output video: {} for project: {}", saved.getId(), saved.getProjectId());
        return saved;
    }
}
