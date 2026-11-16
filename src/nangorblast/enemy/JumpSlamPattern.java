package nangorblast.enemy;

import nangorblast.core.Position;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class JumpSlamPattern implements AttackPattern {
    @Override
    public String name() {
        return "Jump Slam";
    }

    @Override
    public double durationSeconds(int phase) {
        validatePhase(phase);
        return 1.0;
    }

    @Override
    public boolean opensVulnerabilityAfter() {
        return true;
    }

    @Override
    public boolean canUse(AttackContext context) {
        Objects.requireNonNull(context, "context cannot be null");
        return true;
    }

    @Override
    public AttackPlan createPlan(AttackContext context) {
        Objects.requireNonNull(context, "context cannot be null");

        Position landingPosition = context.playerPosition();
        List<Position> tiles = calculateTiles(landingPosition, context.phase());

        return new AttackPlan(
                Effect.DAMAGE_PLAYER,
                tiles,
                tiles,
                Optional.of(landingPosition),
                0
        );
    }

    private List<Position> calculateTiles(Position center, int phase) {
        validatePhase(phase);

        int radius = phase == 1 ? 1 : 2;
        List<Position> tiles = new ArrayList<>();

        for (int rowOffset = -radius; rowOffset <= radius; rowOffset++) {
            for (int colOffset = -radius; colOffset <= radius; colOffset++) {
                tiles.add(new Position(
                        center.row() + rowOffset,
                        center.col() + colOffset
                ));
            }
        }

        return List.copyOf(tiles);
    }

    private void validatePhase(int phase) {
        if (phase < 1 || phase > 2) {
            throw new IllegalArgumentException("phase must be 1 or 2");
        }
    }
}
