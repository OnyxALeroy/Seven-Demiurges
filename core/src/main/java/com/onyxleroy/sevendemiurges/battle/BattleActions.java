package com.onyxleroy.sevendemiurges.battle;

/** Actions disponibles pour la démonstration de combat. */
public final class BattleActions {
    private BattleActions() {}

    public static final BattleAction QUICK_STRIKE = BattleAction.attack("Coup rapide", 2, 5);
    public static final BattleAction HEAVY_STRIKE = BattleAction.attack("Frappe lourde", 4, 11);
    public static final BattleAction HEAL = BattleAction.heal("Soin", 3, 8);
}
