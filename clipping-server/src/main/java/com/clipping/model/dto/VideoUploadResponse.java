package com.clipping.model.dto;

import com.clipping.model.enums.VideoStatus;
import lombok.Data;

@Data
public class VideoUploadResponse {
    private Long id;
    private String originalName;
    private String filePath;
    private Long fileSize;
    private Long durationMs;
    private Integer width;
    private Integer height;
    private VideoStatus status;
    private boolean hasTranscript;
}
