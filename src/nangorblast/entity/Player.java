package nangorblast.entity;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import nangorblast.core.Damageable;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.Position;
import nangorblast.map.GameMap;

// Deeper, satu-satunya entitas yang dikendalikan pemain.
//
// Nilai awal: 3 nyawa, kapasitas bomb 1, jangkauan ledakan 1 tile.
// Batas atas:  5 nyawa, kapasitas 3, jangkauan 5 tile, kecepatan +100%.
//
// Pergerakan di es TIDAK dihitung ulang di sini. Player cuma melangkah satu
// tile; kalau tile itu ternyata es, titik berhentinya ditanyakan ke
// GameMap.getSlideEnd() punya modul map. Jadi aturan luncuran cuma ada di
// satu tempat, dan BFS validasi map memakai aturan yang persis sama.

public final class Player extends Entity implements Damageable {

    public static final int START_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int START_BOMB_CAPACITY = 1;
    public static final int MAX_BOMB_CAPACITY = 3;
    public static final int START_BLAST_RANGE = 1;
    public static final int MAX_BLAST_RANGE = 5;
    public static final double BASE_SPEED = 4.0;              // tile per detik
    public static final double MAX_SPEED = BASE_SPEED * 2;
    public static final double SPEED_STEP = BASE_SPEED * 0.5;
    public static final double INVULNERABLE_SECONDS = 1.5;
    private static final double SLIDE_FLAG_SECONDS = 0.35;    // buat penanda di HUD

    private final Position spawnPoint;

    private volatile Direction direction = Direction.RIGHT;
    private volatile int lives = START_LIVES;
    private volatile int bombCapacity = START_BOMB_CAPACITY;
    private volatile int activeBombs = 0;
    private volatile int blastRange = START_BLAST_RANGE;
    private volatile double speed = BASE_SPEED;
    private volatile boolean invulnerable = false;
    private volatile double invulnerableRemaining = 0;
    private volatile boolean remoteUnlocked = false;
    private volatile BombType selectedBomb = BombType.NORMAL;

    // Aktivasi serangan yang sudah pernah melukai player.
    // Satu ledakan / satu serangan boss cuma boleh mengurangi satu nyawa.
    private final Set<Long> processedSourceIds = new HashSet<>();

    private Direction pendingDirection = null;
    private double movementProgress = 0;
    private volatile double slideFlagRemaining = 0;

    public Player(Position spawn) {
        super(Objects.requireNonNull(spawn, "spawn tidak boleh null"));
        this.spawnPoint = spawn;
    }

    // ================= PERGERAKAN =================

    // Dipanggil game loop waktu perintah arah diambil dari antrean.
    public void requestMove(Direction d) {
        this.pendingDirection = d;
    }

    // Pergerakan dipisah dari update() karena butuh map dan daftar penghalang
    // dinamis (bomb & enemy), yang keduanya milik GameWorld.
    // Penamaannya disamakan dengan NormalEnemy dan Hatchling.
    public synchronized void updateWithContext(
            double deltaSeconds,
            GameMap map,
            Predicate<Position> occupied) {

        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException("deltaSeconds harus terhingga dan tidak negatif");
        }
        Objects.requireNonNull(map, "map tidak boleh null");
        Objects.requireNonNull(occupied, "occupied tidak boleh null");

        if (slideFlagRemaining > 0) {
            slideFlagRemaining = Math.max(0, slideFlagRemaining - deltaSeconds);
        }
        if (!isAlive()) {
            return;
        }

        movementProgress += speed * deltaSeconds;
        if (movementProgress < 1.0) {
            return;
        }
        movementProgress = 0;

        Direction d = pendingDirection;
        pendingDirection = null;
        if (d == null) {
            return;
        }
        this.direction = d;

        Position next = getPosition().step(d);
        if (!map.isWalkable(next) || occupied.test(next)) {
            return;                                  // terhalang, tetap di tempat
        }

        if (map.isIce(next)) {
            // Masuk es: titik berhentinya ditentukan modul map.
            Position stop = map.getSlideEnd(next, d, occupied);
            setPosition(stop);
            slideFlagRemaining = SLIDE_FLAG_SECONDS;
        } else {
            setPosition(next);
        }
    }

    // ================= NYAWA & RESPAWN =================

    @Override
    public synchronized boolean takeDamage(int amount, long sourceId) {
        if (amount <= 0 || !isActive() || invulnerable) {
            return false;
        }
        if (!processedSourceIds.add(sourceId)) {
            return false;                            // aktivasi yang sama
        }

        lives = Math.max(0, lives - amount);
        if (lives == 0) {
            deactivate();
            return true;
        }
        startInvulnerability();
        return true;
    }

    @Override
    public synchronized boolean isAlive() {
        return lives > 0 && isActive();
    }

    public synchronized void respawnAt(Position p) {
        setPosition(Objects.requireNonNull(p, "posisi respawn tidak boleh null"));
        pendingDirection = null;
        movementProgress = 0;
        slideFlagRemaining = 0;
        startInvulnerability();
    }

    private void startInvulnerability() {
        invulnerable = true;
        invulnerableRemaining = INVULNERABLE_SECONDS;
    }

    @Override
    public synchronized void update(double deltaSeconds) {
        if (!invulnerable) {
            return;
        }
        invulnerableRemaining -= deltaSeconds;
        if (invulnerableRemaining <= 0) {
            invulnerable = false;
            invulnerableRemaining = 0;
            // Serangan lama nggak relevan lagi setelah kebal habis.
            processedSourceIds.clear();
        }
    }

    // ================= POWER-UP =================

    public synchronized void addBombCapacity() {
        bombCapacity = Math.min(bombCapacity + 1, MAX_BOMB_CAPACITY);
    }

    public synchronized void addBlastRange() {
        blastRange = Math.min(blastRange + 1, MAX_BLAST_RANGE);
    }

    public synchronized void addSpeed() {
        speed = Math.min(speed + SPEED_STEP, MAX_SPEED);
    }

    public synchronized void addLife() {
        lives = Math.min(lives + 1, MAX_LIVES);
    }

    public void unlockRemote() {
        remoteUnlocked = true;
    }

    // ================= BOMB =================

    public boolean canPlaceBomb()  { return activeBombs < bombCapacity; }
    public synchronized void onBombPlaced()   { activeBombs++; }
    public synchronized void onBombExploded() { activeBombs = Math.max(0, activeBombs - 1); }

    // Remote Bomb baru bisa dipilih setelah Remote Detonator didapat.
    public boolean selectBomb(BombType type) {
        if (type == BombType.REMOTE && !remoteUnlocked) {
            return false;
        }
        this.selectedBomb = type;
        return true;
    }

    // ================= GETTER =================

    public Position getSpawnPoint()      { return spawnPoint; }
    public Direction getDirection()      { return direction; }
    public int getLives()                { return lives; }
    public int getBombCapacity()         { return bombCapacity; }
    public int getActiveBombs()          { return activeBombs; }
    public int getBlastRange()           { return blastRange; }
    public double getSpeed()             { return speed; }
    public boolean isInvulnerable()      { return invulnerable; }
    public boolean isRemoteUnlocked()    { return remoteUnlocked; }
    public boolean isSliding()           { return slideFlagRemaining > 0; }
    public BombType getSelectedBomb()    { return selectedBomb; }

    @Override
    public char symbol() {
        return 'P';
    }
}
