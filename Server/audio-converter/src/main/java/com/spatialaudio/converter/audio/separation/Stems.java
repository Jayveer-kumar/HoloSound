package com.spatialaudio.converter.audio.separation;

import com.spatialaudio.converter.audio.Stereo;

/** The four Demucs stems. Their sum is (approximately) the original mix. */
public record Stems(Stereo vocals, Stereo drums, Stereo bass, Stereo other) {

    /** Everything except vocals and bass: the part that moves around the head in 16D. */
    public Stereo melodicAndRhythm() {
        int n = vocals.length();
        float[] l = new float[n];
        float[] r = new float[n];
        for (int i = 0; i < n; i++) {
            l[i] = drums.left()[i] + other.left()[i];
            r[i] = drums.right()[i] + other.right()[i];
        }
        return new Stereo(l, r);
    }
}
