package com.onyxleroy.sevendemiurges.battle;

import java.util.Objects;

/** Entité de combat. La vitesse fixe le rythme auquel l'entité gagne des notches. */
public abstract class BattleEntity {
    private final String id;
    protected String name;
    protected int currentHp;
    protected final int maxHp;
    protected final int speed;
    private final boolean playerControlled;

    public BattleEntity(String name, int maxHp, int speed, boolean playerControlled) {
        this(name, name, maxHp, speed, playerControlled);
    }

    public BattleEntity(String id, String name, int maxHp, int speed, boolean playerControlled) {
        if (maxHp <= 0) throw new IllegalArgumentException("maxHp must be positive");
        if (speed <= 0) throw new IllegalArgumentException("speed must be positive");
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.maxHp = maxHp;
        this.currentHp = maxHp;
        this.speed = speed;
        this.playerControlled = playerControlled;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getCurrentHp() {
        return currentHp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getSpeed() {
        return speed;
    }

    public boolean isPlayerControlled() {
        return playerControlled;
    }

    public boolean isAlive() {
        return currentHp > 0;
    }

    public void takeDamage(int damage) {
        this.currentHp = Math.max(0, this.currentHp - Math.max(0, damage));
    }

    public void heal(int amount) {
        this.currentHp = Math.min(maxHp, this.currentHp + Math.max(0, amount));
    }
}
