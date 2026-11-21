package com.onyxleroy.sevendemiurges.battle;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnPlanTest {

    private Combatant owner() {
        return new Combatant("hero", "Hero", 10, 8, true);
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

        List<ActionIntent> intents = plan.buildIntents(BattleConfig.defaults(), owner().getSpeed());

        assertEquals(2, intents.size());
        assertEquals(0f, intents.get(0).getStartTime(), 0.0001f);
        assertEquals(1.2f, intents.get(0).getEndTime(), 0.0001f);
        assertEquals(1.2f, intents.get(1).getStartTime(), 0.0001f);
        assertEquals(3f, intents.get(1).getEndTime(), 0.0001f);
    }

    @Test
    void budgetScalesWithSpeed() {
        BattleConfig config = BattleConfig.defaults();

        assertEquals(3, config.budgetFor(4));
        assertEquals(5, config.budgetFor(6));
        assertEquals(7, config.budgetFor(8));
        assertEquals(8, config.budgetFor(10));
        assertEquals(10, config.budgetFor(12));
    }
}
