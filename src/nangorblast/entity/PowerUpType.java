package nangorblast.entity;

// Lima jenis Power-Up beserta lambangnya di legenda map.
public enum PowerUpType {
    BOMB_UP("Bomb Up", '+', "Kapasitas bomb +1 (maks 3)"),
    FIRE_UP("Fire Up", 'f', "Jangkauan ledakan +1 (maks 5)"),
    SPEED_UP("Speed Up", 's', "Kecepatan +50% (maks +100%)"),
    REMOTE_DETONATOR("Remote Detonator", 'r', "Membuka Remote Bomb"),
    HEART("Heart", 'h', "Nyawa +1 (maks 5)");

    private final String label;
    private final char symbol;
    private final String description;

    PowerUpType(String label, char symbol, String description) {
        this.label = label;
        this.symbol = symbol;
        this.description = description;
    }

    public String label()       { return label; }
    public char symbol()        { return symbol; }
    public String description() { return description; }
}
