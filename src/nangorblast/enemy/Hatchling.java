package nangorblast.enemy;

import nangorblast.core.Position;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public final class Hatchling extends Enemy {
    private final double movementSpeed;
    private final int contactDamage;

    private double movementProgress;

    public Hatchling(
        Position position,
        int maxHealth,
        double speed,
        int scoreValue,
        int contactDamage
    ) {
        super(position, maxHealth, speed, scoreValue);

        if (!Double.isFinite(speed) || speed <= 0) {
            throw new IllegalArgumentException(
                "speed must be finite and positive"
            );
        }

        if (contactDamage <= 0) {
            throw new IllegalArgumentException(
                "contactDamage must be positive"
            );
        }

        this.movementSpeed = speed;
        this.contactDamage = contactDamage;
    }

    public int getContactDamage() {
        return contactDamage;
    }

    public synchronized boolean updateWithContext(
        double deltaSeconds,
        Position playerPosition,
        Predicate<Position> canEnter
    ) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException(
                "deltaSeconds must be finite and non-negative"
            );
        }

        Objects.requireNonNull(
            playerPosition,
            "playerPosition cannot be null"
        );
        Objects.requireNonNull(canEnter, "canEnter cannot be null");

        if (!isAlive()) {
            return false;
        }

        if (getPosition().equals(playerPosition)) {
            return true;
        }

        movementProgress += movementSpeed * deltaSeconds;

        while (movementProgress >= 1.0) {
            Optional<Position> nextStep = EnemyPathfinder.nextStep(
                getPosition(),
                playerPosition,
                canEnter
            );

            if (nextStep.isEmpty()) {
                movementProgress = 0;
                return false;
            }

            if (nextStep.get().equals(playerPosition)) {
                movementProgress = 0;
                return true;
            }

            setPosition(nextStep.get());
            movementProgress -= 1.0;
        }

        return false;
    }

    @Override
    public synchronized void update(double deltaSeconds) {
        throw new IllegalStateException(
            "Call updateWithContext from the Enemy Loop"
        );
    }

    @Override
    public char symbol() {
        return 'h';
    }
}
