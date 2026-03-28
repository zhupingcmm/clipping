package com.clipping.repository;

import com.clipping.model.entity.SourceVideo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SourceVideoRepository extends JpaRepository<SourceVideo, Long> {
    List<SourceVideo> findByProjectId(Long projectId);
    List<SourceVideo> findByProjectIdAndStatus(Long projectId, String status);
}
