package com.clipping.controller;

import com.clipping.model.dto.TaskDTO;
import com.clipping.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    public ResponseEntity<List<TaskDTO>> list(@RequestParam(required = false) Long projectId) {
        if (projectId != null) {
            return ResponseEntity.ok(taskService.findByProject(projectId));
        }
        // When no projectId filter, return all tasks
        // TaskService doesn't have findAll, so we require projectId for now
        log.warn("Listing all tasks without projectId filter is not yet supported, returning empty");
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskDTO> get(@PathVariable Long id) {
        TaskDTO task = taskService.findById(id);
        return ResponseEntity.ok(task);
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<TaskDTO> retry(@PathVariable Long id) {
        TaskDTO task = taskService.retry(id);
        return ResponseEntity.ok(task);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable Long id) {
        taskService.cancel(id);
        return ResponseEntity.ok().build();
    }
}
