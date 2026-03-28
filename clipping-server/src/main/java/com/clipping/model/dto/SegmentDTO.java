package com.clipping.model.dto;

import com.clipping.model.enums.SegmentType;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SegmentDTO {
    private Long id;
    private Long sourceVideoId;
    private Long startMs;
    private Long endMs;
    private SegmentType segmentType;
    private BigDecimal score;
    private String label;
    private String transcript;
    private Boolean selected;
    private Integer sortOrder;
}
