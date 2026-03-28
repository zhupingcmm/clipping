package com.clipping.service;

import com.clipping.model.dto.TaskDTO;
import com.clipping.model.entity.ProcessingTask;
import com.clipping.model.enums.TaskStatus;
import com.clipping.model.enums.TaskType;
import com.clipping.repository.ProcessingTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskService {

    private final ProcessingTaskRepository processingTaskRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TaskDTO create(Long projectId, TaskType type, String inputParams) {
        ProcessingTask task = ProcessingTask.builder()
                .projectId(projectId)
                .taskType(type)
                .status(TaskStatus.PENDING)
                .priority(0)
                .progress(0)
                .inputParams(inputParams)
                .retryCount(0)
                .maxRetries(3)
                .build();
        ProcessingTask saved = processingTaskRepository.save(task);
        log.info("Created task: {} type: {} for project: {}", saved.getId(), type, projectId);
        return toDTO(saved);
    }

    public TaskDTO findById(Long id) {
        ProcessingTask task = processingTaskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found: " + id));
        return toDTO(task);
    }

    public List<TaskDTO> findByProject(Long projectId) {
        return processingTaskRepository.findByProjectId(projectId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public void updateStatus(Long id, TaskStatus status) {
        ProcessingTask task = processingTaskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found: " + id));
        task.setStatus(status);
        if (status == TaskStatus.RUNNING) {
            task.setStartedAt(LocalDateTime.now());
        } else if (status == TaskStatus.COMPLETED || status == TaskStatus.FAILED) {
            task.setCompletedAt(LocalDateTime.now());
        }
        processingTaskRepository.save(task);
        log.info("Updated task {} status to {}", id, status);
    }

    @Transactional
    public void updateProgress(Long id, int progress) {
        ProcessingTask task = processingTaskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found: " + id));
        task.setProgress(progress);
        processingTaskRepository.save(task);
    }

    @Transactional
    public TaskDTO retry(Long id) {
        ProcessingTask task = processingTaskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found: " + id));
        if (task.getRetryCount() >= task.getMaxRetries()) {
            throw new RuntimeException("Max retries exceeded for task: " + id);
        }
        task.setStatus(TaskStatus.PENDING);
        task.setRetryCount(task.getRetryCount() + 1);
        task.setProgress(0);
        task.setErrorMessage(null);
        task.setStartedAt(null);
        task.setCompletedAt(null);
        ProcessingTask saved = processingTaskRepository.save(task);
        log.info("Retrying task: {} (attempt {})", id, saved.getRetryCount());
        return toDTO(saved);
    }

    @Transactional
    public void cancel(Long id) {
        ProcessingTask task = processingTaskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found: " + id));
        task.setStatus(TaskStatus.CANCELLED);
        task.setCompletedAt(LocalDateTime.now());
        processingTaskRepository.save(task);
        log.info("Cancelled task: {}", id);
    }

    private TaskDTO toDTO(ProcessingTask task) {
        TaskDTO dto = new TaskDTO();
        dto.setId(task.getId());
        dto.setProjectId(task.getProjectId());
        dto.setTaskType(task.getTaskType());
        dto.setStatus(task.getStatus());
        dto.setProgress(task.getProgress());
        dto.setErrorMessage(task.getErrorMessage());
        dto.setStartedAt(task.getStartedAt());
        dto.setCompletedAt(task.getCompletedAt());
        dto.setCreatedAt(task.getCreatedAt());
        return dto;
    }
}
