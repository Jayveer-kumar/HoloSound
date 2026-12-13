package com.spatialaudio.converter.audio.separation;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;

import java.nio.FloatBuffer;
import java.nio.file.Path;
import java.util.Map;

/**
 * HTDemucs (Meta) running through ONNX Runtime.
 *
 * <p>Expects the SINGLE-GRAPH export (FFT inside the model) with:
 * <pre>
 *   input : [1, 2, 343980]      float32, 44.1 kHz stereo (~7.8 s)
 *   output: [1, 4, 2, 343980]   float32, stems in order drums, bass, other, vocals
 * </pre>
 * e.g. {@code htdemucs.onnx} from huggingface.co/ipsilondev/htdemucs-onnx.
 * Models that "externalise the STFT" (3 outputs) are a different format and will NOT work here.
 *
 * <p>The song is processed in overlapping 7.8 s chunks (25 % overlap) that are cross-faded with a
 * triangular window, like the reference Demucs implementation.
 */
public final class DemucsOnnxSeparator implements StemSeparator, AutoCloseable {

    static final int SEGMENT = 343_980;
    static final int OVERLAP = SEGMENT / 4;
    static final int STRIDE = SEGMENT - OVERLAP;

    private final OrtEnvironment env;
    private final OrtSession session;
    private final String inputName;

    public DemucsOnnxSeparator(Path modelPath, int intraOpThreads) throws OrtException {
        this.env = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions opts = new OrtSession.SessionOptions()) {
            opts.setIntraOpNumThreads(Math.max(1, intraOpThreads));
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            this.session = env.createSession(modelPath.toString(), opts);
        }
        this.inputName = session.getInputNames().iterator().next();
    }

    @Override
    public Stems separate(Stereo mix, int sampleRate, ProgressListener progress) {
        if (sampleRate != 44_100) {
            throw new IllegalArgumentException("Demucs needs 44.1 kHz audio, got " + sampleRate);
        }
        int n = mix.length();

        // Demucs normalises the whole track: (x - mean) / std, using the mono mix as reference
        double mean = 0;
        for (int i = 0; i < n; i++) {
            mean += 0.5 * (mix.left()[i] + mix.right()[i]);
        }
        mean /= Math.max(1, n);
        double var = 0;
        for (int i = 0; i < n; i++) {
            double d = 0.5 * (mix.left()[i] + mix.right()[i]) - mean;
            var += d * d;
        }
        double std = Math.sqrt(var / Math.max(1, n)) + 1e-5;

        float[][][] acc = new float[4][2][n];   // stem, channel, sample
        float[] weightSum = new float[n];
        float[] window = triangularWindow(SEGMENT);

        int chunks = Math.max(1, (int) Math.ceil(Math.max(1, n - OVERLAP) / (double) STRIDE));
        try {
            for (int c = 0; c < chunks; c++) {
                int start = c * STRIDE;
                int len = Math.min(SEGMENT, n - start);
                if (len <= 0) {
                    break;
                }
                float[] in = new float[2 * SEGMENT];
                for (int i = 0; i < len; i++) {
                    in[i] = (float) ((mix.left()[start + i] - mean) / std);
                    in[SEGMENT + i] = (float) ((mix.right()[start + i] - mean) / std);
                }
                float[][][] out = runChunk(in);
                for (int s = 0; s < 4; s++) {
                    for (int ch = 0; ch < 2; ch++) {
                        float[] src = out[s][ch];
                        float[] dst = acc[s][ch];
                        for (int i = 0; i < len; i++) {
                            // the DC mean is ~0 for audio, so only the scale is restored (it must not be added 4x)
                            dst[start + i] += (float) (src[i] * std) * window[i];
                        }
                    }
                }
                for (int i = 0; i < len; i++) {
                    weightSum[start + i] += window[i];
                }
                progress.onProgress((int) (100.0 * (c + 1) / chunks), "separating stems (" + (c + 1) + "/" + chunks + ")");
            }
        } catch (OrtException e) {
            throw new IllegalStateException("Demucs inference failed: " + e.getMessage(), e);
        }

        for (int i = 0; i < n; i++) {
            float w = weightSum[i] > 1e-6f ? 1f / weightSum[i] : 0f;
            for (int s = 0; s < 4; s++) {
                acc[s][0][i] *= w;
                acc[s][1][i] *= w;
            }
        }
        // model order: drums, bass, other, vocals
        return new Stems(
                new Stereo(acc[3][0], acc[3][1]),
                new Stereo(acc[0][0], acc[0][1]),
                new Stereo(acc[1][0], acc[1][1]),
                new Stereo(acc[2][0], acc[2][1]));
    }

    private float[][][] runChunk(float[] planar) throws OrtException {
        long[] shape = {1, 2, SEGMENT};
        try (OnnxTensor input = OnnxTensor.createTensor(env, FloatBuffer.wrap(planar), shape);
             OrtSession.Result result = session.run(Map.of(inputName, input))) {
            float[][][][] value = (float[][][][]) result.get(0).getValue();
            return value[0]; // [stem][channel][sample]
        }
    }

    /** Triangular cross-fade window, flat in the middle, ramping over the overlap zones. */
    static float[] triangularWindow(int size) {
        float[] w = new float[size];
        for (int i = 0; i < size; i++) {
            float up = Math.min(1f, (i + 1f) / OVERLAP);
            float down = Math.min(1f, (size - i) / (float) OVERLAP);
            w[i] = Math.max(1e-3f, Math.min(up, down));
        }
        return w;
    }

    @Override
    public String name() {
        return "demucs-onnx";
    }

    @Override
    public boolean isAiQuality() {
        return true;
    }

    @Override
    public void close() throws OrtException {
        session.close();
    }
}
