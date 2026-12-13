import com.spatialaudio.converter.audio.AudioEngine;
import com.spatialaudio.converter.audio.ProgressListener;
import com.spatialaudio.converter.audio.codec.WavIO;
import com.spatialaudio.converter.audio.separation.FallbackSeparator;
import com.spatialaudio.converter.entity.EffectType;

import java.nio.file.Path;

/**
 * Convert a 44.1 kHz WAV from the command line - no Spring, no database, no FFmpeg.
 * Handy to hear and tune the effects quickly. See run-local-convert.sh.
 *
 *   java -cp out:tools-out LocalConvert song.wav 8D song-8d.wav
 *
 * NOTE: 16D here uses the low-quality fallback separator (no AI model), so it only demonstrates the movement.
 */
public class LocalConvert {
    public static void main(String[] a) throws Exception {
        if (a.length != 3) {
            System.err.println("usage: LocalConvert <in.wav 44.1kHz> <3D|8D|16D> <out.wav>");
            System.exit(2);
        }
        var in = WavIO.read(Path.of(a[0]));
        if (in.sampleRate() != 44100) {
            System.err.println("Input must be 44100 Hz (found " + in.sampleRate() + "). Convert it first, e.g. ffmpeg -i x.mp3 -ar 44100 x.wav");
            System.exit(2);
        }
        EffectType effect = EffectType.parse(a[1]);
        AudioEngine engine = new AudioEngine(new FallbackSeparator());
        long t0 = System.currentTimeMillis();
        var out = engine.process(in.audio(), 44100, effect,
                (p, m) -> System.out.printf("\r%3d%%  %-40s", p, m));
        WavIO.write(Path.of(a[2]), out, 44100);
        System.out.printf("%nDone in %.1f s -> %s%n", (System.currentTimeMillis() - t0) / 1000.0, a[2]);
    }
}
