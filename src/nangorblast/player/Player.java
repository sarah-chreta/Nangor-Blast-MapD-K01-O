package nangorblast.player;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombFactory;
import nangorblast.bomb.BombType;
import nangorblast.bomb.RemoteBomb;
import nangorblast.core.Damageable;
import nangorblast.core.Direction;
import nangorblast.core.Entity;
import nangorblast.core.GameWorld;
// BUTUH MAP WINDA, TOLONG YA
import nangorblast.core.Position;
import nangorblast.enemy.Enemy;
import nangorblast.exception.BombPlacementException;
import nangorblast.map.GameMap;
import nangorblast.map.Tile;
import nangorblast.powerup.PowerUp;

public class Player extends Entity implements Damageable {

    private static final int MAX_LIVES = 5;
    private static final int MAX_BOMB_CAPACITY = 3;
    private static final int MAX_BLAST_RANGE = 5;

    private static final double BASE_SPEED = 4.0;
    private static final double MAX_SPEED = 2 * BASE_SPEED;

    private static final double SPEED_STEP = 0.5 * BASE_SPEED;
    private static final double INVULNERABLE_TIME = 1.5;

    private static final int START_LIVES = 3;
    private static final int START_BOMB_CAPACITY = 1;
    private static final int START_BLAST_RANGE = 1;
    private static final long NO_SOURCE = -1L;


    private final GameWorld world;
    private final Position spawnPoint;

    private Direction direction;
    private int lives;
    private int bombCapacity;
    private int activeBombs;
    private int blastRange;
    private double speed;
    private boolean invulnerable;
    private double invulnerableTimer;
    private boolean remoteUnlocked;
    private BombType selectedBomb;
    private long lastHitSourceId;
    private boolean sliding;
    private double moveCooldown;

    public Player(Position spawnPoint, GameWorld world) {
        super(spawnPoint);
        this.spawnPoint = spawnPoint;
        this.world = world;
        reset();
    }


    // Pergerakan (F01.2.1) dan Ice Tile (F07.3.4)
    /**
     Gerak satu tile ke arah {@code dir}. Posisi tetap jika tile tujuan atau player sedang meluncur di Ice Tile (arah tidak bisa diubah).
     */
    public synchronized void move(Direction dir) {
        if (!isAlive() || sliding || moveCooldown > 0) {
            return;
        }
        direction = dir;
        stepTo(position.step(dir));
    }

    /** Satu langkah meluncur ke arah terakhir. Berhenti di tile biasa atau sebelum rintangan. */
    private void slide(GameMap map) {
        Position next = position.step(direction);
        if (!stepTo(next)) {
            sliding = false;
        }
    }

    /**
     * Pindah ke {@code next} jika bisa dimasuki. Mengatur jeda langkah dan
     * status sliding sesuai tile tujuan.
     *
     * @return true jika berhasil pindah
     */
    private boolean stepTo(Position next) {
       // BUTUH MAP ya windda untuk ice tilenya
        GameMap map = world.getMap();
        if (!canEnter(next, map)) {
            return false;
        }
        position = next;
        moveCooldown = 1.0 / speed;
        Tile tile = map.getTile(next);
        sliding = tile != null && tile.isSlippery();
        collectPowerUps();
        return true;
    }

    /** Ambil semua Power-Up di tile sekarang (F06.3): terapkan efek lalu hapus dari map. */
    private void collectPowerUps() {
        for (PowerUp pu : world.entitiesOf(PowerUp.class)) {
            if (pu.getPosition().equals(position)) {
                pu.apply(this);
                pu.deactivate();
                world.removeEntity(pu);
            }
        }
    }

    /**
     * Tile bisa dimasuki jika di dalam map, walkable (bukan block / Gate
     * tertutup, dicek oleh GameMap), dan tidak ditempati bomb aktif atau enemy.
     * Player boleh keluar dari tile bomb karena yang dicek hanya tile tujuan.
     */
    private boolean canEnter(Position pos, GameMap map) {
        if (!map.isWithinBounds(pos) || !map.isWalkable(pos)) {
            return false;
        }
        return !isOccupied(pos);
    }

    /** Ada bomb aktif atau enemy hidup di {@code pos}. */
    private boolean isOccupied(Position pos) {
        for (Bomb b : world.entitiesOf(Bomb.class)) {
            if (b.getPosition().equals(pos)) return true;
        }
        for (Enemy e : world.entitiesOf(Enemy.class)) {
            if (e.isAlive() && e.getPosition().equals(pos)) return true;
        }
        return false;
    }



    /** Dipanggil game loop tiap frame: jeda langkah, timer invulnerable, sliding. */
    @Override
    public synchronized void update(double deltaSeconds) {
        if (moveCooldown > 0) {
            moveCooldown = Math.max(0, moveCooldown - deltaSeconds);
        }
        if (invulnerable) {
            invulnerableTimer -= deltaSeconds;
            if (invulnerableTimer <= 0) {
                invulnerable = false;
                invulnerableTimer = 0;
            }
        }
        if (sliding && moveCooldown <= 0 && isAlive()) {
            slide(world.getMap());
        }
    }


    // Interaksi dengan Bomb (F01.2.5, F02.3)
  
