package com.clipping.service;

import com.clipping.config.StorageConfig;
import com.clipping.engine.FfprobeAnalyzer;
import com.clipping.model.dto.VideoUploadResponse;
import com.clipping.model.entity.SourceVideo;
import com.clipping.model.enums.VideoStatus;
import com.clipping.repository.SourceVideoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoService {

    private final SourceVideoRepository sourceVideoRepository;
    private final StorageConfig storageConfig;
    private final FfprobeAnalyzer ffprobeAnalyzer;

    @Transactional
    public VideoUploadResponse upload(Long projectId, MultipartFile file) throws IOException {
        String originalName = file.getOriginalFilename();
        String extension = originalName != null && originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.'))
                : ".mp4";
        String storedName = UUID.randomUUID() + extension;

        Path projectDir = storageConfig.getUploadsPath().resolve(projectId.toString());
        Files.createDirectories(projectDir);
        Path targetPath = projectDir.resolve(storedName);
        file.transferTo(targetPath.toFile());

        SourceVideo video = SourceVideo.builder()
                .projectId(projectId)
                .originalName(originalName)
                .filePath(targetPath.toString())
                .fileSize(file.getSize())
                .status(VideoStatus.UPLOADED)
                .build();
        SourceVideo saved = sourceVideoRepository.save(video);
        log.info("Uploaded video: {} for project: {}", saved.getId(), projectId);

        analyzeAsync(saved.getId(), targetPath.toString());

        return toResponse(saved);
    }

    /**
     * 异步分析视频元数据。
     *
     * <p>在视频上传完成后由 {@link #upload} 触发，运行在独立线程池（video-proc-*）中，
     * 不阻塞上传请求的响应。分析流程：
     * <ol>
     *   <li>调用 ffprobe 解析视频文件，获取时长、分辨率、帧率、编码、格式等信息。</li>
     *   <li>将解析结果回写到数据库，并将状态更新为 ANALYZED。</li>
     *   <li>若分析过程抛出异常，将状态置为 ERROR，不向外传播异常（避免线程池吞掉错误日志）。</li>
     * </ol>
     *
     * @param videoId  待分析的视频 ID，用于查询和更新数据库记录
     * @param filePath 视频文件在本地磁盘的绝对路径，传给 ffprobe
     */
    @Async
    public void analyzeAsync(Long videoId, String filePath) {
        try {
            // 调用 ffprobe 解析视频文件，返回包含媒体信息的 Map
            Map<String, Object> info = ffprobeAnalyzer.analyze(filePath);
            SourceVideo video = sourceVideoRepository.findById(videoId)
                    .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));

            // 标记为分析中，防止重复触发
            video.setStatus(VideoStatus.ANALYZING);

            // 将 ffprobe 返回的秒数转换为毫秒存储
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
            log.info("Analyzed video: {}", videoId);
        } catch (Exception e) {
            log.error("Failed to analyze video: {}", videoId, e);
            // 分析失败时将状态置为 ERROR，后续可由前端触发重试
            sourceVideoRepository.findById(videoId).ifPresent(v -> {
                v.setStatus(VideoStatus.ERROR);
                sourceVideoRepository.save(v);
            });
        }
    }

    public List<VideoUploadResponse> findByProject(Long projectId) {
        return sourceVideoRepository.findByProjectId(projectId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void delete(Long videoId) {
        SourceVideo video = sourceVideoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));
        try {
            Files.deleteIfExists(Path.of(video.getFilePath()));
        } catch (IOException e) {
            log.warn("Failed to delete video file: {}", video.getFilePath(), e);
        }
        sourceVideoRepository.deleteById(videoId);
        log.info("Deleted video: {}", videoId);
    }

    public Path getFilePath(Long videoId) {
        SourceVideo video = sourceVideoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));
        return Path.of(video.getFilePath());
    }

    /**
     * Returns the transcript SRT converted to WebVTT format.
     * Throws {@link RuntimeException} with 404 hint when no transcript exists yet.
     */
    public String getSubtitleVtt(Long videoId) {
        SourceVideo video = sourceVideoRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));
        if (video.getTranscriptSrt() == null || video.getTranscriptSrt().isBlank()) {
            throw new RuntimeException("NO_TRANSCRIPT");
        }
        return srtToVtt(video.getTranscriptSrt());
    }

    /** Converts SRT format to WebVTT (HTML5 &lt;track&gt; compatible). */
    private String srtToVtt(String srt) {
        // WebVTT uses "." as millisecond separator instead of SRT's ","
        return "WEBVTT\n\n" + srt.replace(",", ".");
    }

    private VideoUploadResponse toResponse(SourceVideo video) {
        VideoUploadResponse response = new VideoUploadResponse();
        response.setId(video.getId());
        response.setOriginalName(video.getOriginalName());
        response.setFilePath(video.getFilePath());
        response.setFileSize(video.getFileSize());
        response.setDurationMs(video.getDurationMs());
        response.setWidth(video.getWidth());
        response.setHeight(video.getHeight());
        response.setStatus(video.getStatus());
        response.setHasTranscript(video.getTranscript() != null && !video.getTranscript().isBlank());
        return response;
    }
}
