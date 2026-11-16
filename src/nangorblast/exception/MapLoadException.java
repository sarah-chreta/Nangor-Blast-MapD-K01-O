package nangorblast.exception;

/** File map tidak ketemu, tidak terbaca, atau berisi karakter tak dikenal. */
public class MapLoadException extends NangorBlastException {
    public MapLoadException(String message) { super(message); }
    public MapLoadException(String message, Throwable cause) { super(message, cause); }
}
