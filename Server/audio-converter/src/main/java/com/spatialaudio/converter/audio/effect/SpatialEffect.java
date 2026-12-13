package com.spatialaudio.converter.audio.effect;

import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;

public interface SpatialEffect {

    /** @return the processed stereo (headphone) mix, same length as the input. */
    Stereo apply(Stereo input, int sampleRate, ProgressListener progress);

    /** True if this effect needs separated stems (only 16D does). */
    default boolean needsStems() {
        return false;
    }
}
