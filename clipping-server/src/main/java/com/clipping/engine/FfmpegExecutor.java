package com.clipping.engine;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
public class FfmpegExecutor {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    @Value("${clipping.ffmpeg.binary-path:ffmpeg}")
    private String ffmpegPath;

    @Value("#{${clipping.ffmpeg.timeout-minutes:30} * 600}")
    private long timeoutSeconds;

    public ProcessResult execute(List<String> command) {
        String startTs = LocalDateTime.now().format(TS_FMT);
        long startTime = System.currentTimeMillis();
        log.info("[FFmpeg] 开始  | start={} | cmd={}", startTs, String.join(" ", command));

        try {
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(false);

            Process process = processBuilder.start();

            // Read stdout and stderr concurrently to prevent pipe-buffer deadlock:
            // if either buffer fills up while the other is being drained sequentially,
            // the process blocks and Java blocks — both sides wait forever.
            CompletableFuture<String> stdoutFuture = CompletableFuture.supplyAsync(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    return r.lines().collect(Collectors.joining("\n"));
                } catch (Exception e) {
                    log.warn("[FFmpeg] stdout 读取异常: {}", e.getMessage());
                    return "";
                }
            });
            CompletableFuture<String> stderrFuture = CompletableFuture.supplyAsync(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                    return r.lines().collect(Collectors.joining("\n"));
                } catch (Exception e) {
                    log.warn("[FFmpeg] stderr 读取异常: {}", e.getMessage());
                    return "";
                }
            });

            // Drain both streams first; only then is the process guaranteed to exit
            String stdout = stdoutFuture.join();
            String stderr = stderrFuture.join();

            boolean completed = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            long durationMs = System.currentTimeMillis() - startTime;

            if (!completed) {
                process.destroyForcibly();
                String endTs = LocalDateTime.now().format(TS_FMT);
                log.error("[FFmpeg] 超时  | start={} end={} cost={}ms | timeout={}s",
                        startTs, endTs, durationMs, timeoutSeconds);
                return new ProcessResult(-1, stdout, "Process timed out after " + timeoutSeconds + " seconds", durationMs);
            }

            int exitCode = process.exitValue();
            ProcessResult result = new ProcessResult(exitCode, stdout, stderr, durationMs);

            String endTs = LocalDateTime.now().format(TS_FMT);
            if (exitCode == 0) {
                log.info("[FFmpeg] 完成  | start={} end={} cost={}ms | exitCode={}",
                        startTs, endTs, durationMs, exitCode);
            } else {
                log.error("[FFmpeg] 失败  | start={} end={} cost={}ms | exitCode={} | stderr={}",
                        startTs, endTs, durationMs, exitCode, stderr);
            }

            return result;

        } catch (Exception e) {
            long durationMs = System.currentTimeMillis() - startTime;
            String endTs = LocalDateTime.now().format(TS_FMT);
            log.error("[FFmpeg] 异常  | start={} end={} cost={}ms | {}", startTs, endTs, durationMs, e.getMessage(), e);
            return new ProcessResult(-1, "", e.getMessage(), durationMs);
        }
    }

    @Async("videoProcessingExecutor")
    public CompletableFuture<ProcessResult> executeAsync(List<String> command) {
        log.info("Executing FFmpeg command asynchronously");
        ProcessResult result = execute(command);
        return CompletableFuture.completedFuture(result);
    }

    public String getFfmpegPath() {
        return ffmpegPath;
    }
}
