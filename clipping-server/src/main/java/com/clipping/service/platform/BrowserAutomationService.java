package com.clipping.service.platform;

import com.clipping.model.entity.OutputVideo;
import com.clipping.model.entity.PlatformAccount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class BrowserAutomationService {

    public boolean uploadViaPlaywright(String url, OutputVideo video, PlatformAccount account) {
        log.info("BrowserAutomationService: uploading video {} to {} via Playwright for account {}",
                video.getId(), url, account.getAccountName());
        return false;
    }
}
