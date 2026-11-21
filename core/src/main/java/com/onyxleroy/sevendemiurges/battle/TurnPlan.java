package com.onyxleroy.sevendemiurges.battle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** File d'actions d'une entité pour un tour, limitée par son budget de notches. */
public final class TurnPlan {
    public record Request(BattleAction action, BattleEntity target) {
        public Request {
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(target, "target");
        }
    }

    private final BattleEntity owner;
    private final List<Request> requests = new ArrayList<>();
    private int usedNotches;

    public TurnPlan(BattleEntity owner) {
        this.owner = Objects.requireNonNull(owner, "owner");
    }

    public BattleEntity getOwner() {
        return owner;
    }

    public int getUsedNotches() {
        return usedNotches;
    }

    public List<Request> getRequests() {
        return Collections.unmodifiableList(requests);
    }

    public boolean canAdd(BattleAction action, int maxNotches) {
        return action != null
            && action.notchCost() > 0
            && usedNotches + action.notchCost() <= maxNotches;
    }

    public boolean add(BattleAction action, BattleEntity target, int maxNotches) {
        if (!canAdd(action, maxNotches)) return false;
        requests.add(new Request(action, target));
        usedNotches += action.notchCost();
        return true;
    }

    /** Convertit la file en intents datés selon le rythme d'accrétion de l'entité. */
    public List<ActionIntent> buildIntents(BattleConfig config, int speed) {
        Objects.requireNonNull(config, "config");
        int budget = config.budgetFor(speed);
        if (usedNotches > budget) {
            throw new IllegalStateException("TurnPlan exceeds the notch budget");
        }
        List<ActionIntent> intents = new ArrayList<>();
        int cumulative = 0;
        for (Request request : requests) {
            int next = cumulative + request.action().notchCost();
            if (next > budget) {
                throw new IllegalStateException("TurnPlan exceeds the notch budget");
            }
            intents.add(new ActionIntent(owner, request.action(), request.target(),
                config.endTime(cumulative, speed), config.endTime(next, speed)));
            cumulative = next;
        }
        return intents;
    }
}
