package nangorblast.enemy;

import nangorblast.core.Direction;
import nangorblast.core.Position;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class WallCrawlPattern implements AttackPattern {
    private static final double WARNING_SECONDS = 1.0;

    @Override
    public String name() {
        return "Wall Crawl";
    }

    @Override
    public double durationSeconds(int phase) {
        checkPhase(phase);
        return WARNING_SECONDS;
    }

    @Override
    public boolean opensVulnerabilityAfter() {
        return true;
    }

    @Override
    public boolean canUse(AttackContext context) {
        return context != null && !context.wallPath().isEmpty();
    }

    @Override
    public AttackPlan createPlan(AttackContext context) {
        Objects.requireNonNull(context, "context cannot be null");

        if (!canUse(context)) {
            throw new IllegalArgumentException(
                "Wall Crawl requires a non-empty wall path"
            );
        }

        int phase = context.phase();
        Position destination =
            context.wallPath().get(context.wallPath().size() - 1);

        Direction swipeDirection = directionToward(
            destination,
            context.playerPosition(),
            context.bossDirection()
        );

        List<Position> swipeTiles =
            createSwipeTiles(destination, swipeDirection, phase);
      
        Set<Position> warningTiles = new LinkedHashSet<>(context.wallPath());
        warningTiles.addAll(swipeTiles);

        return new AttackPlan(
            Effect.WALL_CRAWL_THEN_SCYTHE_SWIPE,
            new ArrayList<>(warningTiles),
            swipeTiles,
            Optional.of(destination),
            0
        );
    }

    private static List<Position> createSwipeTiles(
        Position bossPosition,
        Direction direction,
        int phase
    ) {
        int depth = phase == 2 ? 2 : 1;
        int lateralRow = direction.dCol();
        int lateralCol = -direction.dRow();

        List<Position> tiles = new ArrayList<>();

        for (int distance = 1; distance <= depth; distance++) {
            Position center = new Position(
                bossPosition.row() + direction.dRow() * distance,
                bossPosition.col() + direction.dCol() * distance
            );

            for (int width = -1; width <= 1; width++) {
                tiles.add(new Position(
                    center.row() + lateralRow * width,
                    center.col() + lateralCol * width
                ));
            }
        }

        return List.copyOf(tiles);
    }

    private static Direction directionToward(
        Position from,
        Position target,
        Direction fallback
    ) {
        int rowDifference = target.row() - from.row();
        int colDifference = target.col() - from.col();

        if (rowDifference == 0 && colDifference == 0) {
            return fallback;
        }

        if (Math.abs(rowDifference) > Math.abs(colDifference)) {
            return rowDifference < 0 ? Direction.UP : Direction.DOWN;
        }

        return colDifference < 0 ? Direction.LEFT : Direction.RIGHT;
    }

    private static void checkPhase(int phase) {
        if (phase != 1 && phase != 2) {
            throw new IllegalArgumentException("phase must be 1 or 2");
        }
    }
}
