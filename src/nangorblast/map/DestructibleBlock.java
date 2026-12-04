package nangorblast.map;

import nangorblast.core.Damageable;
import nangorblast.core.Position;

// DestructibleBlock = block D, hancur kalau kena ledakan bomb jenis apa pun.
// Setelah hancur, tile-nya bisa dilewatin dan bisa muncul power-up.

// Implements Damageable biar bisa "kena damage" kayak player/enemy,
// jadi Explosion cukup manggil takeDamage() tanpa peduli ini block atau makhluk.

// Map nggak bikin objek power-up sendiri. Block cuma ngasih tau
// "aku nyimpen Remote Detonator atau nggak". Yang bikin power-up-nya
// PowerUpFactory punya Aquil.
public class DestructibleBlock extends Block implements Damageable {

    // true kalau block ini PASTI ngedrop Remote Detonator pas hancur
    // (spek F06.3 no. 9: tiap map minimal punya 1 Remote Detonator yang dijamin)
    private final boolean holdsRemoteDetonator;

    // block D biasa (nggak nyimpen apa-apa yang dijamin)
    public DestructibleBlock(Position position) {
        this(position, false);
    }

    // block D yang bisa ditandai nyimpen Remote Detonator
    public DestructibleBlock(Position position, boolean holdsRemoteDetonator) {
        super(position);
        this.holdsRemoteDetonator = holdsRemoteDetonator;
    }

    // semua bomb bisa ngancurin block D
    @Override
    public boolean isDestructible() {
        return true;
    }

    // dipanggil pas kena ledakan
    // block D langsung hancur sekali kena, berapa pun damage-nya
    // return true kalau barusan hancur, false kalau udah hancur dari sebelumnya
    @Override
    public boolean takeDamage(int amount, long sourceId) {
        if (!isActive()) {
            return false; // udah hancur, nggak usah diproses lagi
        }
        deactivate(); // tandai block sudah hancur
        return true;
    }

    // "hidup" = block masih utuh
    @Override
    public boolean isAlive() {
        return isActive();
    }

    // dipakai Aquil buat nentuin: drop Remote Detonator (dijamin) atau acak 30%
    public boolean holdsRemoteDetonator() {
        return holdsRemoteDetonator;
    }

    // salinan buat restart, tanda Remote Detonator-nya ikut disalin
    @Override
    public Block copy() {
        return new DestructibleBlock(position, holdsRemoteDetonator);
    }

    @Override
    public char symbol() {
        return 'D';
    }
}
