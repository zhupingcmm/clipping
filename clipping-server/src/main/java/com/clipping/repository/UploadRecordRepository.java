package com.clipping.repository;

import com.clipping.model.entity.UploadRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UploadRecordRepository extends JpaRepository<UploadRecord, Long> {
    List<UploadRecord> findByProjectId(Long projectId);
    List<UploadRecord> findByPlatformAccountId(Long platformAccountId);
    List<UploadRecord> findByStatus(String status);
    List<UploadRecord> findByOutputVideoId(Long outputVideoId);
}
