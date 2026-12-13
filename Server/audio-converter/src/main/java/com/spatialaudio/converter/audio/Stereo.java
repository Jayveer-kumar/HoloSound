package com.spatialaudio.converter.audio;

/** Two equally long channels of float samples in the range -1..1. */
public record Stereo(float[] left, float[] right) {

    public Stereo {
        if (left.length != right.length) {
            throw new IllegalArgumentException("Channel length mismatch: " + left.length + " vs " + right.length);
        }
    }

    public int length() {
        return left.length;
    }

    public static Stereo silent(int n) {
        return new Stereo(new float[n], new float[n]);
    }
}
