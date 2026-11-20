package com.onyxleroy.sevendemiurges.battle;

/** Combattant concret, sans comportement propre : le plan vient du joueur ou de l'IA. */
public class Combatant extends BattleEntity {
    public Combatant(String id, String name, int maxHp, int speed, boolean playerControlled) {
        super(id, name, maxHp, speed, playerControlled);
    }
}
