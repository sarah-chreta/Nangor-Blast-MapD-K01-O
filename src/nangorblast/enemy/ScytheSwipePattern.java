package nangorblast.enemy;

import nangorblast.core.Direction;
import nangorblast.core.Position;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ScytheSwipePattern implements AttackPattern {
    @Override
    public String name() {
        return "Scythe Swipe";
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

        List<Position> tiles = calculateTiles(context);

        return new AttackPlan(
                Effect.DAMAGE_PLAYER,
                tiles,
                tiles,
                Optional.empty(),
                0
        );
    }

    private List<Position> calculateTiles(AttackContext context) {
        Direction facing = context.bossDirection();
        int depth = context.phase() == 1 ? 1 : 2;

        int sideRow = facing.dCol();
        int sideCol = -facing.dRow();

        List<Position> tiles = new ArrayList<>();

        for (int distance = 1; distance <= depth; distance++) {
            for (int offset = -1; offset <= 1; offset++) {
                int row = context.bossPosition().row()
                        + facing.dRow() * distance
                        + sideRow * offset;

                int col = context.bossPosition().col()
                        + facing.dCol() * distance
                        + sideCol * offset;

                tiles.add(new Position(row, col));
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
