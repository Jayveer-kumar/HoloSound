package com.spatialaudio.converter.audio.dsp;

/**
 * Circular delay line with 4-point (Catmull-Rom / Hermite) fractional interpolation.
 * Used for the interaural time difference, where the delay changes continuously.
 */
public final class FractionalDelay {

    private static final int SIZE = 512;
    private static final int MASK = SIZE - 1;

    private final float[] buf = new float[SIZE];
    private int w;

    public void push(float x) {
        buf[w] = x;
        w = (w + 1) & MASK;
    }

    /**
     * @param delaySamples must be >= 2 and < SIZE-3. 0 would be the most recently pushed sample.
     */
    public float read(double delaySamples) {
        int di = (int) delaySamples;
        float f = (float) (delaySamples - di);
        int base = w - 1 - di; // index of x[n - di]
        float pm1 = buf[(base + 1) & MASK];
        float p0 = buf[base & MASK];
        float p1 = buf[(base - 1) & MASK];
        float p2 = buf[(base - 2) & MASK];

        float c1 = 0.5f * (p1 - pm1);
        float c2 = pm1 - 2.5f * p0 + 2f * p1 - 0.5f * p2;
        float c3 = 0.5f * (p2 - pm1) + 1.5f * (p0 - p1);
        return ((c3 * f + c2) * f + c1) * f + p0;
    }
}
