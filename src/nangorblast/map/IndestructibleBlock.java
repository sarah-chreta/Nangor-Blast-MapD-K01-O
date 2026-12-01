package nangorblast.map;

import nangorblast.core.Position;

// IndestructibleBlock = tembok (#), nggak bisa dihancurin bomb apa pun.
public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position position) {
        super(position);
    }

    // tembok nggak bisa hancur
    @Override
    public boolean isDestructible() {
        return false;
    }

    // salinan buat restart, tembok tetap tembok di posisi yang sama
    @Override
    public Block copy() {
        return new IndestructibleBlock(position);
    }

    @Override
    public char symbol() {
        return '#';
    }
}
