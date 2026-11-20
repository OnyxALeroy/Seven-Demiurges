package com.onyxleroy.sevendemiurges.battle;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnPlanTest {

    private Combatant owner() {
        return new Combatant("hero", "Hero", 10, 5, true);
    }

    private Combatant target() {
        return new Combatant("enemy", "Enemy", 10, 5, false);
    }

    @Test
    void refusesActionsBeyondTheBudget() {
        TurnPlan plan = new TurnPlan(owner());

        assertTrue(plan.add(BattleAction.attack("A", 4, 5), target(), 7));
        assertTrue(plan.add(BattleAction.attack("B", 3, 5), target(), 7));
        assertFalse(plan.add(BattleAction.attack("C", 1, 5), target(), 7));
        assertEquals(7, plan.getUsedNotches());
    }

    @Test
    void refusesNullAction() {
        TurnPlan plan = new TurnPlan(owner());

        assertFalse(plan.add(null, target(), 7));
    }

    @Test
    void buildsSequentialIntents() {
        TurnPlan plan = new TurnPlan(owner());
        plan.add(BattleAction.attack("A", 2, 5), target(), 7);
        plan.add(BattleAction.attack("B", 3, 5), target(), 7);

        List<ActionIntent> intents = plan.buildIntents(7);

        assertEquals(2, intents.size());
        assertEquals(1, intents.get(0).getStartNotch());
        assertEquals(2, intents.get(0).getEndNotch());
        assertEquals(3, intents.get(1).getStartNotch());
        assertEquals(5, intents.get(1).getEndNotch());
    }
}
