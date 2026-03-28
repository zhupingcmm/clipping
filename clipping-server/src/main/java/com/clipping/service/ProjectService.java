package com.clipping.service;

import com.clipping.model.dto.CreateProjectRequest;
import com.clipping.model.dto.ProjectDTO;
import com.clipping.model.entity.Project;
import com.clipping.model.enums.ProjectStatus;
import com.clipping.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;

    @Transactional
    public ProjectDTO create(Long userId, CreateProjectRequest req) {
        Project project = Project.builder()
                .userId(userId)
                .name(req.getName())
                .description(req.getDescription())
                .templateId(req.getTemplateId())
                .status(ProjectStatus.DRAFT)
                .build();
        Project saved = projectRepository.save(project);
        log.info("Created project: {} for user: {}", saved.getId(), userId);
        return toDTO(saved);
    }

    public ProjectDTO findById(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found: " + id));
        return toDTO(project);
    }

    public List<ProjectDTO> findByUser(Long userId) {
        return projectRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public ProjectDTO update(Long id, CreateProjectRequest req) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found: " + id));
        project.setName(req.getName());
        project.setDescription(req.getDescription());
        project.setTemplateId(req.getTemplateId());
        Project saved = projectRepository.save(project);
        log.info("Updated project: {}", id);
        return toDTO(saved);
    }

    @Transactional
    public void delete(Long id) {
        projectRepository.deleteById(id);
        log.info("Deleted project: {}", id);
    }

    @Transactional
    public void updateStatus(Long id, ProjectStatus status) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found: " + id));
        project.setStatus(status);
        projectRepository.save(project);
        log.info("Updated project {} status to {}", id, status);
    }

    private ProjectDTO toDTO(Project project) {
        ProjectDTO dto = new ProjectDTO();
        dto.setId(project.getId());
        dto.setName(project.getName());
        dto.setDescription(project.getDescription());
        dto.setStatus(project.getStatus());
        dto.setTemplateId(project.getTemplateId());
        dto.setConfig(project.getConfig());
        dto.setCreatedAt(project.getCreatedAt());
        dto.setUpdatedAt(project.getUpdatedAt());
        return dto;
    }
}
