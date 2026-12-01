package com.onyxleroy.sevendemiurges.battle;

import com.onyxleroy.sevendemiurges.data.BattleData;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Moteur de combat à notches. La simulation est indépendante de libGDX et avance via {@link #update(float)}.
 */
public final class BattleManager {
    public enum State { PLANNING, RESOLVING, TURN_END, VICTORY, DEFEAT }
    public enum BattleResult { VICTORY, DEFEAT }

    private static final float MAX_FRAME_DELTA = 0.25f;
    private static final float SIM_STEP = 1f / 120f;

    private final BattleData data;
    private final BattleConfig config;
    private final NotchClock clock;
    private final BattleInput input = new BattleInput();
    private final Deque<BattleEvent> events = new ArrayDeque<>();
    private final Set<ActionIntent> openWindows = new HashSet<>();

    private State state = State.PLANNING;
    private List<ActionIntent> intents = new ArrayList<>();
    private int turn;
    private BattleResult result;

    public BattleManager(BattleData data) {
        this(data, BattleConfig.defaults());
    }

    public BattleManager(BattleData data, BattleConfig config) {
        this.data = Objects.requireNonNull(data, "data");
        this.config = Objects.requireNonNull(config, "config");
        if (data.getParty().isEmpty() || data.getEnemies().isEmpty()) {
            throw new IllegalArgumentException("Battle requires at least one party member and one enemy");
        }
        this.clock = new NotchClock(config);
    }

    public void startBattle() {
        if (turn != 0) throw new IllegalStateException("Battle already started");
        beginTurn();
    }

    private void beginTurn() {
        turn++;
        state = State.PLANNING;
        intents = new ArrayList<>();
        openWindows.clear();
        clock.reset();
        input.clear();
        events.add(BattleEvent.turnStarted(turn));
    }

    /** Valide et enregistre les plans de toutes les entités vivantes, puis lance la résolution. */
    public void submitPlans(Map<BattleEntity, TurnPlan> plans) {
        if (state != State.PLANNING) throw new IllegalStateException("Not in planning phase");
        Objects.requireNonNull(plans, "plans");

        List<ActionIntent> built = new ArrayList<>();
        for (BattleEntity entity : data.getAll()) {
            if (!entity.isAlive()) continue;
            TurnPlan plan = plans.get(entity);
            if (plan == null) throw new IllegalArgumentException("Missing plan for " + entity.getName());
            if (plan.getOwner() != entity) throw new IllegalArgumentException("Plan owner mismatch for " + entity.getName());
            if (plan.getUsedNotches() > budgetOf(entity)) {
                throw new IllegalArgumentException("Plan exceeds notch budget for " + entity.getName());
            }
            List<ActionIntent> entityIntents = plan.buildIntents(config, entity.getSpeed());
            for (ActionIntent intent : entityIntents) {
                validateIntent(intent);
            }
            built.addAll(entityIntents);
        }

        built.sort(Comparator
            .comparingDouble((ActionIntent intent) -> intent.getEndTime())
            .thenComparing((left, right) -> Integer.compare(
                right.getActor().getSpeed(), left.getActor().getSpeed())));
        this.intents = built;
        this.state = State.RESOLVING;
    }

    private void validateIntent(ActionIntent intent) {
        BattleEntity target = intent.getTarget();
        if (!target.isAlive()) throw new IllegalArgumentException("Target is dead: " + target.getName());
        boolean actorInParty = data.getParty().contains(intent.getActor());
        boolean targetInParty = data.getParty().contains(target);
        switch (intent.getAction().targetType()) {
            case ENEMY -> {
                if (actorInParty == targetInParty) throw new IllegalArgumentException("ENEMY action needs an opposing target");
            }
            case ALLY -> {
                if (actorInParty != targetInParty) throw new IllegalArgumentException("ALLY action needs a same-team target");
            }
            case SELF -> {
                if (target != intent.getActor()) throw new IllegalArgumentException("SELF action needs the actor as target");
            }
        }
    }

    public void update(float delta) {
        if (state != State.RESOLVING) return;
        float remaining = Math.min(Math.max(delta, 0f), MAX_FRAME_DELTA);
        while (remaining > 0f && state == State.RESOLVING) {
            float step = Math.min(remaining, SIM_STEP);
            advance(step);
            remaining -= step;
        }
    }

    private void advance(float step) {
        for (int notch : clock.advance(step)) {
            events.add(BattleEvent.notchStarted(turn, notch));
        }
        float now = clock.getTime();

        for (BattleInput.Press press : input.drain()) {
            if (!press.entity().isPlayerControlled()) continue;
            ActionIntent intent = findOpenIntent(press.entity(), press.time());
            if (intent != null && !intent.hasBonus()) {
                intent.setBonus(tierFor(press.time(), intent));
            }
        }

        updateWindows(now);
        resolveDue(now);
        if (state != State.RESOLVING) return;

        if (clock.isFinished()) {
            state = State.TURN_END;
            events.add(BattleEvent.turnEnded(turn));
            beginTurn();
        }
    }

    private ActionIntent findOpenIntent(BattleEntity actor, float time) {
        for (ActionIntent intent : intents) {
            if (intent.isResolved() || intent.getActor() != actor) continue;
            float resolveTime = intent.getEndTime();
            if (Math.abs(time - resolveTime) <= config.windowHalfWidth()) {
                return intent;
            }
        }
        return null;
    }

    private BonusTier tierFor(float time, ActionIntent intent) {
        float offset = Math.abs(time - intent.getEndTime());
        float perfect = config.windowHalfWidth() * config.perfectRatio();
        return offset <= perfect ? BonusTier.PERFECT : BonusTier.GOOD;
    }

    private void updateWindows(float now) {
        Set<ActionIntent> stillOpen = new HashSet<>();
        for (ActionIntent intent : intents) {
            if (intent.isResolved() || !intent.getActor().isPlayerControlled() || !intent.getActor().isAlive()) continue;
            float resolveTime = intent.getEndTime();
            if (Math.abs(now - resolveTime) <= config.windowHalfWidth()) {
                stillOpen.add(intent);
                if (!openWindows.contains(intent)) {
                    events.add(BattleEvent.windowOpened(turn, clock.getNotch(), intent));
                }
            }
        }
        for (ActionIntent intent : openWindows) {
            if (!stillOpen.contains(intent)) {
                events.add(BattleEvent.windowClosed(turn, clock.getNotch(), intent));
            }
        }
        openWindows.clear();
        openWindows.addAll(stillOpen);
    }

    private void resolveDue(float now) {
        for (ActionIntent intent : intents) {
            if (intent.isResolved()) continue;
            if (!intent.getActor().isAlive()) {
                cancelIntent(intent, "acteur K.O.");
                continue;
            }
            if (now < intent.getEndTime() + config.windowHalfWidth()) continue;

            if (!intent.getTarget().isAlive()) {
                BattleEntity replacement = findReplacement(intent);
                if (replacement == null) {
                    cancelIntent(intent, "aucune cible disponible");
                    continue;
                }
                intent.setTarget(replacement);
            }

            BonusTier tier;
            if (intent.getActor().isPlayerControlled()) {
                tier = intent.hasBonus() ? intent.getBonus() : BonusTier.MISS;
            } else {
                tier = BonusTier.NONE;
            }
            intent.setBonus(tier);

            if (openWindows.remove(intent)) {
                events.add(BattleEvent.windowClosed(turn, clock.getNotch(), intent));
            }

            BattleEntity target = intent.getTarget();
            intent.getAction().resolve(intent.getActor(), target, tier);
            intent.markResolved();
            events.add(BattleEvent.actionResolved(turn, clock.getNotch(), intent, tier));

            if (!target.isAlive()) {
                events.add(BattleEvent.entityDied(turn, clock.getNotch(), target));
            }
            if (checkBattleEnd()) return;
        }
    }

    private void cancelIntent(ActionIntent intent, String reason) {
        intent.markCancelled();
        events.add(BattleEvent.actionCancelled(turn, clock.getNotch(), intent, reason));
    }

    private BattleEntity findReplacement(ActionIntent intent) {
        List<BattleEntity> pool;
        switch (intent.getAction().targetType()) {
            case ENEMY -> pool = data.getOpposingTeam(intent.getActor());
            case ALLY -> pool = data.getParty().contains(intent.getActor()) ? data.getParty() : data.getEnemies();
            case SELF -> {
                return intent.getActor().isAlive() ? intent.getActor() : null;
            }
            default -> {
                return null;
            }
        }
        for (BattleEntity entity : pool) {
            if (entity.isAlive()) return entity;
        }
        return null;
    }

    private boolean checkBattleEnd() {
        if (data.isPartyDead()) {
            finish(BattleResult.DEFEAT);
            return true;
        }
        if (data.areEnemiesDead()) {
            finish(BattleResult.VICTORY);
            return true;
        }
        return false;
    }

    private void finish(BattleResult battleResult) {
        this.result = battleResult;
        this.state = battleResult == BattleResult.VICTORY ? State.VICTORY : State.DEFEAT;
        for (ActionIntent intent : intents) {
            if (!intent.isResolved()) {
                cancelIntent(intent, "combat termine");
            }
        }
        events.add(BattleEvent.battleEnded(turn, battleResult.name()));
    }

    public State getState() {
        return state;
    }

    public BattleResult getResult() {
        return result;
    }

    public int getTurn() {
        return turn;
    }

    public int getCurrentNotch() {
        return clock.getNotch();
    }

    public float getTime() {
        return clock.getTime();
    }

    public BattleConfig getConfig() {
        return config;
    }

    /** Budget de notches d'une entité pour le tour courant, dérivé de sa vitesse. */
    public int budgetOf(BattleEntity entity) {
        return config.budgetFor(entity.getSpeed());
    }

    public BattleData getData() {
        return data;
    }

    public BattleInput getInput() {
        return input;
    }

    public List<ActionIntent> getIntents() {
        return Collections.unmodifiableList(intents);
    }

    public List<BattleEvent> drainEvents() {
        List<BattleEvent> drained = new ArrayList<>(events);
        events.clear();
        return drained;
    }

    public boolean hasEnded() {
        return state == State.VICTORY || state == State.DEFEAT;
    }
}
