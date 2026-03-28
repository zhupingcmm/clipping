package com.clipping.model.dto;

import com.clipping.model.enums.TaskStatus;
import com.clipping.model.enums.TaskType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TaskDTO {
    private Long id;
    private Long projectId;
    private TaskType taskType;
    private TaskStatus status;
    private Integer progress;
    private String errorMessage;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
}
