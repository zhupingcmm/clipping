package com.clipping.service.video;

import com.clipping.engine.FfprobeAnalyzer;
import com.clipping.model.entity.SourceVideo;
import com.clipping.model.enums.VideoStatus;
import com.clipping.repository.SourceVideoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoAnalysisService {

    private final SourceVideoRepository sourceVideoRepository;
    private final FfprobeAnalyzer ffprobeAnalyzer;

    @Transactional
    public void analyzeVideo(Long videoId) {
        SourceVideo video = sourceVideoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));

        log.info("Analyzing video: {}", videoId);
        video.setStatus(VideoStatus.ANALYZING);
        sourceVideoRepository.save(video);

        try {
            Map<String, Object> info = ffprobeAnalyzer.analyze(video.getFilePath());

            if (info.get("duration") != null) {
                video.setDurationMs((long) (((Double) info.get("duration")) * 1000));
            }
            if (info.get("width") != null) {
                video.setWidth((Integer) info.get("width"));
            }
            if (info.get("height") != null) {
                video.setHeight((Integer) info.get("height"));
            }
            if (info.get("fps") != null) {
                video.setFps(BigDecimal.valueOf((Double) info.get("fps")));
            }
            if (info.get("videoCodec") != null) {
                video.setCodec((String) info.get("videoCodec"));
            }
            if (info.get("formatName") != null) {
                video.setFormat((String) info.get("formatName"));
            }

            video.setStatus(VideoStatus.ANALYZED);
            sourceVideoRepository.save(video);
            log.info("Video analysis completed: {}", videoId);
        } catch (Exception e) {
            log.error("Video analysis failed: {}", videoId, e);
            video.setStatus(VideoStatus.ERROR);
            sourceVideoRepository.save(video);
            throw new RuntimeException("Video analysis failed for: " + videoId, e);
        }
    }
}
