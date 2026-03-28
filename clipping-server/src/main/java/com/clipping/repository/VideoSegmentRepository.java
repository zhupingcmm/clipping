package com.clipping.repository;

import com.clipping.model.entity.VideoSegment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VideoSegmentRepository extends JpaRepository<VideoSegment, Long> {
    List<VideoSegment> findBySourceVideoId(Long sourceVideoId);
    List<VideoSegment> findBySourceVideoIdAndSelectedTrue(Long sourceVideoId);
    List<VideoSegment> findBySourceVideoIdOrderBySortOrder(Long sourceVideoId);
}
