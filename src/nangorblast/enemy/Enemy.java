package nangorblast.enemy;

import nangorblast.core.Damageable;
import nangorblast.core.Entity;
import nangorblast.core.Position;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public abstract class Enemy extends Entity implements Damageable {
    private int health;
    private final int maxHealth;
    private final double speed;
    private final int scoreValue;

    // Mencegah satu serangan yang sama memberi damage berkali-kali.
    private final Set<Long> processedSourceIds = new HashSet<>();

    protected Enemy(
            Position position,
            int maxHealth,
            double speed,
            int scoreValue
    ) {
        super(Objects.requireNonNull(position, "position cannot be null"));

        if (maxHealth <= 0) {
            throw new IllegalArgumentException("maxHealth must be positive");
        }
        if (!Double.isFinite(speed) || speed <= 0) {
            throw new IllegalArgumentException("speed must be positive and finite");
        }
        if (scoreValue < 0) {
            throw new IllegalArgumentException("scoreValue cannot be negative");
        }

        this.health = maxHealth;
        this.maxHealth = maxHealth;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    public synchronized int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public double getSpeed() {
        return speed;
    }

    public int getScoreValue() {
        return scoreValue;
    }

    @Override
    public synchronized boolean takeDamage(int amount, long sourceId) {
        if (amount <= 0 || !isAlive()) {
            return false;
        }

        if (!processedSourceIds.add(sourceId)) {
            return false;
        }

        health = Math.max(0, health - amount);

        if (health == 0) {
            deactivate();
        }

        return true;
    }

    @Override
    public synchronized boolean isAlive() {
        return health > 0 && isActive();
    }

    @Override
    public char symbol() {
        return 'E';
    }

    @Override
    public abstract void update(double deltaSeconds);
}
