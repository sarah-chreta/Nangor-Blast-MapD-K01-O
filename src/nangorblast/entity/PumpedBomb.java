package nangorblast.entity;

import nangorblast.core.Position;

// Sumbu 4,5 detik, jangkauan 2 tile lebih jauh (maksimum 7),
// dan memberi 2 damage ke boss yang sedang rentan.
public final class PumpedBomb extends Bomb {

    public static final double FUSE = 4.5;
    public static final int MAX_RANGE = 7;
    public static final int RANGE_BONUS = 2;

    public PumpedBomb(Position position, Player owner, int playerBlastRange) {
        super(position, owner,
              Math.min(playerBlastRange + RANGE_BONUS, MAX_RANGE), FUSE);
    }

    @Override public BombType getType()    { return BombType.PUMPED; }
    @Override public int getBossDamage()   { return 2; }
    @Override public double getTotalFuse() { return FUSE; }
}
