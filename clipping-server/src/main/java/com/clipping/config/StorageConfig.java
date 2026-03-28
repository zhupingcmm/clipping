package com.clipping.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Configuration
public class StorageConfig {

    @Value("${clipping.storage.base-path:d:/clipping-data}")
    private String basePath;

    @PostConstruct
    public void initStorageDirectories() throws IOException {
        String[] directories = {"uploads", "processed", "temp", "bgm"};
        for (String dir : directories) {
            Path dirPath = Paths.get(basePath, dir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
                log.info("Created storage directory: {}", dirPath);
            }
        }
        log.info("Storage base path initialized: {}", basePath);
    }

    public Path getBasePath() {
        return Paths.get(basePath);
    }

    public Path getUploadsPath() {
        return Paths.get(basePath, "uploads");
    }

    public Path getProcessedPath() {
        return Paths.get(basePath, "processed");
    }

    public Path getTempPath() {
        return Paths.get(basePath, "temp");
    }

    public Path getBgmPath() {
        return Paths.get(basePath, "bgm");
    }

    public Path resolveUploadPath(String filename) {
        return getUploadsPath().resolve(filename);
    }

    public Path resolveProcessedPath(String filename) {
        return getProcessedPath().resolve(filename);
    }

    public Path resolveTempPath(String filename) {
        return getTempPath().resolve(filename);
    }

    public Path resolveBgmPath(String filename) {
        return getBgmPath().resolve(filename);
    }
}
