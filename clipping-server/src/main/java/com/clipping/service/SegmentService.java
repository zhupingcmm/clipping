package com.clipping.service;

import com.clipping.model.dto.SegmentDTO;
import com.clipping.model.entity.VideoSegment;
import com.clipping.repository.VideoSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SegmentService {

    private final VideoSegmentRepository videoSegmentRepository;

    public List<SegmentDTO> findByVideo(Long videoId) {
        return videoSegmentRepository.findBySourceVideoIdOrderBySortOrder(videoId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<SegmentDTO> findSelected(Long videoId) {
        return videoSegmentRepository.findBySourceVideoIdAndSelectedTrue(videoId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public void updateSelection(Long segmentId, boolean selected) {
        VideoSegment segment = videoSegmentRepository.findById(segmentId)
                .orElseThrow(() -> new RuntimeException("Segment not found: " + segmentId));
        segment.setSelected(selected);
        videoSegmentRepository.save(segment);
        log.info("Updated segment {} selection to {}", segmentId, selected);
    }

    @Transactional
    public void updateSortOrder(Long segmentId, int sortOrder) {
        VideoSegment segment = videoSegmentRepository.findById(segmentId)
                .orElseThrow(() -> new RuntimeException("Segment not found: " + segmentId));
        segment.setSortOrder(sortOrder);
        videoSegmentRepository.save(segment);
        log.info("Updated segment {} sort order to {}", segmentId, sortOrder);
    }

    @Transactional
    public void batchUpdate(List<SegmentDTO> segments) {
        for (SegmentDTO dto : segments) {
            VideoSegment segment = videoSegmentRepository.findById(dto.getId())
                    .orElseThrow(() -> new RuntimeException("Segment not found: " + dto.getId()));
            segment.setSelected(dto.getSelected());
            segment.setSortOrder(dto.getSortOrder());
            segment.setLabel(dto.getLabel());
            videoSegmentRepository.save(segment);
        }
        log.info("Batch updated {} segments", segments.size());
    }

    private SegmentDTO toDTO(VideoSegment segment) {
        SegmentDTO dto = new SegmentDTO();
        dto.setId(segment.getId());
        dto.setSourceVideoId(segment.getSourceVideoId());
        dto.setStartMs(segment.getStartMs());
        dto.setEndMs(segment.getEndMs());
        dto.setSegmentType(segment.getSegmentType());
        dto.setScore(segment.getScore());
        dto.setLabel(segment.getLabel());
        dto.setTranscript(segment.getTranscript());
        dto.setSelected(segment.getSelected());
        dto.setSortOrder(segment.getSortOrder());
        return dto;
    }
}
