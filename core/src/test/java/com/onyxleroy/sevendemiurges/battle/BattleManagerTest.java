package com.onyxleroy.sevendemiurges.battle;

import com.badlogic.gdx.Input.Keys;
import com.onyxleroy.sevendemiurges.data.BattleData;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleManagerTest {

    private static void advance(BattleManager manager, float seconds) {
        float step = 1f / 60f;
        for (float elapsed = 0f; elapsed < seconds; elapsed += step) {
            manager.update(step);
        }
    }

    private static BattleManager simpleBattle(Combatant hero, Combatant enemy) {
        BattleData data = new BattleData();
        data.addParty(hero);
        data.addEnemy(enemy);
        return new BattleManager(data);
    }

    @Test
    void battleEndsWithVictoryWhenAllEnemiesAreDefeated() {
        Combatant hero = new Combatant("h", "Hero", 30, 10, true);
        Combatant enemy = new Combatant("e", "Enemy", 5, 5, false);
        BattleManager manager = simpleBattle(hero, enemy);
        manager.startBattle();

        TurnPlan heroPlan = new TurnPlan(hero);
        heroPlan.add(BattleAction.attack("Frappe", 1, 10), enemy, 7);
        manager.submitPlans(Map.of(hero, heroPlan, enemy, new TurnPlan(enemy)));

        advance(manager, 2f);

        assertEquals(BattleManager.BattleResult.VICTORY, manager.getResult());
        assertTrue(manager.hasEnded());
    }

    @Test
    void battleEndsWithDefeatWhenAllPartyMembersAreDefeated() {
        Combatant hero = new Combatant("h", "Hero", 5, 10, true);
        Combatant enemy = new Combatant("e", "Enemy", 30, 5, false);
        BattleManager manager = simpleBattle(hero, enemy);
        manager.startBattle();

        TurnPlan enemyPlan = new TurnPlan(enemy);
        enemyPlan.add(BattleAction.attack("Frappe", 1, 10), hero, 7);
        manager.submitPlans(Map.of(hero, new TurnPlan(hero), enemy, enemyPlan));

        advance(manager, 2f);

        assertEquals(BattleManager.BattleResult.DEFEAT, manager.getResult());
    }

    @Test
    void battleRequiresBothTeams() {
        assertThrows(IllegalArgumentException.class, () -> new BattleManager(new BattleData()));
    }

    @Test
    void startsInPlanningThenResolvesThenStartsNextTurn() {
        Combatant hero = new Combatant("h", "Hero", 30, 10, true);
        Combatant enemy = new Combatant("e", "Enemy", 30, 5, false);
        BattleManager manager = simpleBattle(hero, enemy);

        manager.startBattle();
        assertEquals(BattleManager.State.PLANNING, manager.getState());
        assertEquals(1, manager.getTurn());

        manager.submitPlans(Map.of(hero, new TurnPlan(hero), enemy, new TurnPlan(enemy)));
        assertEquals(BattleManager.State.RESOLVING, manager.getState());

        advance(manager, 5f);

        assertEquals(BattleManager.State.PLANNING, manager.getState());
        assertEquals(2, manager.getTurn());
    }

    @Test
    void rejectsPlansMissingAnEntity() {
        Combatant hero = new Combatant("h", "Hero", 30, 10, true);
        Combatant enemy = new Combatant("e", "Enemy", 30, 5, false);
        BattleManager manager = simpleBattle(hero, enemy);
        manager.startBattle();

        assertThrows(IllegalArgumentException.class,
            () -> manager.submitPlans(Map.of(hero, new TurnPlan(hero))));
    }

    @Test
    void rejectsAnEnemyActionTargetingItsOwnTeam() {
        Combatant hero = new Combatant("h", "Hero", 30, 10, true);
        Combatant enemy = new Combatant("e", "Enemy", 30, 5, false);
        BattleManager manager = simpleBattle(hero, enemy);
        manager.startBattle();

        TurnPlan enemyPlan = new TurnPlan(enemy);
        enemyPlan.add(BattleAction.attack("Frappe", 1, 5), enemy, 7);

        assertThrows(IllegalArgumentException.class,
            () -> manager.submitPlans(Map.of(hero, new TurnPlan(hero), enemy, enemyPlan)));
    }

    @Test
    void resolvesEqualTimeActionsInPlanningOrderWhenSpeedsMatch() {
        BattleData data = new BattleData();
        Combatant hero1 = new Combatant("h1", "Hero 1", 30, 10, true);
        Combatant hero2 = new Combatant("h2", "Hero 2", 30, 10, true);
        Combatant enemy1 = new Combatant("e1", "Enemy 1", 100, 5, false);
        Combatant enemy2 = new Combatant("e2", "Enemy 2", 100, 5, false);
        data.addParty(hero1);
        data.addParty(hero2);
        data.addEnemy(enemy1);
        data.addEnemy(enemy2);
        BattleManager manager = new BattleManager(data, new BattleConfig(7, 0.5f, 0.2f, 0.5f));
        manager.startBattle();

        TurnPlan plan1 = new TurnPlan(hero1);
        plan1.add(BattleAction.attack("A", 1, 5), enemy1, 7);
        TurnPlan plan2 = new TurnPlan(hero2);
        plan2.add(BattleAction.attack("B", 1, 5), enemy2, 7);
        manager.submitPlans(Map.of(
            hero1, plan1,
            hero2, plan2,
            enemy1, new TurnPlan(enemy1),
            enemy2, new TurnPlan(enemy2)));

        advance(manager, 1f);

        List<BattleEntity> resolvedActors = manager.drainEvents().stream()
            .filter(event -> event.type() == BattleEvent.Type.ACTION_RESOLVED)
            .map(BattleEvent::actor)
            .toList();
        assertEquals(List.of(hero1, hero2), resolvedActors);
    }

    @Test
    void retargetsWhenTheChosenTargetDiesBeforeResolution() {
        BattleData data = new BattleData();
        Combatant hero1 = new Combatant("h1", "Hero 1", 30, 10, true);
        Combatant hero2 = new Combatant("h2", "Hero 2", 30, 10, true);
        Combatant enemy1 = new Combatant("e1", "Enemy 1", 5, 5, false);
        Combatant enemy2 = new Combatant("e2", "Enemy 2", 100, 5, false);
        data.addParty(hero1);
        data.addParty(hero2);
        data.addEnemy(enemy1);
        data.addEnemy(enemy2);
        BattleManager manager = new BattleManager(data, new BattleConfig(7, 0.5f, 0.2f, 0.5f));
        manager.startBattle();

        TurnPlan plan1 = new TurnPlan(hero1);
        plan1.add(BattleAction.attack("A", 1, 10), enemy1, 7);
        TurnPlan plan2 = new TurnPlan(hero2);
        plan2.add(BattleAction.attack("B", 1, 10), enemy1, 7);
        manager.submitPlans(Map.of(
            hero1, plan1,
            hero2, plan2,
            enemy1, new TurnPlan(enemy1),
            enemy2, new TurnPlan(enemy2)));

        advance(manager, 1f);

        assertEquals(0, enemy1.getCurrentHp());
        assertEquals(90, enemy2.getCurrentHp());
    }

    @Test
    void cancelsActionWhenActorDiesBeforeResolution() {
        Combatant hero = new Combatant("h", "Hero", 30, 10, true);
        Combatant enemy = new Combatant("e", "Enemy", 5, 5, false);
        BattleManager manager = simpleBattle(hero, enemy);
        manager.startBattle();

        TurnPlan heroPlan = new TurnPlan(hero);
        heroPlan.add(BattleAction.attack("Frappe", 1, 10), enemy, 7);
        TurnPlan enemyPlan = new TurnPlan(enemy);
        enemyPlan.add(BattleAction.attack("Gros coup", 4, 10), hero, 7);
        manager.submitPlans(Map.of(hero, heroPlan, enemy, enemyPlan));

        advance(manager, 4f);

        assertEquals(hero.getMaxHp(), hero.getCurrentHp());
        assertTrue(manager.getIntents().stream().anyMatch(ActionIntent::isCancelled));
        assertTrue(manager.drainEvents().stream()
            .anyMatch(event -> event.type() == BattleEvent.Type.ACTION_CANCELLED));
    }

    @Test
    void aiActionsNeverReceiveATimingBonus() {
        Combatant hero = new Combatant("h", "Hero", 100, 10, true);
        Combatant enemy = new Combatant("e", "Enemy", 30, 5, false);
        BattleManager manager = simpleBattle(hero, enemy);
        manager.startBattle();

        TurnPlan enemyPlan = new TurnPlan(enemy);
        enemyPlan.add(BattleAction.attack("Frappe", 1, 10), hero, 7);
        manager.submitPlans(Map.of(hero, new TurnPlan(hero), enemy, enemyPlan));

        advance(manager, 2f);

        assertEquals(90, hero.getCurrentHp());
    }

    @Test
    void fasterEntityResolvesFirstWhenTimesAreEqual() {
        BattleData data = new BattleData();
        Combatant fast = new Combatant("fast", "Fast", 50, 12, true);
        Combatant slow = new Combatant("slow", "Slow", 50, 8, true);
        Combatant enemy = new Combatant("e", "Enemy", 200, 5, false);
        data.addParty(fast);
        data.addParty(slow);
        data.addEnemy(enemy);
        BattleManager manager = new BattleManager(data, BattleConfig.defaults());
        manager.startBattle();

        TurnPlan fastPlan = new TurnPlan(fast);
        fastPlan.add(BattleAction.attack("A", 3, 5), enemy, manager.budgetOf(fast));
        TurnPlan slowPlan = new TurnPlan(slow);
        slowPlan.add(BattleAction.attack("B", 2, 5), enemy, manager.budgetOf(slow));
        manager.submitPlans(Map.of(fast, fastPlan, slow, slowPlan, enemy, new TurnPlan(enemy)));

        advance(manager, 2f);

        List<BattleEntity> resolvedActors = manager.drainEvents().stream()
            .filter(event -> event.type() == BattleEvent.Type.ACTION_RESOLVED)
            .map(BattleEvent::actor)
            .toList();
        assertEquals(List.of(fast, slow), resolvedActors);
    }

    @Test
    void rejectsPlanBeyondSpeedBudget() {
        Combatant hero = new Combatant("h", "Hero", 30, 8, true);
        Combatant brute = new Combatant("e", "Brute", 30, 4, false);
        BattleManager manager = simpleBattle(hero, brute);
        manager.startBattle();

        TurnPlan brutePlan = new TurnPlan(brute);
        brutePlan.add(BattleAction.attack("Lourd", 4, 10), hero, 7);

        assertThrows(IllegalArgumentException.class,
            () -> manager.submitPlans(Map.of(hero, new TurnPlan(hero), brute, brutePlan)));
    }

    private record TimingSetup(BattleManager manager, Combatant hero, Combatant enemy) {}

    private TimingSetup timingSetup() {
        BattleData data = new BattleData();
        Combatant hero = new Combatant("h", "Hero", 100, 8, true);
        Combatant enemy = new Combatant("e", "Enemy", 100, 5, false);
        data.addParty(hero);
        data.addEnemy(enemy);
        BattleManager manager = new BattleManager(data, new BattleConfig(7, 1f, 0.4f, 0.5f));
        manager.startBattle();
        manager.getInput().bind(Keys.J, hero);

        TurnPlan heroPlan = new TurnPlan(hero);
        heroPlan.add(BattleAction.attack("Frappe", 1, 10), enemy, 7);
        manager.submitPlans(Map.of(hero, heroPlan, enemy, new TurnPlan(enemy)));
        return new TimingSetup(manager, hero, enemy);
    }

    @Test
    void perfectTimingGrantsFullBonus() {
        TimingSetup setup = timingSetup();
        setup.manager().getInput().press(Keys.J, 1f);

        advance(setup.manager(), 1.5f);

        assertEquals(85, setup.enemy().getCurrentHp());
    }

    @Test
    void goodTimingGrantsPartialBonus() {
        TimingSetup setup = timingSetup();
        setup.manager().getInput().press(Keys.J, 1.15f);

        advance(setup.manager(), 1.5f);

        assertEquals(88, setup.enemy().getCurrentHp());
    }

    @Test
    void inputDuringTheLateHalfOfTheWindowGrantsBonus() {
        TimingSetup setup = timingSetup();

        advance(setup.manager(), 1.15f);
        setup.manager().getInput().press(Keys.J, setup.manager().getTime());
        advance(setup.manager(), 0.2f);

        assertEquals(88, setup.enemy().getCurrentHp());
    }

    @Test
    void missingInputKeepsBaseEffect() {
        TimingSetup setup = timingSetup();

        advance(setup.manager(), 1.5f);

        assertEquals(90, setup.enemy().getCurrentHp());
        assertEquals(BonusTier.MISS, setup.manager().getIntents().get(0).getBonus());
    }

    @Test
    void inputOutsideTheWindowIsIgnored() {
        TimingSetup setup = timingSetup();
        setup.manager().getInput().press(Keys.J, 0.4f);

        advance(setup.manager(), 1.5f);

        assertEquals(90, setup.enemy().getCurrentHp());
    }
}
