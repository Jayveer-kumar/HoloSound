package com.spatialaudio.converter.audio.codec;

import com.spatialaudio.converter.audio.Stereo;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** Pure-Java WAV reader/writer (Java Sound API). Used for lossless output and for tests. */
public final class WavIO {

    private WavIO() { }

    /** Reads a PCM WAV (8/16/24/32-bit, mono or stereo) into float samples. Sample rate is returned as-is. */
    public static Decoded read(Path file) throws IOException {
        try (AudioInputStream raw = AudioSystem.getAudioInputStream(file.toFile())) {
            AudioFormat src = raw.getFormat();
            AudioFormat pcm16 = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, src.getSampleRate(), 16,
                    src.getChannels(), src.getChannels() * 2, src.getSampleRate(), false);
            try (AudioInputStream in = AudioSystem.getAudioInputStream(pcm16, raw)) {
                byte[] bytes = in.readAllBytes();
                int ch = src.getChannels();
                if (ch < 1 || ch > 2) {
                    throw new IOException("Only mono or stereo WAV is supported (found " + ch + " channels)");
                }
                int frames = bytes.length / (2 * ch);
                float[] l = new float[frames];
                float[] r = new float[frames];
                ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
                for (int i = 0; i < frames; i++) {
                    float a = bb.getShort() / 32768f;
                    float b = ch == 2 ? bb.getShort() / 32768f : a;
                    l[i] = a;
                    r[i] = b;
                }
                return new Decoded(new Stereo(l, r), (int) src.getSampleRate());
            }
        } catch (UnsupportedAudioFileException e) {
            throw new IOException("Not a readable WAV file: " + e.getMessage(), e);
        }
    }

    /** Writes 16-bit stereo PCM with TPDF dither (so quiet fades do not sound grainy). */
    public static void write(Path file, Stereo audio, int sampleRate) throws IOException {
        int frames = audio.length();
        long dataBytes = (long) frames * 4;
        if (dataBytes > 0xFFFF_FFFFL - 36) {
            throw new IOException("Audio too long for a WAV file");
        }
        Random rnd = new Random(12345);
        try (OutputStream os = new BufferedOutputStream(Files.newOutputStream(file), 1 << 16);
             DataOutputStream out = new DataOutputStream(os)) {
            out.writeBytes("RIFF");
            out.writeInt(Integer.reverseBytes((int) (36 + dataBytes)));
            out.writeBytes("WAVE");
            out.writeBytes("fmt ");
            out.writeInt(Integer.reverseBytes(16));
            out.writeShort(Short.reverseBytes((short) 1));      // PCM
            out.writeShort(Short.reverseBytes((short) 2));      // channels
            out.writeInt(Integer.reverseBytes(sampleRate));
            out.writeInt(Integer.reverseBytes(sampleRate * 4)); // byte rate
            out.writeShort(Short.reverseBytes((short) 4));      // block align
            out.writeShort(Short.reverseBytes((short) 16));     // bits
            out.writeBytes("data");
            out.writeInt(Integer.reverseBytes((int) dataBytes));
            byte[] block = new byte[4096 * 4];
            int pos = 0;
            for (int i = 0; i < frames; i++) {
                short a = quantize(audio.left()[i], rnd);
                short b = quantize(audio.right()[i], rnd);
                block[pos++] = (byte) a;
                block[pos++] = (byte) (a >> 8);
                block[pos++] = (byte) b;
                block[pos++] = (byte) (b >> 8);
                if (pos == block.length) {
                    out.write(block, 0, pos);
                    pos = 0;
                }
            }
            out.write(block, 0, pos);
        }
    }

    private static short quantize(float x, Random rnd) {
        double dither = (rnd.nextDouble() - rnd.nextDouble()) / 32768.0; // TPDF, +-1 LSB
        double v = Math.max(-1.0, Math.min(1.0, x + dither)) * 32767.0;
        return (short) Math.round(v);
    }

    public record Decoded(Stereo audio, int sampleRate) { }
}
