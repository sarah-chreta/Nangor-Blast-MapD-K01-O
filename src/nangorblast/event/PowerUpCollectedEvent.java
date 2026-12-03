package nangorblast.event;

// Dipakai HUD buat nampilin notifikasi power-up yang baru diambil.
public record PowerUpCollectedEvent(String powerUpName) implements GameEvent { }

