package com.clipping.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class UploadRequest {
    private Long projectId;
    private Long outputVideoId;
    private List<Long> platformAccountIds;
}
