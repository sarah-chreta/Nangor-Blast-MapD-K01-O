package nangorblast.map;

import nangorblast.core.Entity;
import nangorblast.core.Position;

// Block = benda yang berdiri di atas tile (tembok # atau block D).
// Selama block masih ada, player/enemy nggak bisa lewat dan ledakan berhenti di sini.
// Dibuat abstract karena nggak ada "block polos", pasti salah satu dari
// IndestructibleBlock atau DestructibleBlock.
public abstract class Block extends Entity {

    protected Block(Position position) {
        super(position); // posisi disimpan di Entity (punya Sarah)
    }

    // bisa dihancurin ledakan atau nggak?
    // tiap jenis block jawabannya beda, jadi dibikin abstract
    // dipanggil sama Explosion (bagian Aquil) pas ledakan kena block
    public abstract boolean isDestructible();

    // bikin salinan block dalam kondisi awal, dipakai pas restart game
    public abstract Block copy();

    // selama block masih aktif (belum hancur), ledakan berhenti di sini
    public boolean stopsExplosion() {
        return isActive();
    }

    // Entity wajib punya update(), tapi block itu diam aja
    // jadi isinya kosong
    @Override
    public void update(double deltaSeconds) {
        // block nggak berubah tiap frame
    }
}
