package com.clipping.repository;

import com.clipping.model.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByUserId(Long userId);
    List<Project> findByStatus(String status);
    List<Project> findByUserIdOrderByCreatedAtDesc(Long userId);
}
