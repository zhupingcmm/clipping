package com.clipping.engine;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProcessResult {
    private int exitCode;
    private String stdout;
    private String stderr;
    private long durationMs;

    public boolean isSuccess() {
        return exitCode == 0;
    }
}
