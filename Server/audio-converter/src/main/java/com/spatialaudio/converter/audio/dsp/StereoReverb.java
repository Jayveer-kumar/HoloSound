package com.spatialaudio.converter.audio.dsp;

/**
 * Freeverb-style stereo reverb (8 parallel damped combs + 4 series all-passes per channel)
 * with a short pre-delay. Public-domain algorithm by "Jezar at Dreampoint".
 * Gives the "room / space" feel that makes 3D, 8D and 16D sound externalised instead of in-head.
 */
public final class StereoReverb {

    private static final int[] COMB = {1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617};
    private static final int[] ALLPASS = {556, 441, 341, 225};
    private static final int SPREAD = 23;
    private static final float FIXED_GAIN = 0.015f;
    private static final float SCALE_WET = 3f;

    private final Comb[] combL = new Comb[COMB.length];
    private final Comb[] combR = new Comb[COMB.length];
    private final Allpass[] apL = new Allpass[ALLPASS.length];
    private final Allpass[] apR = new Allpass[ALLPASS.length];
    private final float feedback;
    private final float damp1;
    private final float damp2;
    private final float width;
    private final float[] pre;
    private int preIdx;

    /**
     * @param roomSize 0..1 (0.8 = large room / hall-ish)
     * @param damping  0..1 (higher = darker tail)
     * @param width    0..1 stereo width of the tail
     */
    public StereoReverb(int sampleRate, double roomSize, double damping, double width, double preDelayMs) {
        double scale = sampleRate / 44100.0;
        for (int i = 0; i < COMB.length; i++) {
            combL[i] = new Comb((int) Math.round(COMB[i] * scale));
            combR[i] = new Comb((int) Math.round((COMB[i] + SPREAD) * scale));
        }
        for (int i = 0; i < ALLPASS.length; i++) {
            apL[i] = new Allpass((int) Math.round(ALLPASS[i] * scale));
            apR[i] = new Allpass((int) Math.round((ALLPASS[i] + SPREAD) * scale));
        }
        this.feedback = (float) (roomSize * 0.28 + 0.7);
        this.damp1 = (float) (damping * 0.4);
        this.damp2 = 1f - damp1;
        this.width = (float) width;
        int preLen = (int) Math.round(preDelayMs * 0.001 * sampleRate);
        this.pre = new float[Math.max(1, preLen)];
    }

    /** Adds the wet reverb of {@code in} (mono send) to outL/outR. */
    public void processAdd(float[] in, float[] outL, float[] outR, float wet) {
        float wet1 = wet * SCALE_WET * (width / 2f + 0.5f);
        float wet2 = wet * SCALE_WET * ((1f - width) / 2f);
        for (int i = 0; i < in.length; i++) {
            float delayed = pre[preIdx];
            pre[preIdx] = in[i] + 1e-20f; // tiny offset avoids denormals
            if (++preIdx >= pre.length) {
                preIdx = 0;
            }
            float input = delayed * FIXED_GAIN;
            float l = 0f;
            float r = 0f;
            for (int k = 0; k < COMB.length; k++) {
                l += combL[k].process(input, feedback, damp1, damp2);
                r += combR[k].process(input, feedback, damp1, damp2);
            }
            for (int k = 0; k < ALLPASS.length; k++) {
                l = apL[k].process(l);
                r = apR[k].process(r);
            }
            outL[i] += l * wet1 + r * wet2;
            outR[i] += r * wet1 + l * wet2;
        }
    }

    private static final class Comb {
        private final float[] buf;
        private int idx;
        private float store;

        Comb(int size) {
            buf = new float[Math.max(1, size)];
        }

        float process(float in, float feedback, float d1, float d2) {
            float out = buf[idx];
            store = out * d2 + store * d1;
            if (Math.abs(store) < 1e-20f) {
                store = 0f;
            }
            buf[idx] = in + store * feedback;
            if (++idx >= buf.length) {
                idx = 0;
            }
            return out;
        }
    }

    private static final class Allpass {
        private final float[] buf;
        private int idx;

        Allpass(int size) {
            buf = new float[Math.max(1, size)];
        }

        float process(float in) {
            float b = buf[idx];
            float out = -in + b;
            buf[idx] = in + b * 0.5f;
            if (++idx >= buf.length) {
                idx = 0;
            }
            return out;
        }
    }
}
