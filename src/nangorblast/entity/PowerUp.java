package nangorblast.entity;

import nangorblast.core.Entity;
import nangorblast.core.Position;

// Item yang menaikkan kemampuan player.

// Dibikin abstract supaya tiap jenis nulis efeknya sendiri di apply().
// Yang manggil cukup tahu "ada power-up diambil", tanpa percabangan if besar.
public abstract class PowerUp extends Entity {

    private final PowerUpType type;

    protected PowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = type;
    }

    public PowerUpType getType() {
        return type;
    }

    // Efeknya berlaku sampai permainan selesai atau di-restart
    public abstract void apply(Player player);

    @Override
    public void update(double deltaSeconds) {
        // power-up diam di tempat sampai diambil
    }

    @Override
    public char symbol() {
        return type.symbol();
    }
}