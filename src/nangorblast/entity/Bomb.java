package nangorblast.entity;

import nangorblast.core.Entity;
import nangorblast.core.Position;

// Dibuat abstract karena nggak ada "bomb polos": pasti salah satu dari
// NormalBomb, PumpedBomb, atau RemoteBomb.
//
// Tiga turunannya beda sumbu, beda jangkauan, dan beda damage ke boss,
// tapi thread Bomb & Map cukup manggil update() dan isReady() yang sama
// tanpa peduli jenisnya (polymorphism).

public abstract class Bomb extends Entity {

    protected final Player owner;      // siapa yang masang, buat balikin kapasitas
    protected final int blastRange;    // jangkauan ledakan dalam tile
    protected double fuseRemaining;    // sisa waktu sebelum meledak
    protected volatile boolean triggered;  // dipicu paksa (rantai ledakan / remote)

    protected Bomb(Position position, Player owner, int blastRange, double fuseTime) {
        super(position);
        if (owner == null) {
            throw new IllegalArgumentException("owner tidak boleh null");
        }
        if (blastRange <= 0) {
            throw new IllegalArgumentException("blastRange harus positif");
        }
        this.owner = owner;
        this.blastRange = blastRange;
        this.fuseRemaining = fuseTime;
    }

    public abstract BombType getType();

    // Damage ke boss yang sedang rentan 
    public abstract int getBossDamage();

    // Total sumbu awal, dipakai HUD buat gambar sisa waktu.
    public abstract double getTotalFuse();

    public Player getOwner()          { return owner; }
    public int getBlastRange()        { return blastRange; }
    public double getFuseRemaining()  { return fuseRemaining; }

    // Dipicu ledakan lain atau tombol detonate 
    public void trigger() {
        this.triggered = true;
    }

    public boolean isReady() {
        return triggered || fuseRemaining <= 0;
    }

    @Override
    public void update(double deltaSeconds) {
        if (!isActive() || triggered) {
            return;
        }
        if (usesFuse()) {
            fuseRemaining -= deltaSeconds;
        }
    }

    // Remote Bomb nggak meledak sendiri, jadi di-override jadi false.
    protected boolean usesFuse() {
        return true;
    }

    @Override
    public char symbol() {
        return 'o';
    }
}
