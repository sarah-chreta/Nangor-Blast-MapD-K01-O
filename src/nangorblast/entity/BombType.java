package nangorblast.entity;

// Tiga jenis bomb yang bisa dipilih player
public enum BombType {
    NORMAL("Normal Bomb"),
    PUMPED("Pumped Bomb"),
    REMOTE("Remote Bomb");

    private final String label;

    BombType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}

