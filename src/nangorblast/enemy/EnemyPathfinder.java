package nangorblast.enemy;

import nangorblast.core.Direction;
import nangorblast.core.Position;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.function.Predicate;

public final class EnemyPathfinder {
    private EnemyPathfinder() {
    }
    public static Optional<Position> nextStep(
            Position start,
            Position target,
            Predicate<Position> canWalk
    ) {
        Objects.requireNonNull(start, "start cannot be null");
        Objects.requireNonNull(target, "target cannot be null");
        Objects.requireNonNull(canWalk, "canWalk cannot be null");

        if (start.equals(target)) {
            return Optional.empty();
        }

        Queue<Position> queue = new ArrayDeque<>();
        Map<Position, Position> previous = new HashMap<>();

        queue.add(start);
        previous.put(start, null);

        while (!queue.isEmpty()) {
            Position current = queue.remove();

            for (Direction direction : Direction.values()) {
                Position next = current.step(direction);

                if (previous.containsKey(next)) {
                    continue;
                }

                boolean isTarget = next.equals(target);
                if (!isTarget && !canWalk.test(next)) {
                    continue;
                }

                previous.put(next, current);

                if (isTarget) {
                    return Optional.of(firstStep(start, target, previous));
                }

                queue.add(next);
            }
        }

        return Optional.empty();
    }

    private static Position firstStep(
            Position start,
            Position target,
            Map<Position, Position> previous
    ) {
        Position step = target;

        while (!start.equals(previous.get(step))) {
            step = previous.get(step);
        }

        return step;
    }
}
