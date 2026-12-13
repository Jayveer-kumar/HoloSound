package com.spatialaudio.converter.audio.spatial;

import com.spatialaudio.converter.audio.Stereo;
import com.spatialaudio.converter.audio.dsp.StereoReverb;

/** Helpers shared by the 3D / 8D / 16D effects. */
public final class SpatialRenderer {

    private SpatialRenderer() { }

    /**
     * Renders a stereo stem as two virtual speakers around the stem's path, so the stem keeps its own
     * stereo width while the whole thing moves. {@code spreadDeg} is the half-angle between the speakers.
     */
    public static void renderStereoSource(Stereo src, int sampleRate, BinauralPanner.Path path,
                                          double spreadDeg, float[] outL, float[] outR) {
        BinauralPanner.Path left = offset(path, -spreadDeg);
        BinauralPanner.Path right = offset(path, +spreadDeg);
        BinauralPanner.renderAdd(src.left(), sampleRate, left, outL, outR);
        BinauralPanner.renderAdd(src.right(), sampleRate, right, outL, outR);
    }

    public static BinauralPanner.Path offset(BinauralPanner.Path base, double deg) {
        return new BinauralPanner.Path() {
            @Override
            public double azimuthDeg(double t) {
                return base.azimuthDeg(t) + deg;
            }

            @Override
            public double distance(double t) {
                return base.distance(t);
            }
        };
    }

    /** Adds a stereo reverb tail fed by the current mix (post-spatial, so the room surrounds the listener). */
    public static void addReverb(float[] l, float[] r, int sampleRate, double room, double damping,
                                 double width, double preDelayMs, float wet) {
        float[] send = new float[l.length];
        for (int i = 0; i < send.length; i++) {
            send[i] = 0.5f * (l[i] + r[i]);
        }
        new StereoReverb(sampleRate, room, damping, width, preDelayMs).processAdd(send, l, r, wet);
    }

    /** Loudness we aim for at most (RMS, about -16.5 dBFS): leaves headroom so nothing has to be crushed. */
    private static final double MAX_TARGET_RMS = 0.17;

    /**
     * Final loudness + peak control with a look-ahead limiter (no tanh saturation, so no "crackly / speaker is
     * about to tear" sound). Loudness is matched to the input but never pushed above {@link #MAX_TARGET_RMS};
     * peaks are caught by a smooth gain reduction (5 ms look-ahead, ~120 ms release) that provably stays under
     * {@code ceiling}.
     */
    public static void finalizeLoudness(float[] l, float[] r, double targetRmsOfInput, double ceiling) {
        int n = l.length;
        double sum = 0;
        double peak = 0;
        for (int i = 0; i < n; i++) {
            sum += (double) l[i] * l[i] + (double) r[i] * r[i];
            peak = Math.max(peak, Math.max(Math.abs(l[i]), Math.abs(r[i])));
        }
        if (peak < 1e-9 || n == 0) {
            return;
        }
        double rms = Math.sqrt(sum / (2.0 * n));
        double gain = 1.0;
        if (targetRmsOfInput > 1e-6 && rms > 1e-9) {
            gain = Math.min(Math.min(targetRmsOfInput, MAX_TARGET_RMS) / rms, 4.0);
        }

        // 1) wanted gain per sample so that |x*gain*g| <= ceiling
        final int look = 220;                    // ~5 ms at 44.1 kHz
        float[] need = new float[n];
        for (int i = 0; i < n; i++) {
            double m = Math.max(Math.abs(l[i]), Math.abs(r[i])) * gain;
            need[i] = m > ceiling ? (float) (ceiling / m) : 1f;
        }
        // 2) sliding minimum over the next `look` samples (monotonic deque on a ring of indices)
        float[] mn = new float[n];
        int[] dq = new int[n + 1];
        int head = 0;
        int tail = 0;
        for (int i = n - 1; i >= 0; i--) {
            while (tail > head && need[dq[tail - 1]] >= need[i]) {
                tail--;
            }
            dq[tail++] = i;
            while (dq[head] > i + look - 1) {
                head++;
            }
            mn[i] = need[dq[head]];
        }
        // 3) moving average of that minimum over the previous `look` samples -> smooth attack, still <= need[i]
        double acc = 0;
        float[] g = new float[n];
        for (int i = 0; i < n; i++) {
            acc += mn[i];
            if (i >= look) {
                acc -= mn[i - look];
            }
            int cnt = Math.min(i + 1, look);
            // before the first full window, pretend the missing history is "no reduction" -> use min to stay safe
            g[i] = (float) Math.min(acc / cnt, mn[i]);
        }
        // 4) slow release so the gain does not pump back up between peaks
        float rel = (float) (1.0 / (0.12 * 44100));
        float prev = 1f;
        for (int i = 0; i < n; i++) {
            float v = Math.min(g[i], prev + rel);
            prev = v;
            l[i] *= (float) (gain * v);
            r[i] *= (float) (gain * v);
        }
    }

    /**
     * Splits {@code src} at ~140 Hz. Returns {low, high}; low is a MONO sum (L+R)/2 so deep bass stays centred and solid,
     * high is src minus the low band (phase-exact complement), which is what gets moved around the head.
     * Low frequencies that are delayed / filtered per ear make bass thin, boomy and "wobbly".
     */
    public static float[][] splitBass(Stereo src, int sampleRate) {
        int n = src.length();
        float[] low = new float[n];
        float[] hiL = new float[n];
        float[] hiR = new float[n];
        float a = (float) (1.0 - Math.exp(-2.0 * Math.PI * 140.0 / sampleRate));
        float z1 = 0;
        float z2 = 0;
        float z3 = 0;
        for (int i = 0; i < n; i++) {
            float mid = 0.5f * (src.left()[i] + src.right()[i]);
            z1 += a * (mid - z1);
            z2 += a * (z1 - z2);
            z3 += a * (z2 - z3);        // 3 poles: 18 dB/oct
            low[i] = z3;
            hiL[i] = src.left()[i] - z3;
            hiR[i] = src.right()[i] - z3;
        }
        return new float[][] {low, hiL, hiR};
    }

    public static double rms(Stereo s) {
        double sum = 0;
        for (int i = 0; i < s.length(); i++) {
            sum += (double) s.left()[i] * s.left()[i] + (double) s.right()[i] * s.right()[i];
        }
        return s.length() == 0 ? 0 : Math.sqrt(sum / (2.0 * s.length()));
    }
}

