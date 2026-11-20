package com.onyxleroy.sevendemiurges.battle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Association touches -> personnages et file des appuis en attente d'évaluation. */
public final class BattleInput {
    public record Press(int keyCode, BattleEntity entity, float time) {}

    private final Map<Integer, BattleEntity> bindings = new LinkedHashMap<>();
    private final Deque<Press> pending = new ArrayDeque<>();

    public void bind(int keyCode, BattleEntity entity) {
        if (entity == null) throw new IllegalArgumentException("entity must not be null");
        bindings.put(keyCode, entity);
    }

    public void clearBindings() {
        bindings.clear();
    }

    public Map<Integer, BattleEntity> getBindings() {
        return Collections.unmodifiableMap(bindings);
    }

    public BattleEntity getEntity(int keyCode) {
        return bindings.get(keyCode);
    }

    public void press(int keyCode, float time) {
        BattleEntity entity = bindings.get(keyCode);
        if (entity != null) {
            pending.add(new Press(keyCode, entity, time));
        }
    }

    public List<Press> drain() {
        List<Press> presses = new ArrayList<>(pending);
        pending.clear();
        return presses;
    }

    public void clear() {
        pending.clear();
    }
}
