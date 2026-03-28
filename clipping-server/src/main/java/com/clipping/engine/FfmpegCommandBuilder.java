package com.clipping.engine;

import java.util.ArrayList;
import java.util.List;

public class FfmpegCommandBuilder {

    private final String ffmpegPath;
    private final List<String> inputs = new ArrayList<>();
    private String outputPath;
    private final List<String> videoFilters = new ArrayList<>();
    private final List<String> audioFilters = new ArrayList<>();
    private String complexFilter;
    private String videoCodec;
    private String audioCodec;
    private String format;
    private boolean overwrite;
    private final List<String> extraArgs = new ArrayList<>();

    public FfmpegCommandBuilder(String ffmpegPath) {
        this.ffmpegPath = ffmpegPath;
    }

    public FfmpegCommandBuilder input(String path) {
        inputs.add(path);
        return this;
    }

    public FfmpegCommandBuilder output(String path) {
        this.outputPath = path;
        return this;
    }

    public FfmpegCommandBuilder videoFilter(String filter) {
        videoFilters.add(filter);
        return this;
    }

    public FfmpegCommandBuilder audioFilter(String filter) {
        audioFilters.add(filter);
        return this;
    }

    public FfmpegCommandBuilder complexFilter(String filtergraph) {
        this.complexFilter = filtergraph;
        return this;
    }

    public FfmpegCommandBuilder videoCodec(String codec) {
        this.videoCodec = codec;
        return this;
    }

    public FfmpegCommandBuilder audioCodec(String codec) {
        this.audioCodec = codec;
        return this;
    }

    public FfmpegCommandBuilder format(String fmt) {
        this.format = fmt;
        return this;
    }

    public FfmpegCommandBuilder trim(long startMs, long endMs) {
        extraArgs.add("-ss");
        extraArgs.add(formatTime(startMs));
        extraArgs.add("-to");
        extraArgs.add(formatTime(endMs));
        return this;
    }

    public FfmpegCommandBuilder scale(int width, int height) {
        videoFilters.add("scale=" + width + ":" + height);
        return this;
    }

    public FfmpegCommandBuilder overwrite() {
        this.overwrite = true;
        return this;
    }

    public FfmpegCommandBuilder extraArg(String arg) {
        extraArgs.add(arg);
        return this;
    }

    public List<String> build() {
        List<String> command = new ArrayList<>();
        command.add(ffmpegPath);

        if (overwrite) {
            command.add("-y");
        }

        for (String input : inputs) {
            command.add("-i");
            command.add(input);
        }

        if (complexFilter != null) {
            command.add("-filter_complex");
            command.add(complexFilter);
        }

        if (!videoFilters.isEmpty()) {
            command.add("-vf");
            command.add(String.join(",", videoFilters));
        }

        if (!audioFilters.isEmpty()) {
            command.add("-af");
            command.add(String.join(",", audioFilters));
        }

        if (videoCodec != null) {
            command.add("-c:v");
            command.add(videoCodec);
        }

        if (audioCodec != null) {
            command.add("-c:a");
            command.add(audioCodec);
        }

        if (format != null) {
            command.add("-f");
            command.add(format);
        }

        command.addAll(extraArgs);

        if (outputPath != null) {
            command.add(outputPath);
        }

        return command;
    }

    private String formatTime(long ms) {
        long totalSeconds = ms / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        long millis = ms % 1000;
        return String.format("%02d:%02d:%02d.%03d", hours, minutes, seconds, millis);
    }
}
