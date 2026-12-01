package nangorblast.map;

import nangorblast.core.Damageable;
import nangorblast.core.Position;

/**
 * Destructible Block (D): hancur jika terkena explosion bomb apa pun (F04.2.2).
 * Setelah hancur, tile-nya bisa dilalui dan block bisa menjatuhkan Power-Up.
 *
 * Map tidak membuat objek Power-Up sendiri. Block hanya memberi tahu apakah
 * dirinya menyimpan Remote Detonator yang dijamin (F06.3 no. 9). Pembuatan
 * Power-Up (dijamin atau peluang 30%) dilakukan PowerUpFactory milik Aquil.
 */
public class DestructibleBlock extends Block implements Damageable {

    /** true jika block ini pasti menjatuhkan Remote Detonator saat hancur. */
    private final boolean holdsRemoteDetonator;

    public DestructibleBlock(Position position) {
        this(position, false);
    }

    public DestructibleBlock(Position position, boolean holdsRemoteDetonator) {
        super(position);
        this.holdsRemoteDetonator = holdsRemoteDetonator;
    }

    @Override
    public boolean isDestructible() {
        return true; // semua jenis bomb bisa menghancurkan Destructible Block
    }

    /**
     * Dipanggil sistem explosion. Destructible Block langsung hancur
     * dengan satu kali kena, berapa pun damage-nya.
     *
     * @return true jika block baru saja hancur karena serangan ini
     */
    @Override
    public boolean takeDamage(int amount, long sourceId) {
        if (!isActive()) {
            return false;
        }
        deactivate();
        return true;
    }

    @Override
    public boolean isAlive() {
        return isActive();
    }

    /** Remote Detonator yang dijamin ada di map disimpan di block ini? */
    public boolean holdsRemoteDetonator() {
        return holdsRemoteDetonator;
    }

    @Override
    public Block copy() {
        return new DestructibleBlock(position, holdsRemoteDetonator);
    }

    @Override
    public char symbol() {
        return 'D';
    }
}