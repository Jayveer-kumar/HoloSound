package com.spatialaudio.converter.audio.codec;

import com.spatialaudio.converter.audio.Stereo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Decodes any audio/video file by letting the real FFmpeg program convert it to a plain 44.1 kHz stereo 16-bit
 * WAV, which is then read with {@link WavIO} (pure Java). This avoids relying on library-internal sample
 * buffers, and FFmpeg itself takes care of resampling, down/up-mixing, cover-art streams and odd metadata.
 */
public final class FfmpegCli {

    private FfmpegCli() { }

    /** @param ffmpegExe path of the ffmpeg executable (or just "ffmpeg" if it is on PATH) */
    public static Stereo decode(String ffmpegExe, Path input) throws IOException {
        Path wav = Files.createTempFile("holosound-decode-", ".wav");
        Path log = Files.createTempFile("holosound-decode-", ".log");
        try {
            List<String> cmd = List.of(ffmpegExe, "-nostdin", "-hide_banner", "-loglevel", "error", "-y",
                    "-i", input.toString(),
                    "-map", "0:a:0",          // first audio stream only (ignores cover-art "video" streams)
                    "-vn", "-sn", "-dn",
                    "-map_metadata", "-1",
                    "-ac", "2", "-ar", "44100",
                    "-c:a", "pcm_s16le", "-f", "wav",
                    wav.toString());
            Process p = new ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            boolean finished;
            try {
                finished = p.waitFor(10, TimeUnit.MINUTES);
            } catch (InterruptedException e) {
                p.destroyForcibly();
                Thread.currentThread().interrupt();
                throw new IOException("Decoding was interrupted", e);
            }
            if (!finished) {
                p.destroyForcibly();
                throw new IOException("FFmpeg took too long to decode this file");
            }
            if (p.exitValue() != 0) {
                String why = Files.readString(log, StandardCharsets.UTF_8).trim();
                throw new IOException("FFmpeg could not read this file: " + (why.isEmpty() ? "exit " + p.exitValue() : why));
            }
            WavIO.Decoded d = WavIO.read(wav);
            if (d.sampleRate() != 44_100 || d.audio().length() == 0) {
                throw new IOException("Unexpected FFmpeg output (rate " + d.sampleRate() + ", " + d.audio().length() + " samples)");
            }
            return d.audio();
        } finally {
            Files.deleteIfExists(wav);
            Files.deleteIfExists(log);
        }
    }
}
