package nangorblast.enemy;

import nangorblast.core.Position;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class SpiderlingPattern implements AttackPattern {
    @Override
    public String name() {
        return "Spiderling";
    }

    @Override
    public double durationSeconds(int phase) {
        validatePhase(phase);
        return 1.0;
    }

    @Override
    public boolean opensVulnerabilityAfter() {
        return false;
    }

    @Override
    public boolean canUse(AttackContext context) {
        Objects.requireNonNull(context, "context cannot be null");
        return !context.freeSpawnPositions().isEmpty();
    }

    @Override
    public AttackPlan createPlan(AttackContext context) {
        Objects.requireNonNull(context, "context cannot be null");

        int phaseLimit = context.phase() == 1 ? 3 : 4;
        int hatchlingCount = Math.min(
                phaseLimit,
                context.freeSpawnPositions().size()
        );

        if (hatchlingCount == 0) {
            throw new IllegalStateException(
                    "Spiderling cannot be used without a free spawn tile"
            );
        }

        List<Position> spawnTiles = List.copyOf(
                context.freeSpawnPositions().subList(0, hatchlingCount)
        );

        return new AttackPlan(
                Effect.SUMMON_HATCHLINGS,
                spawnTiles,
                spawnTiles,
                Optional.empty(),
                hatchlingCount
        );
    }

    private void validatePhase(int phase) {
        if (phase < 1 || phase > 2) {
            throw new IllegalArgumentException("phase must be 1 or 2");
        }
    }
}
