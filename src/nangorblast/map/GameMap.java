package nangorblast.map;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import nangorblast.core.Direction;
import nangorblast.core.Position;

/**
 * Grid 14 x 10 tempat permainan berlangsung.
 *
 * GameMap menyimpan dua lapisan:
 *  1. tiles  : lantai (Tile biasa atau IceTile), tidak berubah selama permainan
 *  2. blocks : block di atas lantai (Indestructible/Destructible), bisa hancur
 *
 * Posisi memakai indeks 0-based: row 0..9, col 0..13.
 * Entitas yang bergerak (player, enemy, bomb) TIDAK disimpan di sini;
 * pengecekan tabrakan dengan entitas dilakukan pemanggil (GameWorld).
 */
public class GameMap {

    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final String name;
    private final char[][] layout;          // salinan layout awal, dipakai saat reset()
    private final Tile[][] tiles = new Tile[HEIGHT][WIDTH];
    // ConcurrentHashMap: block dibaca thread enemy/render dan diubah thread bomb secara bersamaan
    private final Map<Position, Block> blocks = new ConcurrentHashMap<>();

    private Position playerSpawn;
    private final List<Position> enemySpawns = new ArrayList<>();
    private Position bossSpawn;
    private Position exit;

    /** Dibuat oleh {@link MapLoader}. Layout harus sudah berukuran 14 x 10. */
    GameMap(String name, char[][] layout) {
        this.name = name;
        this.layout = copyOf(layout);
        buildTilesAndSpawns();
        buildBlocks();
    }

    // ------------------------------------------------------------------ query

    public String getName() {
        return name;
    }

    public boolean isWithinBounds(Position pos) {
        return pos != null
                && pos.row() >= 0 && pos.row() < HEIGHT
                && pos.col() >= 0 && pos.col() < WIDTH;
    }

    public Tile getTile(Position pos) {
        if (!isWithinBounds(pos)) {
            throw new IndexOutOfBoundsException("Posisi di luar map: " + pos);
        }
        return tiles[pos.row()][pos.col()];
    }

    /** Block aktif pada posisi tersebut (kosong jika tidak ada atau sudah hancur). */
    public Optional<Block> getBlockAt(Position pos) {
        Block b = blocks.get(pos);
        return (b != null && b.isActive()) ? Optional.of(b) : Optional.empty();
    }

    /**
     * Tile bisa dipijak: di dalam map, lantainya walkable, dan tidak ada block aktif.
     * Bomb dan enemy dicek terpisah oleh pemanggil.
     */
    public boolean isWalkable(Position pos) {
        return isWithinBounds(pos)
                && getTile(pos).isWalkable()
                && getBlockAt(pos).isEmpty();
    }

    /** Explosion berhenti di sini? (di luar map atau ada block aktif). Ice tidak menghalangi. */
    public boolean blocksExplosion(Position pos) {
        return !isWithinBounds(pos) || getBlockAt(pos).isPresent();
    }

    public boolean isIce(Position pos) {
        return isWithinBounds(pos) && getTile(pos).isSlippery();
    }

    // ------------------------------------------------------------------ ice

    /**
     * Menghitung posisi akhir player setelah melangkah ke {@code entered}
     * dengan arah {@code dir} (F07.3.4).
     *
     * Jika {@code entered} adalah Ice Tile, player terus meluncur searah
     * {@code dir} sampai:
     *  - mendarat di tile biasa, atau
     *  - tile berikutnya terhalang (block, batas map, atau entitas lain).
     *
     * @param entered  tile pertama yang dimasuki player (sudah dicek bisa dimasuki)
     * @param dir      arah gerak terakhir player
     * @param occupied mengembalikan true jika tile ditempati bomb/enemy/entitas penghalang
     */
    public Position getSlideEnd(Position entered, Direction dir, Predicate<Position> occupied) {
        Position current = entered;
        while (isIce(current)) {
            Position next = current.step(dir);
            if (!isWalkable(next) || occupied.test(next)) {
                break; // berhenti di tile sebelum penghalang
            }
            current = next;
        }
        return current;
    }

    // ------------------------------------------------------------------ perubahan

    /** Menghapus block yang sudah hancur supaya tile-nya bisa dilalui. */
    public void removeBlock(Position pos) {
        Block b = blocks.get(pos);
        if (b != null) {
            b.deactivate();
            blocks.remove(pos);
        }
    }

