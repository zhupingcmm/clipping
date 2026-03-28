package com.clipping.repository;

import com.clipping.model.entity.EditingTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EditingTemplateRepository extends JpaRepository<EditingTemplate, Long> {
    List<EditingTemplate> findByUserId(Long userId);
    List<EditingTemplate> findByIsSystemTrue();
    List<EditingTemplate> findByCategory(String category);
}
