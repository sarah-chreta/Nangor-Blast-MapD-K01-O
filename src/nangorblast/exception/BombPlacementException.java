package nangorblast.exception;

/**
 * Dilempar ketika player gagal memasang bomb
 * (kapasitas penuh, tile tidak valid, atau Remote Bomb belum terbuka)
 */
public class BombPlacementException extends NangorBlastException {
    public BombPlacementException(String msg) {
        super(msg);
    }
}
