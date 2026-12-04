package nangorblast.exception;

// Dilempar kalau bomb tidak bisa dipasang: kapasitas penuh, atau sudah ada
// bomb lain di petak yang sama 
public class BombPlacementException extends NangorBlastException {
    public BombPlacementException(String message) { super(message); }
}
