package nangorblast.enemy;

import nangorblast.core.Direction;
import nangorblast.core.Position;

import java.util.Objects;

public abstract class BossEnemy extends Enemy {
    private static final double COOLDOWN_SECONDS = 5.0;
    private static final double VULNERABLE_SECONDS = 4.0;

    private Direction direction;
    private double cooldownRemaining;
    private double vulnerableRemaining;

    protected BossEnemy(
            Position position,
            int maxHealth,
            double speed,
            int scoreValue,
            Direction direction
    ) {
        super(position, maxHealth, speed, scoreValue);
        this.direction = Objects.requireNonNull(
                direction,
                "direction cannot be null"
        );
    }

    public synchronized int getCurrentPhase() {
        return getHealth() <= getMaxHealth() / 2 ? 2 : 1;
    }

    public synchronized Direction getDirection() {
        return direction;
    }

    public synchronized void setDirection(Direction direction) {
        this.direction = Objects.requireNonNull(
                direction,
                "direction cannot be null"
        );
    }

    public synchronized boolean isOnCooldown() {
        return cooldownRemaining > 0;
    }

    public synchronized double getCooldownRemaining() {
        return cooldownRemaining;
    }

    public synchronized boolean isVulnerable() {
        return vulnerableRemaining > 0 && isAlive();
    }

    protected synchronized void startAttackCooldown(
            boolean vulnerableAfterAttack
    ) {
        cooldownRemaining = COOLDOWN_SECONDS;
        vulnerableRemaining = vulnerableAfterAttack
                ? VULNERABLE_SECONDS
                : 0;
    }

    protected synchronized void updateBossTimers(double deltaSeconds) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException(
                    "deltaSeconds must be finite and non-negative"
            );
        }

        cooldownRemaining = Math.max(
                0,
                cooldownRemaining - deltaSeconds
        );
        vulnerableRemaining = Math.max(
                0,
                vulnerableRemaining - deltaSeconds
        );
    }

    @Override
    public synchronized boolean takeDamage(int amount, long sourceId) {
        if (!isVulnerable()) {
            return false;
        }

        return super.takeDamage(amount, sourceId);
    }
}
