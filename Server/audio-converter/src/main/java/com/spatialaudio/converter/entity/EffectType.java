package com.spatialaudio.converter.entity;

import java.util.Locale;

/** The three effects HoloSound can apply. Plain enum (no JPA imports) so the audio engine can use it too. */
public enum EffectType {
    THREE_D("3D"),
    EIGHT_D("8D"),
    SIXTEEN_D("16D");

    private final String label;

    EffectType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Accepts "3d", "8D", "16d", "THREE_D", "eight_d", ... */
    public static EffectType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("effect is required (3D, 8D or 16D)");
        }
        String v = raw.trim().toUpperCase(Locale.ROOT).replace("-", "").replace(" ", "");
        return switch (v) {
            case "3D", "THREE_D", "THREED" -> THREE_D;
            case "8D", "EIGHT_D", "EIGHTD" -> EIGHT_D;
            case "16D", "SIXTEEN_D", "SIXTEEND" -> SIXTEEN_D;
            default -> throw new IllegalArgumentException("Unknown effect '" + raw + "'. Use 3D, 8D or 16D.");
        };
    }
}