    public synchronized Bomb placeBomb() throws BombPlacementException {
        if (!isAlive()) {
            throw new BombPlacementException("Player sudah tidak punya nyawa.");
        }
        if (!canPlaceBomb()) {
            throw new BombPlacementException(
                "Kapasitas bomb penuh (" + activeBombs + "/" + bombCapacity + ").");
        }
        if (!world.getMap().isWalkable(position)) {
            throw new BombPlacementException("Tile " + position + " tidak bisa ditempati bomb.");
        }
        for (Bomb b : world.entitiesOf(Bomb.class)) {
            if (b.getPosition().equals(position)) {
                throw new BombPlacementException("Sudah ada bomb aktif di " + position + ".");
            }
        }
        Bomb bomb = BombFactory.create(selectedBomb, this);
        activeBombs++;
        world.addEntity(bomb);
        return bomb;
    }

    /**
     * Pilih jenis bomb untuk pemasangan berikutnya. Tidak mengubah bomb
     * yang sudah terpasang.
     *
     * @throws BombPlacementException jika memilih REMOTE sebelum punya Remote Detonator
     */
    public synchronized void selectBomb(BombType type) throws BombPlacementException {
        if (type == BombType.REMOTE && !remoteUnlocked) {
            throw new BombPlacementException("Remote Bomb belum terbuka. Ambil Remote Detonator dulu.");
        }
        selectedBomb = type;
    }

    /**
     * Picu semua Remote Bomb aktif milik player (perintah DETONATE).
     *
     * @return jumlah Remote Bomb yang dipicu (0 berarti gagal: tidak ada Remote Bomb aktif)
     */
    public synchronized int detonateRemote() {
        int count = 0;
        for (RemoteBomb rb : world.entitiesOf(RemoteBomb.class)) {
            if (rb.getOwner() == this && !rb.isReady()) {
                rb.detonate();
                count++;
            }
        }
        return count;
    }

    public synchronized boolean canPlaceBomb() {
        return activeBombs < bombCapacity;
    }

    public synchronized void onBombExploded() {
        if (activeBombs > 0) {
            activeBombs--;
        }
    }


    // Nyawa dan respawn (F01.2.2, F01.2.4)

    @Override
    public synchronized boolean takeDamage(int amount, long sourceId) {
        if (amount <= 0 || !isAlive() || invulnerable || sourceId == lastHitSourceId) {
            return false;
        }
        lastHitSourceId = sourceId;
        lives--;
        if (lives > 0) {
            respawn(findRespawnPosition());
        } else {
            sliding = false;
        }
        return true;
    }

    /** Pindah ke {@code pos} dan kebal selama 1,5 detik. Power-up tidak hilang. */
    public synchronized void respawn(Position pos) {
        position = pos;
        direction = Direction.DOWN;
        sliding = false;
        moveCooldown = 0;
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_TIME;
    }

    /**
     * Titik spawn jika kosong; jika ditempati bomb/enemy, cari tile walkable
     * kosong terdekat dengan BFS dari titik spawn.
     */
    private Position findRespawnPosition() {
        GameMap map = world.getMap();
      // Ini juga mintol ya winda di map
        Queue<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        queue.add(spawnPoint);
        visited.add(spawnPoint);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (map.isWalkable(cur) && !isOccupied(cur)) {
                return cur;
            }
            for (Direction d : Direction.values()) {
                Position next = cur.step(d);
                if (map.isWithinBounds(next) && map.isWalkable(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return spawnPoint;
    }

    public synchronized boolean isInvulnerable() {
        return invulnerable;
    }

    @Override
    public synchronized boolean isAlive() {
        return lives > 0;
    }


    // Efek Power-Up (F06.2), dipanggil oleh PowerUp.apply(player)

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

    public synchronized void unlockRemote() {
        remoteUnlocked = true;
    }

    // Restart (F00.4)

    /** Kembalikan semua atribut ke nilai awal dan pindah ke titik spawn. */
    public synchronized void reset() {
        position = spawnPoint;
        active = true;
        direction = Direction.DOWN;
        lives = START_LIVES;
        bombCapacity = START_BOMB_CAPACITY;
        activeBombs = 0;
        blastRange = START_BLAST_RANGE;
        speed = BASE_SPEED;
        invulnerable = false;
        invulnerableTimer = 0;
        remoteUnlocked = false;
        selectedBomb = BombType.NORMAL;
        lastHitSourceId = NO_SOURCE;
        sliding = false;
        moveCooldown = 0;
    }

    // Tampilan dan getter

    @Override
    public char symbol() {
        return 'P';
    }

    public synchronized int getLives() { return lives; }
    public synchronized BombType getSelectedBomb() { return selectedBomb; }
    public synchronized Direction getDirection() { return direction; }
    public synchronized int getBombCapacity() { return bombCapacity; }
    public synchronized int getActiveBombs() { return activeBombs; }
    public synchronized int getBlastRange() { return blastRange; }
    public synchronized double getSpeed() { return speed; }
    public synchronized boolean isRemoteUnlocked() { return remoteUnlocked; }
    public synchronized boolean isSliding() { return sliding; }
    public Position getSpawnPoint() { return spawnPoint; }

    @Override
    public synchronized Position getPosition() { return position; }
}
