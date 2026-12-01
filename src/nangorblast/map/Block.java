package nangorblast.map;

import nangorblast.core.Entity;
import nangorblast.core.Position;

/**
 * Block yang berdiri di atas tile. Selama masih aktif, block menghalangi
 * pergerakan player/enemy dan menghentikan penyebaran explosion (F04.2).
 */
public abstract class Block extends Entity {

    protected Block(Position position) {
        super(position);
    }

    /**
     * Apakah block ini bisa dihancurkan explosion.
     * Dipanggil oleh Explosion (bagian Aquil) saat ledakan mengenai block.
     */
    public abstract boolean isDestructible();

    /** Salinan block dalam kondisi awal, dipakai saat restart. */
    public abstract Block copy();

    /** Block selalu menghentikan explosion selama masih aktif. */
    public boolean stopsExplosion() {
        return isActive();
    }

    /** Block statis, tidak punya logika per frame. */
    @Override
    public void update(double deltaSeconds) {
        // tidak ada perubahan per frame
    }
}