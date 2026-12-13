package com.spatialaudio.converter.audio.effect;

import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;
import com.spatialaudio.converter.audio.spatial.AngleTrack;
import com.spatialaudio.converter.audio.spatial.BinauralPanner;
import com.spatialaudio.converter.audio.spatial.SpatialRenderer;

import java.util.List;

/**
 * "8D": the classic effect - the whole song circles around your head. One full circle every
 * {@code periodSec} seconds, with a slight in-and-out breathing of the distance so it feels like a room,
 * not like a flat pan. Sources left/right of the stage are kept at +-30 degrees to preserve the stereo image.
 */
public final class Effect8D implements SpatialEffect {

    private final double periodSec;

    public Effect8D() {
        this(10.0);
    }

    public Effect8D(double periodSec) {
        this.periodSec = periodSec;
    }

    @Override
    public Stereo apply(Stereo in, int sr, ProgressListener progress) {
        int n = in.length();
        double durationSec = n / (double) sr;
        double speed = 360.0 / periodSec;

        AngleTrack spin = AngleTrack.build(0, List.of(new AngleTrack.Segment(0, AngleTrack.Goal.spin(speed))),
                durationSec, 3.0, 90, 1.0);
        BinauralPanner.Path path = new BinauralPanner.Path() {
            @Override
            public double azimuthDeg(double t) {
                return spin.azimuthDeg(t);
            }

            @Override
            public double distance(double t) {
                return 1.0 + 0.12 * Math.sin(2 * Math.PI * t / (periodSec * 2.0));
            }
        };

        float[] l = new float[n];
        float[] r = new float[n];
        progress.onProgress(5, "rotating left channel");
        float[][] bands = SpatialRenderer.splitBass(in, sr);   // {bass(mono), highL, highR}
        BinauralPanner.renderAdd(bands[1], sr, SpatialRenderer.offset(path, -30), l, r);
        progress.onProgress(45, "rotating right channel");
        BinauralPanner.renderAdd(bands[2], sr, SpatialRenderer.offset(path, +30), l, r);
        for (int i = 0; i < n; i++) {                           // bass stays centred and solid
            l[i] += bands[0][i];
            r[i] += bands[0][i];
        }
        progress.onProgress(80, "adding room");
        SpatialRenderer.addReverb(l, r, sr, 0.78, 0.4, 1.0, 22, 0.18f);

        SpatialRenderer.finalizeLoudness(l, r, SpatialRenderer.rms(in), 0.93);
        progress.onProgress(100, "8D done");
        return new Stereo(l, r);
    }
}
