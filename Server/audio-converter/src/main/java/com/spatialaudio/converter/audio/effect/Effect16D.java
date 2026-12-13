package com.spatialaudio.converter.audio.effect;

import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;
import com.spatialaudio.converter.audio.separation.StemSeparator;
import com.spatialaudio.converter.audio.separation.Stems;
import com.spatialaudio.converter.audio.spatial.BinauralPanner;
import com.spatialaudio.converter.audio.spatial.SpatialRenderer;

import java.util.List;

/**
 * "16D": voice and instruments are separated and each gets its own path around the head
 * (see {@link Choreography}): voice in the left ear / instruments in the right ear, then rotating
 * in opposite directions, circling together, chasing each other, swapping sides, and so on.
 *
 * <p>The bass is NOT moved - it stays in the centre, because low frequencies that circle the head make
 * the track sound hollow and wobbly.
 */
public final class Effect16D implements SpatialEffect {

    private final StemSeparator separator;
    private volatile List<String> lastPlan = List.of();

    public Effect16D(StemSeparator separator) {
        this.separator = separator;
    }

    @Override
    public boolean needsStems() {
        return true;
    }

    public List<String> lastPlan() {
        return lastPlan;
    }

    @Override
    public Stereo apply(Stereo in, int sr, ProgressListener progress) {
        int n = in.length();
        double durationSec = n / (double) sr;

        progress.onProgress(0, "separating voice and instruments");
        Stems stems = separator.separate(in, sr, progress.scaled(0, 55));
        // an AI model can occasionally emit a NaN; repair before it can poison the filters
        com.spatialaudio.converter.audio.AudioSanitizer.sanitize(stems.vocals());
        com.spatialaudio.converter.audio.AudioSanitizer.sanitize(stems.drums());
        com.spatialaudio.converter.audio.AudioSanitizer.sanitize(stems.bass());
        com.spatialaudio.converter.audio.AudioSanitizer.sanitize(stems.other());

        Choreography choreo = Choreography.create(durationSec, n * 31L + 7);
        lastPlan = choreo.plan();

        float[] l = new float[n];
        float[] r = new float[n];

        progress.onProgress(56, "moving the voice");
        // voice: nearly mono source, so a narrow spread keeps it focused and "in one place"
        SpatialRenderer.renderStereoSource(stems.vocals(), sr, choreo.voice(), 7, l, r);

        progress.onProgress(70, "moving the instruments");
        // instruments: wider spread so guitar / tabla / ghungroo feel like an ensemble
        Stereo inst = stems.melodicAndRhythm();
        float[][] bands = SpatialRenderer.splitBass(inst, sr);  // kick / low tabla stay centred, the rest moves
        SpatialRenderer.renderStereoSource(new Stereo(bands[1], bands[2]), sr, choreo.instruments(), 22, l, r);
        for (int i = 0; i < n; i++) {
            l[i] += bands[0][i];
            r[i] += bands[0][i];
        }

        // bass stays centred and solid
        Stereo bass = stems.bass();
        for (int i = 0; i < n; i++) {
            l[i] += bass.left()[i] * 0.95f;
            r[i] += bass.right()[i] * 0.95f;
        }

        progress.onProgress(88, "adding room");
        SpatialRenderer.addReverb(l, r, sr, 0.82, 0.38, 1.0, 26, 0.20f);

        SpatialRenderer.finalizeLoudness(l, r, SpatialRenderer.rms(in), 0.93);
        progress.onProgress(100, "16D done");
        return new Stereo(l, r);
    }
}

