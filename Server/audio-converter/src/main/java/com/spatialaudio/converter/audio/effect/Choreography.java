package com.spatialaudio.converter.audio.effect;

import com.spatialaudio.converter.audio.spatial.AngleTrack;
import com.spatialaudio.converter.audio.spatial.AngleTrack.Goal;
import com.spatialaudio.converter.audio.spatial.AngleTrack.Segment;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The 16D "director": decides, section by section, where the voice and where the instruments are.
 *
 * <pre>
 *  SPLIT            voice hard left, instruments hard right          (the signature 16D look)
 *  OPPOSITE_SPIN    voice spins one way, instruments the other way
 *  TOGETHER_SPIN    voice and instruments circle in the same direction, same speed
 *  CHASE            both spin the same way but at different speeds - they drift apart and catch up
 *  SWAP             voice glides to the right, instruments glide to the left
 *  VOICE_CENTER     voice settles in front, instruments sweep around it
 * </pre>
 * The sequence is derived from a seed (song length) so the same file always gives the same result,
 * but different songs get different choreography. The piece always opens and closes with SPLIT.
 */
public final class Choreography {

    private enum Move { SPLIT, OPPOSITE_SPIN, TOGETHER_SPIN, CHASE, SWAP, VOICE_CENTER }

    public static final double VOICE_LEFT = -72;
    public static final double INSTRUMENTS_RIGHT = 72;

    private final AngleTrack voice;
    private final AngleTrack instruments;
    private final List<String> plan;

    private Choreography(AngleTrack voice, AngleTrack instruments, List<String> plan) {
        this.voice = voice;
        this.instruments = instruments;
        this.plan = plan;
    }

    public AngleTrack voice() {
        return voice;
    }

    public AngleTrack instruments() {
        return instruments;
    }

    /** Human readable timeline, handy for logs and tests. */
    public List<String> plan() {
        return plan;
    }

    public static Choreography create(double durationSec, long seed) {
        Random rnd = new Random(seed);
        List<Segment> voiceSegs = new ArrayList<>();
        List<Segment> instSegs = new ArrayList<>();
        List<String> plan = new ArrayList<>();

        double t = 0;
        Move previous = null;
        boolean first = true;
        while (t < durationSec) {
            Move move;
            double len;
            if (first) {
                move = Move.SPLIT;
                len = Math.min(14, Math.max(6, durationSec * 0.12));
                first = false;
            } else if (durationSec - t < 16) {
                move = Move.SPLIT;
                len = durationSec - t + 1;
            } else {
                move = pick(rnd, previous);
                len = 9 + rnd.nextDouble() * 9; // 9..18 s per section
            }
            if (move == Move.SPLIT && previous == Move.SPLIT) {
                t += len;               // same look continues - no need for a new section
                continue;
            }
            double dir = rnd.nextBoolean() ? 1 : -1;
            double speedA = (22 + rnd.nextDouble() * 20) * dir;   // 22..42 deg/s = one circle in 9..16 s
            double speedB = speedA * (0.55 + rnd.nextDouble() * 0.35);

            switch (move) {
                case SPLIT -> {
                    voiceSegs.add(new Segment(t, Goal.hold(VOICE_LEFT)));
                    instSegs.add(new Segment(t, Goal.hold(INSTRUMENTS_RIGHT)));
                }
                case OPPOSITE_SPIN -> {
                    voiceSegs.add(new Segment(t, Goal.spin(speedA)));
                    instSegs.add(new Segment(t, Goal.spin(-speedA * 0.9)));
                }
                case TOGETHER_SPIN -> {
                    // first MEET at one point in front (so voice and instruments really come from the
                    // same direction), then circle the head together, locked side by side
                    double meet = 3.5;
                    voiceSegs.add(new Segment(t, Goal.hold(0)));
                    instSegs.add(new Segment(t, Goal.hold(0)));
                    voiceSegs.add(new Segment(t + meet, Goal.spin(speedA)));
                    instSegs.add(new Segment(t + meet, Goal.spin(speedA)));
                    len = Math.max(len, meet + 7);
                }
                case CHASE -> {
                    voiceSegs.add(new Segment(t, Goal.spin(speedA)));
                    instSegs.add(new Segment(t, Goal.spin(speedB)));
                }
                case SWAP -> {
                    voiceSegs.add(new Segment(t, Goal.hold(-VOICE_LEFT)));
                    instSegs.add(new Segment(t, Goal.hold(-INSTRUMENTS_RIGHT)));
                }
                case VOICE_CENTER -> {
                    voiceSegs.add(new Segment(t, Goal.hold(0)));
                    instSegs.add(new Segment(t, Goal.spin(speedA)));
                }
            }
            plan.add(String.format("%6.1fs  %s", t, move));
            previous = move;
            t += len;
        }
        AngleTrack v = AngleTrack.build(VOICE_LEFT, voiceSegs, durationSec, 1.6, 70, 0.9);
        AngleTrack i = AngleTrack.build(INSTRUMENTS_RIGHT, instSegs, durationSec, 1.6, 70, 1.1);
        return new Choreography(v, i, plan);
    }

    private static Move pick(Random rnd, Move previous) {
        // SPLIT is the signature look, so it comes back often (weight 3), the rest weight 2 each
        Move[] bag = {Move.SPLIT, Move.SPLIT, Move.SPLIT, Move.OPPOSITE_SPIN, Move.OPPOSITE_SPIN,
                Move.TOGETHER_SPIN, Move.TOGETHER_SPIN, Move.CHASE, Move.CHASE, Move.SWAP, Move.SWAP,
                Move.VOICE_CENTER, Move.VOICE_CENTER};
        Move m;
        do {
            m = bag[rnd.nextInt(bag.length)];
        } while (m == previous);
        return m;
    }
}
