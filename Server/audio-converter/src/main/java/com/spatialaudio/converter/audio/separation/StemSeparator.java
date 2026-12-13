package com.spatialaudio.converter.audio.separation;

import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;

public interface StemSeparator {

    /** Input must be 44.1 kHz stereo. */
    Stems separate(Stereo mix, int sampleRate, ProgressListener progress);

    /** Short name for logs / job message, e.g. "demucs-onnx". */
    String name();

    /** True when this separator is real AI separation (false for the rough fallback). */
    boolean isAiQuality();
}
