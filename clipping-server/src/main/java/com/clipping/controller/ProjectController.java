package com.clipping.controller;

import com.clipping.model.dto.CreateProjectRequest;
import com.clipping.model.dto.ProjectDTO;
import com.clipping.service.ProjectService;
import com.clipping.service.video.VideoProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final VideoProcessingService videoProcessingService;

    @PostMapping
    public ResponseEntity<ProjectDTO> create(@RequestBody CreateProjectRequest request) {
        Long userId = 1L; // TODO: get from security context
        ProjectDTO project = projectService.create(userId, request);
        return ResponseEntity.ok(project);
    }

    @GetMapping
    public ResponseEntity<List<ProjectDTO>> list() {
        Long userId = 1L; // TODO: get from security context
        List<ProjectDTO> projects = projectService.findByUser(userId);
        return ResponseEntity.ok(projects);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectDTO> get(@PathVariable Long id) {
        ProjectDTO project = projectService.findById(id);
        return ResponseEntity.ok(project);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectDTO> update(@PathVariable Long id, @RequestBody CreateProjectRequest request) {
        ProjectDTO project = projectService.update(id, request);
        return ResponseEntity.ok(project);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        projectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/process")
    public ResponseEntity<Map<String, String>> process(@PathVariable Long id) {
        log.info("Starting processing for project: {}", id);
        videoProcessingService.processProject(id);
        return ResponseEntity.ok(Map.of("message", "Processing started for project " + id));
    }
}
