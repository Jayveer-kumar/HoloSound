package com.spatialaudio.converter.audio.spatial;

import com.spatialaudio.converter.audio.dsp.FractionalDelay;
import com.spatialaudio.converter.audio.dsp.OnePoleLowpass;

/**
 * Pure-Java binaural renderer: places ONE mono source anywhere around the head and moves it over time.
 *
 * <p>It models the cues the brain uses (a parametric HRTF, so no SOFA file is needed):
 * <ul>
 *   <li><b>ITD</b> - interaural time difference (Woodworth model) via a fractional delay line</li>
 *   <li><b>ILD</b> - interaural level difference (constant-power pan + head-shadow loss)</li>
 *   <li><b>Head shadow</b> - the far ear is low-passed more the further to the side the source is</li>
 *   <li><b>Front/back</b> - sources behind the head are a little darker and quieter (pinna shadow)</li>
 * </ul>
 * Azimuth convention: 0 = straight ahead, +90 = right ear, 180 = behind, -90 = left ear.
 */
public final class BinauralPanner {

    private static final double HEAD_RADIUS = 0.0875;   // metres
    private static final double SPEED_OF_SOUND = 343.0; // m/s
    private static final int CONTROL_BLOCK = 32;        // recompute pan/filters every N samples
    private static final double BASE_DELAY = 4.0;       // keeps the interpolator away from the buffer edge

    /** Source position as a function of time. */
    public interface Path {
        /** @return azimuth in degrees at time t (seconds). Unwrapped values are fine. */
        double azimuthDeg(double tSec);

        /** Distance multiplier (1 = reference). Override for in-and-out movement. */
        default double distance(double tSec) {
            return 1.0;
        }
    }

    private BinauralPanner() { }

    /**
     * Renders {@code mono} along {@code path} and ADDS the result to outL/outR, so several sources
     * can be rendered into the same buffers.
     */
    public static void renderAdd(float[] mono, int sampleRate, Path path, float[] outL, float[] outR) {
        FractionalDelay delayL = new FractionalDelay();
        FractionalDelay delayR = new FractionalDelay();
        OnePoleLowpass lpL1 = new OnePoleLowpass(17000, sampleRate);
        OnePoleLowpass lpL2 = new OnePoleLowpass(17000, sampleRate);
        OnePoleLowpass lpR1 = new OnePoleLowpass(17000, sampleRate);
        OnePoleLowpass lpR2 = new OnePoleLowpass(17000, sampleRate);

        double itdL = BASE_DELAY;
        double itdR = BASE_DELAY;
        double gL = 0.7;
        double gR = 0.7;
        double stepItdL = 0;
        double stepItdR = 0;
        double stepGL = 0;
        double stepGR = 0;

        for (int n = 0; n < mono.length; n++) {
            if (n % CONTROL_BLOCK == 0) {
                double t = (n + CONTROL_BLOCK) / (double) sampleRate;
                double az = Math.toRadians(path.azimuthDeg(t));
                double dist = Math.max(0.35, path.distance(t));
                double s = Math.sin(az);   // +1 right, -1 left
                double c = Math.cos(az);   // +1 front, -1 back

                // ITD (Woodworth): the far ear is delayed
                double itdSamples = (HEAD_RADIUS / SPEED_OF_SOUND)
                        * (Math.asin(Math.min(1.0, Math.abs(s))) + Math.abs(s)) * sampleRate;
                double targetItdL = BASE_DELAY + (s > 0 ? itdSamples : 0);
                double targetItdR = BASE_DELAY + (s < 0 ? itdSamples : 0);

                // ILD: constant-power pan + extra head-shadow loss on the far ear
                double pan = (s + 1) * Math.PI / 4;      // 0..pi/2
                double gl = Math.cos(pan);
                double gr = Math.sin(pan);
                double shadow = 1.0 - 0.28 * Math.abs(s);
                if (s > 0) {
                    gl *= shadow;
                } else {
                    gr *= shadow;
                }
                double rear = Math.max(0, -c);
                double common = (1.0 - 0.18 * rear) / Math.sqrt(dist) * 1.25;
                double targetGL = gl * common;
                double targetGR = gr * common;

                // Head shadow + pinna: far ear darker, rear sources darker on both ears
                double side = Math.abs(s);
                double nearCut = 17000 - 2500 * rear - 1500 * (dist - 1);
                double farCut = 17000 - 13500 * side - 3500 * rear - 1500 * (dist - 1);
                double cutL = Math.max(1500, s > 0 ? farCut : nearCut);
                double cutR = Math.max(1500, s < 0 ? farCut : nearCut);
                lpL1.setCutoff(cutL, sampleRate);
                lpL2.setCutoff(cutL, sampleRate);
                lpR1.setCutoff(cutR, sampleRate);
                lpR2.setCutoff(cutR, sampleRate);

                stepItdL = (targetItdL - itdL) / CONTROL_BLOCK;
                stepItdR = (targetItdR - itdR) / CONTROL_BLOCK;
                stepGL = (targetGL - gL) / CONTROL_BLOCK;
                stepGR = (targetGR - gR) / CONTROL_BLOCK;
            }
            itdL += stepItdL;
            itdR += stepItdR;
            gL += stepGL;
            gR += stepGR;

            float x = mono[n];
            delayL.push(x);
            delayR.push(x);
            float l = lpL2.process(lpL1.process(delayL.read(Math.max(2.0, itdL))));
            float r = lpR2.process(lpR1.process(delayR.read(Math.max(2.0, itdR))));
            outL[n] += (float) (l * gL);
            outR[n] += (float) (r * gR);
        }
    }
}
