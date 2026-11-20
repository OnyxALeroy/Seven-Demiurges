package com.onyxleroy.sevendemiurges.battle;

import java.util.Objects;

/** Action standard : dégâts ou soin, dont la puissance est multipliée par le bonus de timing. */
public final class SimpleBattleAction implements BattleAction {
    private final String label;
    private final int notchCost;
    private final TargetType targetType;
    private final int power;
    private final boolean healing;

    public SimpleBattleAction(String label, int notchCost, TargetType targetType, int power, boolean healing) {
        if (notchCost <= 0) throw new IllegalArgumentException("notchCost must be positive");
        if (power <= 0) throw new IllegalArgumentException("power must be positive");
        this.label = Objects.requireNonNull(label, "label");
        this.notchCost = notchCost;
        this.targetType = Objects.requireNonNull(targetType, "targetType");
        this.power = power;
        this.healing = healing;
    }

    @Override
    public String label() {
        return label;
    }

    @Override
    public int notchCost() {
        return notchCost;
    }

    @Override
    public TargetType targetType() {
        return targetType;
    }

    @Override
    public void resolve(BattleEntity user, BattleEntity target, BonusTier bonus) {
        if (target == null) return;
        int amount = Math.max(1, Math.round(power * bonus.multiplier()));
        if (healing) {
            target.heal(amount);
        } else {
            target.takeDamage(amount);
        }
    }
}
