package nangorblast.entity;

import nangorblast.core.Position;

// Factory pattern. Player nggak perlu tahu constructor tiap jenis bomb,
// dan aturan jangkauan Pumped Bomb cukup hidup di satu tempat.
public final class BombFactory {

    public Bomb create(BombType type, Position pos, Player owner) {
        int range = owner.getBlastRange();
        return switch (type) {
            case NORMAL -> new NormalBomb(pos, owner, range);
            case PUMPED -> new PumpedBomb(pos, owner, range);
            case REMOTE -> new RemoteBomb(pos, owner, range);
        };
    }
}