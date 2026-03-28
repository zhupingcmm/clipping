package com.clipping.service.platform;

import com.clipping.model.dto.UploadRequest;
import com.clipping.model.entity.UploadRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
public class PlatformUploadService {

    public List<UploadRecord> upload(UploadRequest request) {
        log.info("PlatformUploadService: uploading output video {} to {} platform accounts",
                request.getOutputVideoId(), request.getPlatformAccountIds().size());
        return Collections.emptyList();
    }
}
