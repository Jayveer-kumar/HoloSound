package com.spatialaudio.converter.audio.spatial;

/**
 * Precomputed azimuth-over-time curve (sampled at {@link #RATE} Hz, linearly interpolated).
 * Built by simulating a source with a velocity that eases towards a goal, so the movement is always
 * smooth - rotation can speed up, slow down, reverse or settle at a fixed angle without ever jumping.
 */
public final class AngleTrack implements BinauralPanner.Path {

    public static final int RATE = 100;

    private final float[] angles;
    private final double distance;

    private AngleTrack(float[] angles, double distance) {
        this.angles = angles;
        this.distance = distance;
    }

    @Override
    public double azimuthDeg(double tSec) {
        double pos = Math.max(0, tSec * RATE);
        int i = (int) pos;
        if (i >= angles.length - 1) {
            return angles[angles.length - 1];
        }
        double f = pos - i;
        return angles[i] * (1 - f) + angles[i + 1] * f;
    }

    @Override
    public double distance(double tSec) {
        return distance;
    }

    /** One instruction for a source: either spin at a speed, or glide to a fixed angle. */
    public record Goal(boolean hold, double value) {
        /** Spin continuously. Positive = clockwise seen from above (front -> right -> back -> left). */
        public static Goal spin(double degPerSec) {
            return new Goal(false, degPerSec);
        }

        /** Glide (shortest way round) to this azimuth and stay there. */
        public static Goal hold(double azimuthDeg) {
            return new Goal(true, azimuthDeg);
        }
    }

    /** A time-segment of the choreography: a goal for the source. */
    public record Segment(double startSec, Goal goal) { }

    /**
     * @param startAngle    where the source is at t=0
     * @param segments      sorted by startSec, first must start at 0
     * @param durationSec   total length to generate
     * @param responseSec   roughly how quickly the velocity follows a new goal (bigger = lazier, more graceful)
     * @param maxSpeedDeg   speed limit when gliding to a held angle
     */
    public static AngleTrack build(double startAngle, java.util.List<Segment> segments, double durationSec,
                                   double responseSec, double maxSpeedDeg, double distance) {
        int n = (int) Math.ceil(durationSec * RATE) + 2;
        float[] a = new float[n];
        double dt = 1.0 / RATE;
        double angle = startAngle;
        double vel = 0;
        int seg = 0;
        double k = 1.0 - Math.exp(-dt / Math.max(0.05, responseSec));
        // Holding an angle uses a CRITICALLY DAMPED spring (a = w^2*err - 2*w*v): it glides in and stops
        // exactly on target with no overshoot, so two sources told to meet really do meet.
        final double w = 1.3;
        for (int i = 0; i < n; i++) {
            double t = i * dt;
            while (seg + 1 < segments.size() && segments.get(seg + 1).startSec() <= t) {
                seg++;
            }
            Goal g = segments.get(seg).goal();
            if (g.hold()) {
                double diff = shortestDiff(g.value(), angle);
                vel += (w * w * diff - 2 * w * vel) * dt;
                vel = Math.max(-maxSpeedDeg, Math.min(maxSpeedDeg, vel));
            } else {
                vel += (g.value() - vel) * k;   // spin: velocity eases towards the requested speed
            }
            angle += vel * dt;
            a[i] = (float) angle;
        }
        return new AngleTrack(a, distance);
    }

    /** a - b wrapped to (-180, 180]. */
    static double shortestDiff(double a, double b) {
        double d = (a - b) % 360.0;
        if (d > 180) {
            d -= 360;
        } else if (d <= -180) {
            d += 360;
        }
        return d;
    }
}
