package nangorblast.engine;

import nangorblast.core.GameWorld;
import nangorblast.event.EnemyKilledEvent;
import nangorblast.event.GameEventBus;

// Observer yang berlangganan EnemyKilledEvent, jadi Enemy nggak perlu
public final class ScoreManager {

    public static final int BONUS_PER_LIFE = 100;
    public static final int BONUS_PER_SECOND = 10;

    private final GameWorld world;

    public ScoreManager(GameWorld world, GameEventBus bus) {
        this.world = world;
        bus.subscribe(EnemyKilledEvent.class, this::onEnemyKilled);
    }

    private void onEnemyKilled(EnemyKilledEvent e) {
        world.addScore(e.scoreValue());
    }

    // bonus cuma dikasih kalau pemain beneran menang.
    public void applyWinBonus() {
        int lives = world.getPlayer() == null ? 0 : world.getPlayer().getLives();
        world.addScore(lives * BONUS_PER_LIFE);
        world.addScore(world.getTimerSeconds() * BONUS_PER_SECOND);
    }
}
