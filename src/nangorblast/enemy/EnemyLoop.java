package nangorblast.enemy;

import nangorblast.core.Position;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;


public final class EnemyLoop {
    private EnemyLoop() {
    }

    @FunctionalInterface
    public interface BossAttackResolver {
        void resolve(
                MantisBoss boss,
                AttackPattern.AttackPlan plan
        );
    }

    @FunctionalInterface
    public interface HatchlingContactHandler {
        void onContact(Hatchling hatchling);
    }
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
