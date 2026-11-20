package com.onyxleroy.sevendemiurges.battle;

/** Palier de timing d'une action joueur. NONE est réservé aux actions de l'IA. */
public enum BonusTier {
    NONE(1.0f),
    MISS(1.0f),
    GOOD(1.2f),
    PERFECT(1.5f);

    private final float multiplier;

    BonusTier(float multiplier) {
        this.multiplier = multiplier;
    }

    public float multiplier() {
        return multiplier;
    }
}
