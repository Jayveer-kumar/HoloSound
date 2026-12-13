package com.spatialaudio.converter.tools;

import com.spatialaudio.converter.audio.AudioEngine;
import com.spatialaudio.converter.audio.AudioSanitizer;
import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.Stereo;
import com.spatialaudio.converter.audio.codec.JavaCvCodec;
import com.spatialaudio.converter.audio.codec.WavIO;
import com.spatialaudio.converter.audio.separation.FallbackSeparator;
import com.spatialaudio.converter.entity.EffectType;

import javax.swing.JFileChooser;
import java.io.File;
import java.nio.file.Path;

/**
 * Standalone check (no Spring, no database): run this class's main() from your IDE, pick an mp3 and read the
 * printout. It shows, for the SAME file, what each decoder produced second by second, and then writes the 3D result
 * next to your song so you can play it directly in VLC / Windows Media Player.
 *
 * Reading the result:
 *   - "silent seconds 0 of N" for a decoder  -> that decoder is fine
 *   - a decoder with many silent seconds     -> THAT decoder is the cause of the missing sound
 */
public final class DecodeCheck {

    private static final int SR = JavaCvCodec.SAMPLE_RATE;

    private DecodeCheck() { }

    public static void main(String[] args) throws Exception {
        File song;
        if (args.length > 0) {
            song = new File(args[0]);
        } else {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Choose the mp3 that came out silent");
            if (fc.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) {
                System.out.println("No file chosen.");
                return;
            }
            song = fc.getSelectedFile();
        }
        System.out.println("File: " + song);
        System.out.println("ffmpeg program: " + safe(JavaCvCodec::ffmpegExecutable));

        Stereo cli = null;
        System.out.println("\n[1] Decode with the FFmpeg PROGRAM (what the server now uses first):");
        try {
            cli = FfmpegCliHolder.decode(song.toPath());
            describe(cli);
        } catch (Throwable t) {
            System.out.println("    FAILED: " + t);
        }

        System.out.println("\n[2] Decode with the in-process JavaCV grabber (what the server used before):");
        try {
            Stereo grab = JavaCvCodec.decodeInProcess(song.toPath());
            describe(grab);
        } catch (Throwable t) {
            System.out.println("    FAILED: " + t);
        }

        if (cli == null) {
            System.out.println("\nNo working decoder result, so no 3D file was written.");
            return;
        }
        System.out.println("\nEngine build: " + AudioEngine.BUILD);
        System.out.println("\n[3] Applying 3D to decoder [1] and writing a file you can play:");
        Stereo out = new AudioEngine(new FallbackSeparator())
                .process(cli, SR, EffectType.THREE_D, ProgressListener.NOOP);
        Path file = song.toPath().resolveSibling(stripExt(song.getName()) + "-3D-check.wav");
        WavIO.write(file, out, SR);
        Stereo back = WavIO.read(file).audio();
        System.out.println("    written: " + file);
        System.out.println("    read back from the file: " + AudioSanitizer.measure(back));
        System.out.println("    " + AudioSanitizer.profile(back, SR, 12));
        System.out.println("\nNow play that -3D-check.wav file in VLC with headphones.");
    }

    private static void describe(Stereo s) {
        System.out.println("    " + AudioSanitizer.measure(s) + String.format(" (%.1f s)", s.length() / (double) SR));
        System.out.println("    " + AudioSanitizer.profile(s, SR, 12));
    }

    private static String safe(java.util.function.Supplier<String> s) {
        try {
            return s.get();
        } catch (Throwable t) {
            return "NOT AVAILABLE: " + t;
        }
    }

    private static String stripExt(String n) {
        int d = n.lastIndexOf('.');
        return d > 0 ? n.substring(0, d) : n;
    }

    /** Thin wrapper so the check calls exactly what the server calls first. */
    private static final class FfmpegCliHolder {
        static Stereo decode(Path p) throws Exception {
            return com.spatialaudio.converter.audio.codec.FfmpegCli.decode(JavaCvCodec.ffmpegExecutable(), p);
        }
    }
}
