package com.spatialaudio.converter.audio;

import com.spatialaudio.converter.audio.effect.Effect16D;
import com.spatialaudio.converter.audio.effect.Effect3D;
import com.spatialaudio.converter.audio.effect.Effect8D;
import com.spatialaudio.converter.audio.effect.SpatialEffect;
import com.spatialaudio.converter.audio.separation.StemSeparator;
import com.spatialaudio.converter.entity.EffectType;

/** Facade: pick the effect for the requested type and run it. No Spring, no I/O - easy to test. */
public final class AudioEngine implements AutoCloseable {

    /** Printed in logs so you can see which engine version is really running. */
    public static final String BUILD = "engine-r4";

    private final StemSeparator separator;

    public AudioEngine(StemSeparator separator) {
        this.separator = separator;
    }

    @Override
    public void close() throws Exception {
        if (separator instanceof AutoCloseable c) {
            c.close();
        }
    }

    public StemSeparator separator() {
        return separator;
    }

    public Stereo process(Stereo input, int sampleRate, EffectType type, ProgressListener progress) {
        // never let a stray NaN/Inf from a decoder reach the filters: it would silence the rest of the song
        AudioSanitizer.sanitize(input);
        SpatialEffect effect = switch (type) {
            case THREE_D -> new Effect3D();
            case EIGHT_D -> new Effect8D();
            case SIXTEEN_D -> new Effect16D(separator);
        };
        Stereo out = effect.apply(input, sampleRate, progress);
        AudioSanitizer.sanitize(out);
        return out;
    }
}

