package nangorblast.enemy;

import nangorblast.core.Direction;
import nangorblast.core.Position;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public interface AttackPattern {
    enum Effect {
        DAMAGE_PLAYER,
        SUMMON_HATCHLINGS,
        WALL_CRAWL_THEN_SCYTHE_SWIPE
    }

    String name();

    double durationSeconds(int phase);

    boolean opensVulnerabilityAfter();

    boolean canUse(AttackContext context);

    AttackPlan createPlan(AttackContext context);

    record AttackContext(
            Position bossPosition,
            Direction bossDirection,
            Position playerPosition,
            int phase,
            List<Position> freeSpawnPositions,
            List<Position> wallPath
    ) {
        public AttackContext {
            Objects.requireNonNull(bossPosition, "bossPosition cannot be null");
            Objects.requireNonNull(bossDirection, "bossDirection cannot be null");
            Objects.requireNonNull(playerPosition, "playerPosition cannot be null");

            if (phase < 1 || phase > 2) {
                throw new IllegalArgumentException("phase must be 1 or 2");
            }

            freeSpawnPositions = List.copyOf(
                    Objects.requireNonNull(
                            freeSpawnPositions,
                            "freeSpawnPositions cannot be null"
                    )
            );
            wallPath = List.copyOf(
                    Objects.requireNonNull(wallPath, "wallPath cannot be null")
            );
        }
    }

    record AttackPlan(
            Effect effect,
            List<Position> warningTiles,
            List<Position> affectedTiles,
            Optional<Position> bossDestination,
            int hatchlingCount
    ) {
        public AttackPlan {
            Objects.requireNonNull(effect, "effect cannot be null");
            Objects.requireNonNull(bossDestination, "bossDestination cannot be null");

            warningTiles = List.copyOf(
                    Objects.requireNonNull(warningTiles, "warningTiles cannot be null")
            );
            affectedTiles = List.copyOf(
                    Objects.requireNonNull(affectedTiles, "affectedTiles cannot be null")
            );

            if (hatchlingCount < 0) {
                throw new IllegalArgumentException(
                        "hatchlingCount cannot be negative"
                );
            }
        }
    }
}