    /** Mengembalikan seluruh block ke kondisi awal (dipakai saat restart, F00.4). */
    public void reset() {
        buildBlocks();
    }

    // ------------------------------------------------------------------ spawn & exit

    public Position getPlayerSpawn() {
        return playerSpawn;
    }

    public List<Position> getEnemySpawns() {
        return Collections.unmodifiableList(enemySpawns);
    }

    public Position getBossSpawn() {
        return bossSpawn;
    }

    public Position getExit() {
        return exit;
    }

    public Collection<Block> getBlocks() {
        return Collections.unmodifiableCollection(blocks.values());
    }

    /**
     * Tile kosong terdekat yang bisa dilalui dari {@code from} (BFS),
     * dipakai saat titik respawn sedang ditempati (F01.2.4 no. 3).
     */
    public Position findNearestFreeTile(Position from, Predicate<Position> occupied) {
        Deque<Position> queue = new ArrayDeque<>();
        Set<Position> seen = new HashSet<>();
        queue.add(from);
        seen.add(from);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (isWalkable(cur) && !occupied.test(cur)) {
                return cur;
            }
            for (Direction d : Direction.values()) {
                Position n = cur.step(d);
                if (isWithinBounds(n) && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return from;
    }

    // ------------------------------------------------------------------ render

    /** Simbol lapisan map pada posisi tersebut (block > exit > tile). */
    public char symbolAt(Position pos) {
        Optional<Block> b = getBlockAt(pos);
        if (b.isPresent()) {
            return b.get().symbol();
        }
        if (pos.equals(exit)) {
            return 'X';
        }
        return getTile(pos).symbol();
    }

    /** Grid karakter map tanpa entitas, bisa langsung dipakai Renderer/WorldSnapshot. */
    public char[][] toCharGrid() {
        char[][] grid = new char[HEIGHT][WIDTH];
        for (int r = 0; r < HEIGHT; r++) {
            for (int c = 0; c < WIDTH; c++) {
                grid[r][c] = symbolAt(new Position(r, c));
            }
        }
        return grid;
    }

    /** Layout asli dari file (dipakai validasi). */
    char[][] getLayout() {
        return copyOf(layout);
    }

    // ------------------------------------------------------------------ pembangunan

    private void buildTilesAndSpawns() {
        for (int r = 0; r < HEIGHT; r++) {
            for (int c = 0; c < WIDTH; c++) {
                Position pos = new Position(r, c);
                char ch = layout[r][c];
                tiles[r][c] = (ch == 'I') ? new IceTile(pos) : new Tile(pos);
                switch (ch) {
                    case 'P' -> playerSpawn = pos;
                    case 'E' -> enemySpawns.add(pos);
                    case 'B' -> bossSpawn = pos;
                    case 'X' -> exit = pos;
                    default -> { /* tile biasa / block */ }
                }
            }
        }
    }

    private void buildBlocks() {
        blocks.clear();
        Position remoteHolder = findRemoteDetonatorBlock();
        for (int r = 0; r < HEIGHT; r++) {
            for (int c = 0; c < WIDTH; c++) {
                Position pos = new Position(r, c);
                switch (layout[r][c]) {
                    case '#' -> blocks.put(pos, new IndestructibleBlock(pos));
                    case 'D' -> blocks.put(pos, pos.equals(remoteHolder)
                            ? new DestructibleBlock(pos, true)
                            : new DestructibleBlock(pos));
                    default -> { }
                }
            }
        }
    }

    /**
     * Remote Detonator dijamin ada (F06.3 no. 9): disimpan di Destructible Block
     * yang paling dekat (jarak jalan BFS) dari spawn player.
     */
    private Position findRemoteDetonatorBlock() {
        if (playerSpawn == null) {
            return null;
        }
        Deque<Position> queue = new ArrayDeque<>();
        Set<Position> seen = new HashSet<>();
        queue.add(playerSpawn);
        seen.add(playerSpawn);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (layout[cur.row()][cur.col()] == 'D') {
                return cur;
            }
            for (Direction d : Direction.values()) {
                Position n = cur.step(d);
                if (isWithinBounds(n) && layout[n.row()][n.col()] != '#' && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return null;
    }

    private static char[][] copyOf(char[][] src) {
        char[][] out = new char[src.length][];
        for (int i = 0; i < src.length; i++) {
            out[i] = src[i].clone();
        }
        return out;
    }
}