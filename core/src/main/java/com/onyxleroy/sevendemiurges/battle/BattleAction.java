package com.onyxleroy.sevendemiurges.battle;

/** Contrat d'une action de combat. Une action occupe un nombre fixe de notches. */
public interface BattleAction {
    String label();

    int notchCost();

    TargetType targetType();

    void resolve(BattleEntity user, BattleEntity target, BonusTier bonus);

    static BattleAction attack(String label, int cost, int power) {
        return new SimpleBattleAction(label, cost, TargetType.ENEMY, power, false);
    }

    static BattleAction heal(String label, int cost, int power) {
        return new SimpleBattleAction(label, cost, TargetType.ALLY, power, true);
    }
}
