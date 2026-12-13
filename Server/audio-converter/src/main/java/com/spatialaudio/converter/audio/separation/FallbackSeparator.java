package com.spatialaudio.converter.audio.separation;

import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;
import com.spatialaudio.converter.audio.dsp.OnePoleLowpass;

/**
 * Model-free approximation used when no Demucs model file is installed (dev machines, tests).
 * Quality is MUCH lower than Demucs: "vocals" = the centre-panned mid signal band-passed to the voice
 * range, "bass" = low-passed mix. Good enough to hear the choreography, not good enough to ship.
 * Stems are built so that vocals + drums + bass + other == original mix exactly.
 */
public final class FallbackSeparator implements StemSeparator {

    @Override
    public Stems separate(Stereo mix, int sr, ProgressListener progress) {
        int n = mix.length();
        float[] vL = new float[n];
        float[] vR = new float[n];
        float[] bL = new float[n];
        float[] bR = new float[n];
        float[] oL = new float[n];
        float[] oR = new float[n];

        OnePoleLowpass bassL1 = new OnePoleLowpass(150, sr);
        OnePoleLowpass bassL2 = new OnePoleLowpass(150, sr);
        OnePoleLowpass bassR1 = new OnePoleLowpass(150, sr);
        OnePoleLowpass bassR2 = new OnePoleLowpass(150, sr);
        OnePoleLowpass vHi = new OnePoleLowpass(300, sr);   // subtract -> high-pass
        OnePoleLowpass vLo1 = new OnePoleLowpass(3800, sr);
        OnePoleLowpass vLo2 = new OnePoleLowpass(3800, sr);

        for (int i = 0; i < n; i++) {
            float l = mix.left()[i];
            float r = mix.right()[i];

            float bl = bassL2.process(bassL1.process(l));
            float br = bassR2.process(bassR1.process(r));
            float restL = l - bl;
            float restR = r - br;

            float mid = 0.5f * (restL + restR);
            float band = vLo2.process(vLo1.process(mid - vHi.process(mid)));
            float voice = band * 0.8f; // centre content in the voice band, slightly conservative

            vL[i] = voice;
            vR[i] = voice;
            bL[i] = bl;
            bR[i] = br;
            oL[i] = restL - voice;
            oR[i] = restR - voice;
            if ((i & 0xFFFF) == 0) {
                progress.onProgress((int) (100L * i / Math.max(1, n)), "fallback separation");
            }
        }
        progress.onProgress(100, "fallback separation");
        Stereo zero = Stereo.silent(n);
        return new Stems(new Stereo(vL, vR), zero, new Stereo(bL, bR), new Stereo(oL, oR));
    }

    @Override
    public String name() {
        return "fallback-filter";
    }

    @Override
    public boolean isAiQuality() {
        return false;
    }
}
