package nangorblast.core;

import java.util.List;
import nangorblast.entity.BombType;
import nangorblast.entity.PowerUpType;

public record WorldSnapshot(
        char[][] tiles,
        PlayerView player,
        List<EnemyView> enemies,
        BossView boss,
        List<BombView> bombs,
        List<ExplosionView> explosions,
        List<PowerUpView> powerUps,
        Position exitPosition,
        int score,
        int timerSeconds,
        GameState state,
        int enemiesRemaining,
        boolean exitOpen,
        String notice,
        double noticeRemaining) {

    public record PlayerView(int row, int col, Direction direction,
                             int lives, int bombCapacity, int activeBombs,
                             int blastRange, double speedRatio,
                             boolean invulnerable, boolean sliding,
                             boolean remoteUnlocked, BombType selectedBomb) { }

    public record EnemyView(int id, int row, int col, String kind,
                            boolean chasing, boolean hatchling) { }

    public record BossView(int id, int row, int col, Direction direction,
                           int health, int maxHealth, int phase,
                           boolean vulnerable, boolean warning,
                           double cooldownRemaining,
                           double warningRemaining,
                           double vulnerableRemaining,
                           List<Position> warningTiles,
                           List<Position> activeTiles,
                           String attackName) { }

    public record BombView(int row, int col, BombType type, double fuseRatio) { }

    public record ExplosionView(List<Position> tiles, double intensity) { }

    public record PowerUpView(int row, int col, PowerUpType type) { }
}
