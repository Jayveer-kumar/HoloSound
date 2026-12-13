package com.spatialaudio.converter.audio;

/** Receives progress (0-100) from long-running audio steps. */
@FunctionalInterface
public interface ProgressListener {

    ProgressListener NOOP = (percent, message) -> { };

    void onProgress(int percent, String message);

    /** Maps this listener's 0-100 range into the [from, to] range of the parent listener. */
    default ProgressListener scaled(int from, int to) {
        return (percent, message) -> {
            int p = Math.max(0, Math.min(100, percent));
            onProgress(from + (int) Math.round((to - from) * p / 100.0), message);
        };
    }
}
