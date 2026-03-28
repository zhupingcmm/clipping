package com.clipping.engine;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Component
public class FfmpegExecutor {

    @Value("${clipping.ffmpeg.binary-path:ffmpeg}")
    private String ffmpegPath;

    @Value("#{${clipping.ffmpeg.timeout-minutes:30} * 60}")
    private long timeoutSeconds;

    public ProcessResult execute(List<String> command) {
        log.info("Executing FFmpeg command: {}", String.join(" ", command));
        long startTime = System.currentTimeMillis();

        try {
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(false);

            Process process = processBuilder.start();

            String stdout;
            String stderr;

            try (BufferedReader stdoutReader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                 BufferedReader stderrReader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                stdout = stdoutReader.lines().collect(Collectors.joining("\n"));
                stderr = stderrReader.lines().collect(Collectors.joining("\n"));
            }

            boolean completed = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            long durationMs = System.currentTimeMillis() - startTime;

            if (!completed) {
                process.destroyForcibly();
                log.error("FFmpeg command timed out after {}s", timeoutSeconds);
                return new ProcessResult(-1, stdout, "Process timed out after " + timeoutSeconds + " seconds", durationMs);
            }

            int exitCode = process.exitValue();
            ProcessResult result = new ProcessResult(exitCode, stdout, stderr, durationMs);

            if (exitCode == 0) {
                log.info("FFmpeg command completed successfully in {}ms", durationMs);
            } else {
                log.error("FFmpeg command failed with exit code {}: {}", exitCode, stderr);
            }

            return result;

        } catch (Exception e) {
            long durationMs = System.currentTimeMillis() - startTime;
            log.error("FFmpeg command execution failed", e);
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
