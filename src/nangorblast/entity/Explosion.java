package nangorblast.entity;

import java.util.List;
import nangorblast.core.Entity;
import nangorblast.core.Position;

// Efek ledakan yang berlangsung 0,5 detik.
//
// Daftar tile yang kena dihitung sekali waktu ledakan dibuat (oleh
// ExplosionResolver)
//
// sourceId unik per ledakan, supaya korban nggak kena damage berkali-kali
// dari ledakan yang sama walaupun tetap berdiri di area berbahaya
// Mekanisme dedup-nya ada di Enemy dan Player.

public final class Explosion extends Entity {

    public static final double DURATION = 0.5;

    private final List<Position> tiles;
    private final Player owner;
    private final int bossDamage;
    private final long sourceId;
    private double remaining = DURATION;

    public Explosion(Position center, List<Position> tiles, Player owner,
                     int bossDamage, long sourceId) {
        super(center);
        this.tiles = List.copyOf(tiles);
        this.owner = owner;
        this.bossDamage = bossDamage;
        this.sourceId = sourceId;
    }

    public List<Position> getTiles() { return tiles; }
    public Player getOwner()         { return owner; }
    public int getBossDamage()       { return bossDamage; }
    public long getSourceId()        { return sourceId; }
    public double getRemaining()     { return remaining; }

    public boolean covers(Position p) {
        return tiles.contains(p);
    }

    // 1.0 pas baru meledak, 0.0 pas habis. Dipakai GUI buat animasi.
    public double getIntensity() {
        return Math.max(0, remaining / DURATION);
    }

    @Override
    public void update(double deltaSeconds) {
        remaining -= deltaSeconds;
        if (remaining <= 0) {
            deactivate();
        }
    }

    @Override
    public char symbol() {
        return '*';
    }
}

