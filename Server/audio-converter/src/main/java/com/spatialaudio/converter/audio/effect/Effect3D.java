package com.spatialaudio.converter.audio.effect;

import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;
import com.spatialaudio.converter.audio.spatial.BinauralPanner;
import com.spatialaudio.converter.audio.spatial.SpatialRenderer;

/**
 * "3D": the song is taken out of your head and put in front of you in a room - two virtual speakers at
 * +-35 degrees that drift very slowly, plus a natural room reverb. No hard rotation, so it stays
 * comfortable for a whole song.
 */
public final class Effect3D implements SpatialEffect {

    /** Seconds for one full slow circle around the listener. */
    private static final double ORBIT_SEC = 22.0;

    @Override
    public Stereo apply(Stereo in, int sr, ProgressListener progress) {
        int n = in.length();
        float[] l = new float[n];
        float[] r = new float[n];

        // the whole stage glides slowly all the way around you: one full circle every ORBIT_SEC seconds
        // (8D is a fast 10 s circle, 3D is the slow, comfortable one). Make it bigger/smaller to taste.
        BinauralPanner.Path stage = new BinauralPanner.Path() {
            @Override
            public double azimuthDeg(double t) {
                return 360.0 * t / ORBIT_SEC;
            }

            @Override
            public double distance(double t) {
                return 1.0 + 0.08 * Math.sin(2 * Math.PI * t / ORBIT_SEC);
            }
        };
        BinauralPanner.Path left = SpatialRenderer.offset(stage, -35);
        BinauralPanner.Path right = SpatialRenderer.offset(stage, +35);

        progress.onProgress(5, "placing left speaker");
        float[][] bands = SpatialRenderer.splitBass(in, sr);   // {bass(mono), highL, highR}
        BinauralPanner.renderAdd(bands[1], sr, left, l, r);
        progress.onProgress(45, "placing right speaker");
        BinauralPanner.renderAdd(bands[2], sr, right, l, r);
        for (int i = 0; i < n; i++) {                           // bass stays centred and solid
            l[i] += bands[0][i];
            r[i] += bands[0][i];
        }
        progress.onProgress(80, "adding room");
        SpatialRenderer.addReverb(l, r, sr, 0.72, 0.45, 1.0, 18, 0.16f);

        SpatialRenderer.finalizeLoudness(l, r, SpatialRenderer.rms(in), 0.93);
        progress.onProgress(100, "3D done");
        return new Stereo(l, r);
    }
}

