package nangorblast.event;

import nangorblast.core.Position;

// Dipakai modul Power-Up buat ngundi drop 30%

public record BlockDestroyedEvent(Position position, boolean guaranteedRemote)
        implements GameEvent { }
