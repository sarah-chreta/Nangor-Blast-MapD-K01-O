package nangorblast.event;

// Dipakai ScoreManager (100 per Normal Enemy, 500 untuk Boss) dan HUD.
public record EnemyKilledEvent(String enemyName, int scoreValue, boolean isBoss)
        implements GameEvent { }