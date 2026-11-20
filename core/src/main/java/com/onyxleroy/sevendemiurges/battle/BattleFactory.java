package com.onyxleroy.sevendemiurges.battle;

import com.onyxleroy.sevendemiurges.data.BattleData;

/** Construit une bataille de démonstration (3 héros contre 3 ennemis). */
public final class BattleFactory {
    private BattleFactory() {}

    public static BattleData createDefaultBattle() {
        BattleData data = new BattleData();
        data.addParty(new Combatant("hero-1", "Aria", 30, 10, true));
        data.addParty(new Combatant("hero-2", "Bram", 34, 8, true));
        data.addParty(new Combatant("hero-3", "Cyr", 26, 12, true));
        data.addEnemy(new Combatant("enemy-1", "Gobelin", 22, 6, false));
        data.addEnemy(new Combatant("enemy-2", "Loup", 18, 9, false));
        data.addEnemy(new Combatant("enemy-3", "Brute", 30, 4, false));
        return data;
    }
}
