package com.clipping.model.dto;

import com.clipping.model.enums.ProjectStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ProjectDTO {
    private Long id;
    private String name;
    private String description;
    private ProjectStatus status;
    private Long templateId;
    private String config;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
