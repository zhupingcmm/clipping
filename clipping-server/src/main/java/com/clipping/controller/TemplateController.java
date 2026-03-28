package com.clipping.controller;

import com.clipping.model.entity.EditingTemplate;
import com.clipping.service.TemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @GetMapping
    public ResponseEntity<List<EditingTemplate>> list() {
        List<EditingTemplate> templates = templateService.findAll();
        return ResponseEntity.ok(templates);
    }

    @PostMapping
    public ResponseEntity<EditingTemplate> create(@RequestBody EditingTemplate template) {
        EditingTemplate saved = templateService.create(template);
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EditingTemplate> update(@PathVariable Long id, @RequestBody EditingTemplate template) {
        EditingTemplate updated = templateService.update(id, template);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        templateService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
