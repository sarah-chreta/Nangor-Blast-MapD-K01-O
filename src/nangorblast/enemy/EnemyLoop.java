package nangorblast.enemy;

import nangorblast.core.Position;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Coordinates context-dependent enemy updates from the game loop.
 *
 * <p>The engine supplies the current player position and a map collision
 * predicate on every tick. It rejects out-of-bounds, non-walkable, and
 * occupied intermediate tiles. Allow the player tile so an enemy can reach
 * the player and report contact. Boss plans resolve when warnings end.</p>
 */
public final class EnemyLoop {
    private EnemyLoop() {
    }

    /** Applies a completed Mantis attack plan to the game world. */
    @FunctionalInterface
    public interface BossAttackResolver {
        void resolve(
                MantisBoss boss,
                AttackPattern.AttackPlan plan
        );
    }

    /** Applies contact damage and removes or deactivates the Hatchling after contact. */
    @FunctionalInterface
    public interface HatchlingContactHandler {
        void onContact(Hatchling hatchling);
    }

    /**
     * Updates one stable snapshot of the enemy collection.
     *
     * <p>NormalEnemy and Hatchling receive their required per-tick context.
     * Mantis warnings are advanced, ready plans are resolved, and idle bosses
     * select a new eligible pattern. Other Enemy subclasses use update().</p>
     *
     * @param enemies current world enemies; newly spawned enemies start updating
     *                on the next tick
     * @param deltaSeconds elapsed simulation time, finite and non-negative
     * @param playerPosition current player tile
     * @param canEnter map and occupancy rule for intermediate movement tiles;
     *                 it must reject out-of-bounds and blocked intermediate tiles;
     *                 allow the player tile so enemies can reach/contact the player
     * @param attackContextFactory builds fresh free-spawn and wall-path data
     *                              for an idle Mantis
     * @param attackResolver applies the plan's affected tiles, movement, and
     *                       summon effect synchronously
     * @param hatchlingContactHandler applies contact damage to the player
     */
    public static void update(
            Collection<? extends Enemy> enemies,
            double deltaSeconds,
            Position playerPosition,
            Predicate<Position> canEnter,
            Function<MantisBoss, AttackPattern.AttackContext>
                    attackContextFactory,
            BossAttackResolver attackResolver,
            HatchlingContactHandler hatchlingContactHandler
    ) {
        Objects.requireNonNull(enemies, "enemies cannot be null");
        Objects.requireNonNull(playerPosition, "playerPosition cannot be null");
        Objects.requireNonNull(canEnter, "canEnter cannot be null");
        Objects.requireNonNull(
                attackContextFactory,
                "attackContextFactory cannot be null"
        );
        Objects.requireNonNull(attackResolver, "attackResolver cannot be null");
        Objects.requireNonNull(
                hatchlingContactHandler,
                "hatchlingContactHandler cannot be null"
        );
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException(
                    "deltaSeconds must be finite and non-negative"
            );
        }

        List<? extends Enemy> snapshot = List.copyOf(enemies);
        for (Enemy enemy : snapshot) {
            if (!enemy.isAlive()) {
                continue;
            }

            if (enemy instanceof NormalEnemy normalEnemy) {
                normalEnemy.updateWithContext(
                        deltaSeconds,
                        playerPosition,
                        canEnter
                );
            } else if (enemy instanceof Hatchling hatchling) {
                if (hatchling.updateWithContext(
                        deltaSeconds,
                        playerPosition,
                        canEnter
                )) {
                    hatchlingContactHandler.onContact(hatchling);
                }
            } else if (enemy instanceof MantisBoss mantis) {
                updateMantis(
                        mantis,
                        deltaSeconds,
                        playerPosition,
                        attackContextFactory,
                        attackResolver
                );
            } else {
                enemy.update(deltaSeconds);
            }
        }
    }

    private static void updateMantis(
            MantisBoss boss,
            double deltaSeconds,
            Position playerPosition,
            Function<MantisBoss, AttackPattern.AttackContext>
                    attackContextFactory,
            BossAttackResolver attackResolver
    ) {
        boss.update(deltaSeconds);

        if (boss.isAttackReadyToResolve()) {
            AttackPattern.AttackPlan plan = boss.getCurrentPlan()
                    .orElseThrow(() -> new IllegalStateException(
                            "Mantis reported a ready attack without a plan"
                    ));
            attackResolver.resolve(boss, plan);
            boss.completeAttack();
            return;
        }

        if (!boss.isWarning() && !boss.isOnCooldown()) {
            AttackPattern.AttackContext context = Objects.requireNonNull(
                    attackContextFactory.apply(boss),
                    "attackContextFactory returned null"
            );
            AttackPattern.AttackContext currentContext =
                    new AttackPattern.AttackContext(
                            boss.getPosition(),
                            boss.getDirection(),
                            playerPosition,
                            boss.getCurrentPhase(),
                            context.freeSpawnPositions(),
                            context.wallPath()
                    );
            boss.startNextAttack(currentContext);
        }
    }
}
