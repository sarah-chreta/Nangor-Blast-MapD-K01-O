package nangorblast.entity;

import nangorblast.core.Position;

// Lima turunan PowerUp dikumpulin di satu berkas biar gampang dibaca.
// Yang milih salah satunya PowerUpFactory.
public final class PowerUps {

    private PowerUps() { }

    public static final class BombUp extends PowerUp {
        public BombUp(Position p) { super(p, PowerUpType.BOMB_UP); }
        @Override public void apply(Player player) { player.addBombCapacity(); }
    }

    public static final class FireUp extends PowerUp {
        public FireUp(Position p) { super(p, PowerUpType.FIRE_UP); }
        @Override public void apply(Player player) { player.addBlastRange(); }
    }

    public static final class SpeedUp extends PowerUp {
        public SpeedUp(Position p) { super(p, PowerUpType.SPEED_UP); }
        @Override public void apply(Player player) { player.addSpeed(); }
    }

    public static final class RemoteDetonator extends PowerUp {
        public RemoteDetonator(Position p) { super(p, PowerUpType.REMOTE_DETONATOR); }
        @Override public void apply(Player player) { player.unlockRemote(); }
    }

    public static final class Heart extends PowerUp {
        public Heart(Position p) { super(p, PowerUpType.HEART); }
        @Override public void apply(Player player) { player.addLife(); }
    }
}
