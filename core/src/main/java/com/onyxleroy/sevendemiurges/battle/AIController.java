package com.onyxleroy.sevendemiurges.battle;

import com.onyxleroy.sevendemiurges.data.BattleData;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Construit des plans déterministes pour les ennemis : aucune entrée, aucun bonus. */
public final class AIController {
    public Map<BattleEntity, TurnPlan> buildPlans(BattleData data, BattleConfig config) {
        Map<BattleEntity, TurnPlan> plans = new LinkedHashMap<>();
        for (BattleEntity enemy : data.getEnemies()) {
            if (!enemy.isAlive()) continue;
            int maxNotches = config.budgetFor(enemy.getSpeed());
            TurnPlan plan = new TurnPlan(enemy);
            while (true) {
                BattleEntity target = firstLiving(data.getParty());
                if (target == null) break;
                int remaining = maxNotches - plan.getUsedNotches();
                BattleAction action = remaining >= BattleActions.HEAVY_STRIKE.notchCost()
                    ? BattleActions.HEAVY_STRIKE
                    : BattleActions.QUICK_STRIKE;
                if (!plan.add(action, target, maxNotches)) break;
            }
            plans.put(enemy, plan);
        }
        return plans;
    }

    private BattleEntity firstLiving(List<BattleEntity> team) {
        for (BattleEntity entity : team) {
            if (entity.isAlive()) return entity;
        }
        return null;
    }
}
