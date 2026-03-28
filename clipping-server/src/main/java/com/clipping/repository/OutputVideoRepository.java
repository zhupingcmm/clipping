package com.clipping.repository;

import com.clipping.model.entity.OutputVideo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutputVideoRepository extends JpaRepository<OutputVideo, Long> {
    List<OutputVideo> findByProjectId(Long projectId);
    List<OutputVideo> findByProjectIdAndPlatform(Long projectId, String platform);
}
