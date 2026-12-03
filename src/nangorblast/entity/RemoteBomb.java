package nangorblast.entity;

import nangorblast.core.Position;

// Nggak meledak sendiri; nunggu tombol detonate ditekan.
// Baru bisa dipakai setelah player dapat Remote Detonator.
public final class RemoteBomb extends Bomb {

    public RemoteBomb(Position position, Player owner, int blastRange) {
        super(position, owner, blastRange, Double.POSITIVE_INFINITY);
    }

    @Override protected boolean usesFuse() { return false; }
    @Override public BombType getType()    { return BombType.REMOTE; }
    @Override public int getBossDamage()   { return 1; }
    @Override public double getTotalFuse() { return Double.POSITIVE_INFINITY; }
}
