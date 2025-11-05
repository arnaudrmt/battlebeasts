package fr.arnaud.battlebeasts.models;

import fr.arnaud.battlebeasts.models.vials.StatType;

public class Stats {

    private int health;
    private int strength;
    private int defense;
    private int attackSpeed;
    private int critChance;
    private int speed;

    public Stats(int health, int strength, int defense, int attackSpeed, int critChance, int speed) {
        this.health = health;
        this.strength = strength;
        this.defense = defense;
        this.attackSpeed = attackSpeed;
        this.critChance = critChance;
        this.speed = speed;
    }

    public int getHealth() { return health; }
    public int getStrength() { return strength; }
    public int getDefense() { return defense; }
    public int getAttackSpeed() { return attackSpeed; }
    public int getCritChance() { return critChance; }
    public int getSpeed() { return speed; }

    public void add(Stats other) {
        this.health += other.getHealth();
        this.strength += other.getStrength();
        this.defense += other.getDefense();
        this.attackSpeed += other.getAttackSpeed();
        this.critChance += other.getCritChance();
        this.speed += other.getSpeed();
    }

    public void addStat(StatType type, int value) {
        switch (type) {
            case HEALTH:
                this.health += value;
                break;
            case STRENGTH:
                this.strength += value;
                break;
            case DEFENSE:
                this.defense += value;
                break;
            case ATTACK_SPEED:
                this.attackSpeed += value;
                break;
            case CRIT_CHANCE:
                this.critChance += value;
                break;
            case SPEED:
                this.speed += value;
                break;
        }
    }
}
