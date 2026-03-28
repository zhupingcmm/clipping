package com.clipping.repository;

import com.clipping.model.entity.ProcessingTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ProcessingTaskRepository extends JpaRepository<ProcessingTask, Long> {
    List<ProcessingTask> findByProjectId(Long projectId);
    List<ProcessingTask> findByStatus(String status);
    List<ProcessingTask> findByProjectIdAndTaskType(Long projectId, String taskType);
    List<ProcessingTask> findByStatusIn(Collection<String> statuses);
}
