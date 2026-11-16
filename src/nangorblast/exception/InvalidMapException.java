package nangorblast.exception;

// Map gagal validasi F00.3: ukuran salah atau jumlah spawn tidak sesuai. //
public class InvalidMapException extends NangorBlastException {
    public InvalidMapException(String message) { super(message); }
}