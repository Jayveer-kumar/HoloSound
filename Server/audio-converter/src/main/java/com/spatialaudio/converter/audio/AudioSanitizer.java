package com.spatialaudio.converter.audio;

/**
 * Repairs bad samples in place. A single NaN / Infinity sample would otherwise travel through the reverb and
 * filter memories and turn the REST OF THE SONG into silence (NaN is written to the WAV as 0).
 */
public final class AudioSanitizer {

    /** Decoded float audio is normally within +-1; anything beyond this is garbage, not loud music. */
    private static final float LIMIT = 16f;

    private AudioSanitizer() { }

    public record Stats(int repaired, double peak, double rms, int length) {
        public boolean isSilent() {
            return rms < 1e-5;
        }

        @Override
        public String toString() {
            return String.format("%d samples, peak %.3f, rms %.4f, %d repaired", length, peak, rms, repaired);
        }
    }

    /** Replaces NaN/Infinity by 0 and clamps absurd values; returns statistics of the repaired audio. */
    public static Stats sanitize(Stereo s) {
        int repaired = repair(s.left()) + repair(s.right());
        return measure(s, repaired);
    }

    public static Stats measure(Stereo s) {
        return measure(s, 0);
    }

    /** Number of whole seconds whose loudness is practically zero. */
    public static int silentSeconds(Stereo s, int sampleRate) {
        int silent = 0;
        int secs = s.length() / sampleRate;
        for (int k = 0; k < secs; k++) {
            double sum = 0;
            for (int i = k * sampleRate; i < (k + 1) * sampleRate; i++) {
                sum += (double) s.left()[i] * s.left()[i] + (double) s.right()[i] * s.right()[i];
            }
            if (Math.sqrt(sum / (2.0 * sampleRate)) < 1e-4) {
                silent++;
            }
        }
        return silent;
    }

    /**
     * Per-second loudness summary, e.g. "silent seconds 0 of 167 | first 12 s rms: 0.21 0.22 ...".
     * Makes it obvious whether audio is present for the WHOLE song or only for the first moments.
     */
    public static String profile(Stereo s, int sampleRate, int firstSeconds) {
        int secs = Math.max(1, s.length() / sampleRate);
        int silent = 0;
        StringBuilder first = new StringBuilder();
        for (int k = 0; k < secs; k++) {
            int from = k * sampleRate;
            int to = Math.min(s.length(), from + sampleRate);
            double sum = 0;
            for (int i = from; i < to; i++) {
                sum += (double) s.left()[i] * s.left()[i] + (double) s.right()[i] * s.right()[i];
            }
            double rms = to > from ? Math.sqrt(sum / (2.0 * (to - from))) : 0;
            if (rms < 1e-4) {
                silent++;
            }
            if (k < firstSeconds) {
                first.append(String.format(" %.2f", rms));
            }
        }
        return "silent seconds " + silent + " of " + secs + " | first " + Math.min(firstSeconds, secs) + " s rms:" + first;
    }

    private static int repair(float[] x) {
        int repaired = 0;
        for (int i = 0; i < x.length; i++) {
            float v = x[i];
            if (!(v >= -LIMIT && v <= LIMIT)) {       // also true for NaN
                x[i] = (Float.isNaN(v) || Float.isInfinite(v)) ? 0f : (v > 0 ? LIMIT : -LIMIT);
                repaired++;
            }
        }
        return repaired;
    }

    private static Stats measure(Stereo s, int repaired) {
        double sum = 0;
        double peak = 0;
        int n = s.length();
        for (int i = 0; i < n; i++) {
            float l = s.left()[i];
            float r = s.right()[i];
            sum += (double) l * l + (double) r * r;
            peak = Math.max(peak, Math.max(Math.abs(l), Math.abs(r)));
        }
        double rms = n == 0 ? 0 : Math.sqrt(sum / (2.0 * n));
        return new Stats(repaired, peak, rms, n);
    }
}
