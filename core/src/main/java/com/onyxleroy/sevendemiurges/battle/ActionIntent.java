package com.onyxleroy.sevendemiurges.battle;

import java.util.Objects;

/** Une action planifiée, avec sa position temporelle et son état d'exécution. */
public final class ActionIntent {
    private final BattleEntity actor;
    private final BattleAction action;
    private final float startTime;
    private final float endTime;
    private BattleEntity target;
    private BonusTier bonus;
    private boolean resolved;
    private boolean cancelled;

    public ActionIntent(BattleEntity actor, BattleAction action, BattleEntity target,
                        float startTime, float endTime) {
        this.actor = Objects.requireNonNull(actor, "actor");
        this.action = Objects.requireNonNull(action, "action");
        this.target = Objects.requireNonNull(target, "target");
        if (startTime < 0f || endTime < startTime) {
            throw new IllegalArgumentException("Invalid action timing");
        }
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public BattleEntity getActor() {
        return actor;
    }

    public BattleAction getAction() {
        return action;
    }

    public BattleEntity getTarget() {
        return target;
    }

    public void setTarget(BattleEntity target) {
        this.target = Objects.requireNonNull(target, "target");
    }

    public float getStartTime() {
        return startTime;
    }

    public float getEndTime() {
        return endTime;
    }

    public BonusTier getBonus() {
        return bonus;
    }

    public void setBonus(BonusTier bonus) {
        this.bonus = Objects.requireNonNull(bonus, "bonus");
    }

    public boolean hasBonus() {
        return bonus != null;
    }

    public boolean isResolved() {
        return resolved;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void markResolved() {
        resolved = true;
    }

    public void markCancelled() {
        resolved = true;
        cancelled = true;
    }
}
