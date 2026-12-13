package com.spatialaudio.converter.audio.codec;

import com.spatialaudio.converter.audio.Stereo;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacpp.Loader;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber;
import org.bytedeco.javacv.FrameRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * FFmpeg (bundled with JavaCV) decode of ANY common format (mp3, m4a, aac, flac, ogg, wav, even video files)
 * to 44.1 kHz stereo float, and AAC (.m4a) encode.
 *
 * <p>Decode strategy: first run the bundled FFmpeg PROGRAM to turn the file into a plain WAV and read that
 * ({@link FfmpegCli}); that is the most reliable route. Only if the program cannot be started is the in-process
 * grabber used as a fallback.
 */
public final class JavaCvCodec {

    private static final Logger log = LoggerFactory.getLogger(JavaCvCodec.class);

    public static final int SAMPLE_RATE = 44_100;

    private JavaCvCodec() { }

    public static Stereo decode(Path input) throws IOException {
        IOException cliFailure;
        try {
            return FfmpegCli.decode(ffmpegExecutable(), input);
        } catch (IOException e) {
            cliFailure = e;
        } catch (RuntimeException | LinkageError e) {
            cliFailure = new IOException("FFmpeg program could not be started: " + e, e);
        }
        log.warn("FFmpeg program decode failed ({}). Trying the in-process decoder.", cliFailure.getMessage());
        try {
            return decodeInProcess(input);
        } catch (IOException | RuntimeException e) {
            cliFailure.addSuppressed(e);
            throw cliFailure;
        }
    }

    /** Path of the ffmpeg executable that ships inside the JavaCV ffmpeg jars (extracted on first use). */
    public static String ffmpegExecutable() {
        try {
            return Loader.load(Class.forName("org.bytedeco.ffmpeg.ffmpeg"));
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("ffmpeg artifact missing from the classpath", e);
        }
    }

    /** In-process decoding through the JavaCV grabber (kept as a fallback and for comparison). */
    public static Stereo decodeInProcess(Path input) throws IOException {
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(input.toFile())) {
            grabber.setSampleRate(SAMPLE_RATE);
            grabber.setAudioChannels(2);
            grabber.setSampleFormat(avutil.AV_SAMPLE_FMT_S16);    // interleaved 16-bit integers
            grabber.start();

            Pcm pcm = new Pcm();
            Frame frame;
            while ((frame = grabber.grabSamples()) != null) {
                Buffer[] planes = frame.samples;
                if (planes == null || planes.length == 0 || planes[0] == null) {
                    continue;
                }
                if (planes.length == 1) {
                    pcm.addInterleaved(planes[0]);
                } else {
                    pcm.addPlanar(planes[0], planes[1]);
                }
            }
            grabber.stop();
            if (pcm.n == 0) {
                throw new IOException("No audio could be decoded from this file");
            }
            return new Stereo(Arrays.copyOf(pcm.l, pcm.n), Arrays.copyOf(pcm.r, pcm.n));
        } catch (FrameGrabber.Exception e) {
            throw new IOException("Could not decode audio: " + e.getMessage(), e);
        }
    }

    /** Growable left/right sample store. */
    private static final class Pcm {
        float[] l = new float[1 << 20];
        float[] r = new float[1 << 20];
        int n;

        private void ensure(int extra) {
            if (n + extra > l.length) {
                int cap = Math.max(l.length * 2, n + extra);
                l = Arrays.copyOf(l, cap);
                r = Arrays.copyOf(r, cap);
            }
        }

        void addInterleaved(Buffer b) throws IOException {
            if (b instanceof ShortBuffer sb) {
                int frames = sb.remaining() / 2;
                ensure(frames);
                for (int i = 0; i < frames; i++) {
                    l[n + i] = sb.get() / 32768f;
                    r[n + i] = sb.get() / 32768f;
                }
                n += frames;
            } else if (b instanceof FloatBuffer fb) {
                int frames = fb.remaining() / 2;
                ensure(frames);
                for (int i = 0; i < frames; i++) {
                    l[n + i] = fb.get();
                    r[n + i] = fb.get();
                }
                n += frames;
            } else {
                throw new IOException("Unexpected sample buffer type: " + b.getClass().getSimpleName());
            }
        }

        void addPlanar(Buffer left, Buffer right) throws IOException {
            if (left instanceof ShortBuffer a && right instanceof ShortBuffer c) {
                int frames = Math.min(a.remaining(), c.remaining());
                ensure(frames);
                for (int i = 0; i < frames; i++) {
                    l[n + i] = a.get() / 32768f;
                    r[n + i] = c.get() / 32768f;
                }
                n += frames;
            } else if (left instanceof FloatBuffer a && right instanceof FloatBuffer c) {
                int frames = Math.min(a.remaining(), c.remaining());
                ensure(frames);
                for (int i = 0; i < frames; i++) {
                    l[n + i] = a.get();
                    r[n + i] = c.get();
                }
                n += frames;
            } else {
                throw new IOException("Unexpected planar sample buffer types");
            }
        }
    }

    /** AAC in an .m4a container. Uses FFmpeg's built-in encoder, so no extra licensing / codec libraries. */
    public static void encodeM4a(Stereo audio, Path output, int bitrate) throws IOException {
        try (FFmpegFrameRecorder rec = new FFmpegFrameRecorder(output.toFile(), 2)) {
            rec.setFormat("ipod");
            rec.setAudioCodec(avcodec.AV_CODEC_ID_AAC);
            rec.setSampleRate(SAMPLE_RATE);
            rec.setAudioBitrate(bitrate);
            rec.setAudioChannels(2);
            rec.start();

            final int chunk = 4096;
            float[] inter = new float[chunk * 2];
            for (int pos = 0; pos < audio.length(); pos += chunk) {
                int len = Math.min(chunk, audio.length() - pos);
                for (int i = 0; i < len; i++) {
                    inter[2 * i] = audio.left()[pos + i];
                    inter[2 * i + 1] = audio.right()[pos + i];
                }
                rec.recordSamples(SAMPLE_RATE, 2, FloatBuffer.wrap(inter, 0, len * 2));
            }
            rec.stop();
        } catch (FrameRecorder.Exception e) {
            throw new IOException("Could not encode m4a: " + e.getMessage(), e);
        }
    }
}
