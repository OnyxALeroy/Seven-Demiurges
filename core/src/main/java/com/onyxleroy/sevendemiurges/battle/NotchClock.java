package com.onyxleroy.sevendemiurges.battle;

import java.util.ArrayList;
import java.util.List;

/** Horloge du tour : avance en secondes et signale les notches franchies. */
public final class NotchClock {
    private final BattleConfig config;
    private float time;
    private int lastNotch;

    public NotchClock(BattleConfig config) {
        this.config = config;
        reset();
    }

    public void reset() {
        time = 0f;
        lastNotch = 0;
    }

    public float getTime() {
        return time;
    }

    public int getNotch() {
        if (time <= 0f) return 1;
        return Math.min(config.notchesPerTurn(), (int) (time / config.notchDuration()) + 1);
    }

    public boolean isFinished() {
        return time >= config.turnDuration();
    }

    /** @return les notches nouvellement atteintes, dans l'ordre. */
    public List<Integer> advance(float delta) {
        List<Integer> entered = new ArrayList<>();
        time += Math.max(0f, delta);
        int notch = getNotch();
        while (lastNotch < notch) {
            entered.add(++lastNotch);
        }
        return entered;
    }
}
