package com.spatialaudio.converter.audio.dsp;

/** Simple 6 dB/oct low-pass whose cutoff can be changed while running (no clicks, state is kept). */
public final class OnePoleLowpass {

    private float a;
    private float z;

    public OnePoleLowpass(double cutoffHz, int sampleRate) {
        setCutoff(cutoffHz, sampleRate);
    }

    public void setCutoff(double cutoffHz, int sampleRate) {
        double c = Math.min(cutoffHz, sampleRate * 0.49);
        this.a = (float) (1.0 - Math.exp(-2.0 * Math.PI * c / sampleRate));
    }

    public float process(float x) {
        z += a * (x - z);
        return z;
    }
}
