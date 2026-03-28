package com.clipping.engine;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
public class FfprobeAnalyzer {

    @Value("${clipping.ffmpeg.ffprobe-path:ffprobe}")
    private String ffprobePath;

    private final Gson gson = new Gson();

    /**
     * 调用 ffprobe 解析媒体文件，提取视频/音频元数据。
     *
     * <p>执行的 ffprobe 命令等价于：
     * <pre>
     *   ffprobe -v quiet -print_format json -show_format -show_streams &lt;filePath&gt;
     * </pre>
     *
     * <p>返回的 Map 包含以下键（值为 null 表示无法获取）：
     * <ul>
     *   <li>{@code duration}      — 视频总时长，单位：秒（Double）</li>
     *   <li>{@code fileSize}      — 文件大小，单位：字节（Long）</li>
     *   <li>{@code formatName}    — 封装格式简称，如 "mov,mp4,m4a,3gp,3g2,mj2"（String）</li>
     *   <li>{@code formatLongName}— 封装格式全称（String）</li>
     *   <li>{@code videoCodec}    — 视频编码，如 "h264"（String）</li>
     *   <li>{@code width}         — 视频宽度，单位：像素（Integer）</li>
     *   <li>{@code height}        — 视频高度，单位：像素（Integer）</li>
     *   <li>{@code fps}           — 视频帧率，由 r_frame_rate 字段解析（Double）</li>
     *   <li>{@code audioCodec}    — 音频编码，如 "aac"（String）</li>
     *   <li>{@code sampleRate}    — 音频采样率，单位：Hz（Integer）</li>
     *   <li>{@code channels}      — 音频声道数（Integer）</li>
     * </ul>
     *
     * @param filePath 媒体文件在本地磁盘的绝对路径
     * @return 包含媒体元数据的 Map，仅包含成功解析的字段
     * @throws RuntimeException ffprobe 执行超时（30 秒）、退出码非 0 或解析失败时抛出
     */
    public Map<String, Object> analyze(String filePath) {
        log.info("Analyzing media file: {}", filePath);

        try {
            // 构造 ffprobe 命令：静默模式 + JSON 输出 + 容器信息 + 流信息
            List<String> command = List.of(
                    ffprobePath,
                    "-v", "quiet",
                    "-print_format", "json",
                    "-show_format",
                    "-show_streams",
                    filePath
            );

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            // stderr 不合并到 stdout，避免污染 JSON 输出
            processBuilder.redirectErrorStream(false);

            Process process = processBuilder.start();

            // 读取 ffprobe 的 JSON 输出
            String output;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                output = reader.lines().collect(Collectors.joining("\n"));
            }

            // 最多等待 30 秒，超时则强制终止进程
            boolean completed = process.waitFor(30, TimeUnit.SECONDS);
            if (!completed) {
                process.destroyForcibly();
                throw new RuntimeException("ffprobe timed out for file: " + filePath);
            }

            if (process.exitValue() != 0) {
                throw new RuntimeException("ffprobe failed with exit code " + process.exitValue());
            }

            // 将 JSON 字符串反序列化为原始 Map，再提取所需字段
            Type mapType = new TypeToken<Map<String, Object>>() {}.getType();
            Map<String, Object> rawResult = gson.fromJson(output, mapType);

            return extractMediaInfo(rawResult);

        } catch (Exception e) {
            log.error("Failed to analyze media file: {}", filePath, e);
            throw new RuntimeException("Media analysis failed for: " + filePath, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractMediaInfo(Map<String, Object> raw) {
        Map<String, Object> info = new HashMap<>();

        // Extract format info
        Map<String, Object> format = (Map<String, Object>) raw.get("format");
        if (format != null) {
            info.put("duration", parseDouble(format.get("duration")));
            info.put("fileSize", parseLong(format.get("size")));
            info.put("formatName", format.get("format_name"));
            info.put("formatLongName", format.get("format_long_name"));
        }

        // Extract stream info (first video and audio streams)
        List<Map<String, Object>> streams = (List<Map<String, Object>>) raw.get("streams");
        if (streams != null) {
            for (Map<String, Object> stream : streams) {
                String codecType = (String) stream.get("codec_type");

                if ("video".equals(codecType) && !info.containsKey("videoCodec")) {
                    info.put("videoCodec", stream.get("codec_name"));
                    info.put("width", parseInteger(stream.get("width")));
                    info.put("height", parseInteger(stream.get("height")));
                    info.put("fps", parseFps(stream.get("r_frame_rate")));
                } else if ("audio".equals(codecType) && !info.containsKey("audioCodec")) {
                    info.put("audioCodec", stream.get("codec_name"));
                    info.put("sampleRate", parseInteger(stream.get("sample_rate")));
                    info.put("channels", parseInteger(stream.get("channels")));
                }
            }
        }

        return info;
    }

    private Double parseDouble(Object value) {
        if (value == null) return null;
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long parseLong(Object value) {
        if (value == null) return null;
        try {
            return Long.parseLong(value.toString().split("\\.")[0]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInteger(Object value) {
        if (value == null) return null;
        try {
            return Integer.parseInt(value.toString().split("\\.")[0]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double parseFps(Object value) {
        if (value == null) return null;
        String fpsStr = value.toString();
        try {
            if (fpsStr.contains("/")) {
                String[] parts = fpsStr.split("/");
                double numerator = Double.parseDouble(parts[0]);
                double denominator = Double.parseDouble(parts[1]);
                return denominator == 0 ? null : Math.round(numerator / denominator * 100.0) / 100.0;
            }
            return Double.parseDouble(fpsStr);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
