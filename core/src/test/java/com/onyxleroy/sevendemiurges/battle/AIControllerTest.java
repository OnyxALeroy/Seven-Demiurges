package com.onyxleroy.sevendemiurges.battle;

import com.onyxleroy.sevendemiurges.data.BattleData;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AIControllerTest {

    private BattleData battle() {
        BattleData data = new BattleData();
        data.addParty(new Combatant("h1", "Hero 1", 30, 10, true));
        data.addParty(new Combatant("h2", "Hero 2", 30, 8, true));
        data.addEnemy(new Combatant("e1", "Enemy 1", 20, 6, false));
        data.addEnemy(new Combatant("e2", "Enemy 2", 20, 4, false));
        return data;
    }

    @Test
    void buildsAPlanForEachLivingEnemy() {
        BattleData data = battle();
        BattleConfig config = BattleConfig.defaults();

        Map<BattleEntity, TurnPlan> plans = new AIController().buildPlans(data, config);

        assertEquals(2, plans.size());
        for (BattleEntity enemy : data.getEnemies()) {
            TurnPlan plan = plans.get(enemy);
            assertTrue(plan.getUsedNotches() > 0);
            assertTrue(plan.getUsedNotches() <= config.budgetFor(enemy.getSpeed()));
            for (TurnPlan.Request request : plan.getRequests()) {
                assertTrue(data.getParty().contains(request.target()));
            }
        }
    }

    @Test
    void skipsDeadEnemies() {
        BattleData data = battle();
        data.getEnemies().get(0).takeDamage(999);

        Map<BattleEntity, TurnPlan> plans = new AIController().buildPlans(data, BattleConfig.defaults());

        assertFalse(plans.containsKey(data.getEnemies().get(0)));
        assertTrue(plans.containsKey(data.getEnemies().get(1)));
    }
}
