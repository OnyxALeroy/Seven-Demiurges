package com.onyxleroy.sevendemiurges.battle;

import java.util.Objects;

/** Une action planifiée, avec sa position et son état d'exécution sur la timeline. */
public final class ActionIntent {
    private final BattleEntity actor;
    private final BattleAction action;
    private final int startNotch;
    private final int endNotch;
    private BattleEntity target;
    private BonusTier bonus;
    private boolean resolved;

    public ActionIntent(BattleEntity actor, BattleAction action, BattleEntity target, int startNotch, int endNotch) {
        this.actor = Objects.requireNonNull(actor, "actor");
        this.action = Objects.requireNonNull(action, "action");
        this.target = Objects.requireNonNull(target, "target");
        this.startNotch = startNotch;
        this.endNotch = endNotch;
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

    public int getStartNotch() {
        return startNotch;
    }

    public int getEndNotch() {
        return endNotch;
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

    public void markResolved() {
        resolved = true;
    }
}
