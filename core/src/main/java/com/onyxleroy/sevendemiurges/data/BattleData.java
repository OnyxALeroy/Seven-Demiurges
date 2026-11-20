package com.onyxleroy.sevendemiurges.data;

import com.onyxleroy.sevendemiurges.battle.BattleEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Équipes engagées dans une bataille. */
public class BattleData {
    private final List<BattleEntity> party = new ArrayList<>();
    private final List<BattleEntity> enemies = new ArrayList<>();

    public void addParty(BattleEntity entity) {
        party.add(Objects.requireNonNull(entity, "entity"));
    }

    public void addEnemy(BattleEntity entity) {
        enemies.add(Objects.requireNonNull(entity, "entity"));
    }

    public List<BattleEntity> getParty() {
        return Collections.unmodifiableList(party);
    }

    public List<BattleEntity> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    public List<BattleEntity> getAll() {
        List<BattleEntity> all = new ArrayList<>(party);
        all.addAll(enemies);
        return all;
    }

    public List<BattleEntity> getOpposingTeam(BattleEntity entity) {
        return party.contains(entity) ? Collections.unmodifiableList(enemies) : Collections.unmodifiableList(party);
    }

    public boolean isPartyDead() {
        return party.stream().noneMatch(BattleEntity::isAlive);
    }

    public boolean areEnemiesDead() {
        return enemies.stream().noneMatch(BattleEntity::isAlive);
    }
}
