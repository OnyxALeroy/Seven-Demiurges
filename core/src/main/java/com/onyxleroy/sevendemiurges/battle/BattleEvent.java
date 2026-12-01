package com.onyxleroy.sevendemiurges.battle;

/** Événement émis par la simulation, consommé par la présentation. */
public record BattleEvent(
    Type type,
    int turn,
    int notch,
    BattleEntity actor,
    BattleEntity target,
    BattleAction action,
    BonusTier bonus,
    String text
) {
    public enum Type {
        TURN_STARTED,
        NOTCH_STARTED,
        INPUT_WINDOW_OPENED,
        INPUT_WINDOW_CLOSED,
        ACTION_RESOLVED,
        ACTION_CANCELLED,
        ENTITY_DIED,
        TURN_ENDED,
        BATTLE_ENDED
    }

    public static BattleEvent turnStarted(int turn) {
        return new BattleEvent(Type.TURN_STARTED, turn, 0, null, null, null, null, null);
    }

    public static BattleEvent notchStarted(int turn, int notch) {
        return new BattleEvent(Type.NOTCH_STARTED, turn, notch, null, null, null, null, null);
    }

    public static BattleEvent windowOpened(int turn, int notch, ActionIntent intent) {
        return new BattleEvent(Type.INPUT_WINDOW_OPENED, turn, notch,
            intent.getActor(), intent.getTarget(), intent.getAction(), null, null);
    }

    public static BattleEvent windowClosed(int turn, int notch, ActionIntent intent) {
        return new BattleEvent(Type.INPUT_WINDOW_CLOSED, turn, notch,
            intent.getActor(), intent.getTarget(), intent.getAction(), intent.getBonus(), null);
    }

    public static BattleEvent actionResolved(int turn, int notch, ActionIntent intent, BonusTier bonus) {
        return new BattleEvent(Type.ACTION_RESOLVED, turn, notch,
            intent.getActor(), intent.getTarget(), intent.getAction(), bonus, null);
    }

    public static BattleEvent actionCancelled(int turn, int notch, ActionIntent intent, String reason) {
        return new BattleEvent(Type.ACTION_CANCELLED, turn, notch,
            intent.getActor(), intent.getTarget(), intent.getAction(), null, reason);
    }

    public static BattleEvent entityDied(int turn, int notch, BattleEntity entity) {
        return new BattleEvent(Type.ENTITY_DIED, turn, notch, entity, null, null, null, null);
    }

    public static BattleEvent turnEnded(int turn) {
        return new BattleEvent(Type.TURN_ENDED, turn, 0, null, null, null, null, null);
    }

    public static BattleEvent battleEnded(int turn, String result) {
        return new BattleEvent(Type.BATTLE_ENDED, turn, 0, null, null, null, null, result);
    }
}
