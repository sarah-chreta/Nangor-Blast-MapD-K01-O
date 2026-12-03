package nangorblast.entity;

import java.util.Random;
import nangorblast.core.Position;

// Factory pattern buat Power-Up, sekalian undian drop 30% 
public final class PowerUpFactory {

    public static final double DROP_CHANCE = 0.30;

    private final Random random;

    public PowerUpFactory(Random random) {
        this.random = random;
    }

    public boolean rollDrop() {
        return random.nextDouble() < DROP_CHANCE;
    }

    public PowerUp create(PowerUpType type, Position pos) {
        return switch (type) {
            case BOMB_UP          -> new PowerUps.BombUp(pos);
            case FIRE_UP          -> new PowerUps.FireUp(pos);
            case SPEED_UP         -> new PowerUps.SpeedUp(pos);
            case REMOTE_DETONATOR -> new PowerUps.RemoteDetonator(pos);
            case HEART            -> new PowerUps.Heart(pos);
        };
    }

    // jenisnya dipilih acak dari semua yang tersedia.
    public PowerUp createRandom(Position pos) {
        PowerUpType[] all = PowerUpType.values();
        return create(all[random.nextInt(all.length)], pos);
    }
}
