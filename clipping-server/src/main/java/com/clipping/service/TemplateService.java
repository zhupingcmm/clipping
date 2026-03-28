package com.clipping.service;

import com.clipping.model.entity.EditingTemplate;
import com.clipping.repository.EditingTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateService {

    private final EditingTemplateRepository editingTemplateRepository;

    public List<EditingTemplate> findAll() {
        return editingTemplateRepository.findAll();
    }

    public List<EditingTemplate> findSystemTemplates() {
        return editingTemplateRepository.findByIsSystemTrue();
    }

    public EditingTemplate findById(Long id) {
        return editingTemplateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Template not found: " + id));
    }

    @Transactional
    public EditingTemplate create(EditingTemplate template) {
        EditingTemplate saved = editingTemplateRepository.save(template);
        log.info("Created template: {}", saved.getId());
        return saved;
    }

    @Transactional
    public EditingTemplate update(Long id, EditingTemplate template) {
        EditingTemplate existing = editingTemplateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Template not found: " + id));
        existing.setName(template.getName());
        existing.setDescription(template.getDescription());
        existing.setCategory(template.getCategory());
        existing.setConfig(template.getConfig());
        EditingTemplate saved = editingTemplateRepository.save(existing);
        log.info("Updated template: {}", id);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        editingTemplateRepository.deleteById(id);
        log.info("Deleted template: {}", id);
    }
}
