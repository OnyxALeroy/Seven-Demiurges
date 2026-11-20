package com.onyxleroy.sevendemiurges.battle;

/** Paramètres du système de combat à notches. */
public record BattleConfig(int notchesPerTurn, float notchDuration, float inputWindow, float perfectRatio) {
    public BattleConfig {
        if (notchesPerTurn <= 0) throw new IllegalArgumentException("notchesPerTurn must be positive");
        if (notchDuration <= 0f) throw new IllegalArgumentException("notchDuration must be positive");
        if (inputWindow <= 0f || inputWindow >= notchDuration) {
            throw new IllegalArgumentException("inputWindow must fit inside one notch");
        }
        if (perfectRatio <= 0f || perfectRatio >= 1f) {
            throw new IllegalArgumentException("perfectRatio must be between 0 and 1");
        }
    }

    public static BattleConfig defaults() {
        return new BattleConfig(7, 0.6f, 0.24f, 0.4f);
    }

    public float windowHalfWidth() {
        return inputWindow / 2f;
    }

    public float turnDuration() {
        return notchesPerTurn * notchDuration + windowHalfWidth();
    }

    public float notchTime(int notch) {
        return notch * notchDuration;
    }
}
