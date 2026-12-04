package nangorblast.map;

import nangorblast.core.Position;

// IceTile = lantai es, mekanisme khusus map White Glacier.
// Kalau player masuk ke sini, dia bakal meluncur terus sesuai arah geraknya.
// Ngitung player berhenti di mana ada di GameMap.getSlideEnd().
public class IceTile extends Tile {

    public IceTile(Position position) {
        super(position); // panggil constructor Tile, jadi tetap bisa diinjek
    }

    // bedanya sama Tile biasa cuma di sini: es itu licin
    @Override
    public boolean isSlippery() {
        return true;
    }

    // es ditampilin pakai huruf I (sesuai legenda di spek)
    @Override
    public char symbol() {
        return 'I';
    }
}
