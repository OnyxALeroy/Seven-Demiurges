package com.onyxleroy.sevendemiurges.battle;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleInputTest {

    private Combatant hero() {
        return new Combatant("hero", "Hero", 10, 5, true);
    }

    @Test
    void bindsKeysToEntities() {
        BattleInput input = new BattleInput();
        Combatant hero = hero();

        input.bind(42, hero);

        assertEquals(hero, input.getEntity(42));
    }

    @Test
    void drainsPendingPresses() {
        BattleInput input = new BattleInput();
        Combatant hero = hero();
        input.bind(42, hero);

        input.press(42, 1.25f);

        List<BattleInput.Press> presses = input.drain();
        assertEquals(1, presses.size());
        assertEquals(hero, presses.get(0).entity());
        assertEquals(1.25f, presses.get(0).time());
        assertTrue(input.drain().isEmpty());
    }

    @Test
    void ignoresUnboundKeys() {
        BattleInput input = new BattleInput();

        input.press(99, 1f);

        assertTrue(input.drain().isEmpty());
        assertNull(input.getEntity(99));
    }
}
