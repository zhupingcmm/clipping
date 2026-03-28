package com.clipping.service.platform;

import com.clipping.model.entity.OutputVideo;
import com.clipping.model.entity.PlatformAccount;
import com.clipping.model.entity.UploadRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class XiaohongshuUploadService {

    public UploadRecord upload(OutputVideo video, PlatformAccount account) {
        log.info("XiaohongshuUploadService: uploading video {} to account {}", video.getId(), account.getAccountName());
        return null;
    }
}
