package nangorblast.event;

// Dipakai HUD buat efek kedip dan pesan nyawa berkurang.
public record PlayerDamagedEvent(int livesRemaining) implements GameEvent { }
