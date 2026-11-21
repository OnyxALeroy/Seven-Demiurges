package com.onyxleroy.sevendemiurges.battle;

/** Paramètres du système de combat à notches. */
public record BattleConfig(int notchesPerTurn, float notchDuration, float inputWindow,
                           float perfectRatio, float referenceSpeed) {
    public BattleConfig(int notchesPerTurn, float notchDuration, float inputWindow, float perfectRatio) {
        this(notchesPerTurn, notchDuration, inputWindow, perfectRatio, 8f);
    }

    public BattleConfig {
        if (notchesPerTurn <= 0) throw new IllegalArgumentException("notchesPerTurn must be positive");
        if (notchDuration <= 0f) throw new IllegalArgumentException("notchDuration must be positive");
        if (inputWindow <= 0f || inputWindow >= notchDuration) {
            throw new IllegalArgumentException("inputWindow must fit inside one notch");
        }
        if (perfectRatio <= 0f || perfectRatio >= 1f) {
            throw new IllegalArgumentException("perfectRatio must be between 0 and 1");
        }
        if (referenceSpeed <= 0f) throw new IllegalArgumentException("referenceSpeed must be positive");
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

    /** Notches gagnées par seconde : referenceSpeed gagne une notch par notchDuration. */
    public float notchRate(int speed) {
        if (speed <= 0) throw new IllegalArgumentException("speed must be positive");
        return speed / (referenceSpeed * notchDuration);
    }

    /** Nombre maximal de notches gagnables pendant la phase d'accrétion du tour. */
    public int budgetFor(int speed) {
        if (speed <= 0) throw new IllegalArgumentException("speed must be positive");
        return (int) Math.floor(notchesPerTurn * (float) speed / referenceSpeed);
    }

    /** Instant de résolution d'une action ayant consommé cumulativeCost notches. */
    public float endTime(int cumulativeCost, int speed) {
        return cumulativeCost / notchRate(speed);
    }
}
