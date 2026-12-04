package nangorblast.enemy;

import nangorblast.core.Position;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public final class NormalEnemy extends Enemy {
    public enum Behavior {
        PATROL,
        CHASE
    }

    public enum State {
        PATROL,
        CHASE
    }

    private static final int DETECTION_RANGE = 3;

    private final Behavior behavior;
    private final List<Position> patrolRoute;

    // Index tujuan patrol berikutnya.
    private int patrolTargetIndex;
    private double movementProgress;
    private State state = State.PATROL;

    public NormalEnemy(
            Position start,
            Behavior behavior,
            List<Position> patrolRoute,
            double speed
    ) {
        super(start, 1, speed, 100);

        this.behavior = Objects.requireNonNull(behavior, "behavior cannot be null");
        this.patrolRoute = List.copyOf(
                Objects.requireNonNull(patrolRoute, "patrolRoute cannot be null")
        );

        if (this.patrolRoute.size() < 2 || !this.patrolRoute.contains(start)) {
            throw new IllegalArgumentException(
                    "patrolRoute must contain at least two positions, including start"
            );
        }

        int startIndex = this.patrolRoute.indexOf(start);
        this.patrolTargetIndex = (startIndex + 1) % this.patrolRoute.size();
    }
    public synchronized void updateWithContext(
            double deltaSeconds,
            Position playerPosition,
            Predicate<Position> canEnter
    ) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException(
                    "deltaSeconds must be finite and non-negative"
            );
        }

        Objects.requireNonNull(playerPosition, "playerPosition cannot be null");
        Objects.requireNonNull(canEnter, "canEnter cannot be null");

        if (!isAlive()) {
            return;
        }

        state = behavior == Behavior.CHASE
                && getPosition().manhattanTo(playerPosition) <= DETECTION_RANGE
                ? State.CHASE
                : State.PATROL;

        movementProgress += getSpeed() * deltaSeconds;

        while (movementProgress >= 1.0) {
            if (state == State.PATROL
                    && getPosition().equals(patrolRoute.get(patrolTargetIndex))) {
                patrolTargetIndex = (patrolTargetIndex + 1) % patrolRoute.size();
            }

            Position target = state == State.CHASE
                    ? playerPosition
                    : patrolRoute.get(patrolTargetIndex);

            Optional<Position> nextStep = EnemyPathfinder.nextStep(
                    getPosition(),
                    target,
                    canEnter
            );

            if (nextStep.isEmpty()) {
                movementProgress = 0;
                return;
            }

            setPosition(nextStep.get());
            movementProgress -= 1.0;

            if (state == State.PATROL
                    && getPosition().equals(patrolRoute.get(patrolTargetIndex))) {
                patrolTargetIndex = (patrolTargetIndex + 1) % patrolRoute.size();
            }
        }
    }

    public Behavior getBehavior() {
        return behavior;
    }

    public synchronized State getState() {
        return state;
    }

    public List<Position> getPatrolRoute() {
        return patrolRoute;
    }
    @Override
    public void update(double deltaSeconds) {
        throw new IllegalStateException(
                "Call updateWithContext from the Enemy Loop"
        );
    }
}
