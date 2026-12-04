package nangorblast.event;

// Penerima satu jenis event tertentu.
// Generic, jadi listener langsung nerima objek bertipe benar tanpa casting.
@FunctionalInterface
public interface GameListener<E extends GameEvent> {
    void onEvent(E event);
}

