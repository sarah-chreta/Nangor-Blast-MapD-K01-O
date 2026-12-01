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

// GameMap = papan permainan ukuran 14 x 10.

// Isinya dua lapis:
//   1. tiles  -> lantainya (Tile biasa / IceTile), nggak pernah berubah
//   2. blocks -> block di atas lantai (tembok / D), bisa hancur kena bomb

// Posisi pakai indeks mulai 0: row 0-9, col 0-13.
// Player, enemy, dan bomb NGGAK disimpan di sini (itu di GameWorld punya Sarah).
// Jadi kalau perlu ngecek "ada bomb/enemy nggak di tile ini",
// yang manggil method harus ngasih tau lewat parameter `occupied`.
public class GameMap {

    // ukuran map sesuai spek
    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final String name;           // nama file map, misal "map_d.txt"
    private final char[][] layout;       // simpan layout awal, dipakai lagi pas reset()
    private final Tile[][] tiles = new Tile[HEIGHT][WIDTH];

    // block disimpan pakai Map<Position, Block> biar nyari block di posisi tertentu cepat.
    // Pakai ConcurrentHashMap karena beberapa thread akses barengan:
    // thread bomb ngehapus block, thread enemy & render ngebaca block.
    private final Map<Position, Block> blocks = new ConcurrentHashMap<>();

    // titik-titik penting di map, diisi waktu map dibangun
    private Position playerSpawn;
    private final List<Position> enemySpawns = new ArrayList<>();
    private Position bossSpawn;
    private Position exit;

    // constructor-nya nggak public, jadi GameMap cuma bisa dibikin lewat MapLoader
    // (biar map yang dipakai pasti udah divalidasi)
    GameMap(String name, char[][] layout) {
        this.name = name;
        this.layout = copyOf(layout);
        buildTilesAndSpawns();
        buildBlocks();
    }

    // ================= CEK-CEK POSISI =================

    public String getName() {
        return name;
    }

    // posisi masih di dalam map atau udah keluar?
    public boolean isWithinBounds(Position pos) {
        return pos != null
                && pos.row() >= 0 && pos.row() < HEIGHT
                && pos.col() >= 0 && pos.col() < WIDTH;
    }

    // ambil tile di posisi tertentu, kalau di luar map langsung error
    public Tile getTile(Position pos) {
        if (!isWithinBounds(pos)) {
            throw new IndexOutOfBoundsException("Posisi di luar map: " + pos);
        }
        return tiles[pos.row()][pos.col()];
    }

    // ambil block di posisi itu, tapi cuma kalau block-nya masih utuh.
    // Pakai Optional biar nggak return null (yang manggil tinggal cek isPresent/isEmpty)
    public Optional<Block> getBlockAt(Position pos) {
        Block b = blocks.get(pos);
        return (b != null && b.isActive()) ? Optional.of(b) : Optional.empty();
    }

    // bisa diinjek kalau: masih di dalam map, lantainya bisa diinjek, dan nggak ada block.
    // Bomb & enemy nggak dicek di sini, dicek sama yang manggil.
    public boolean isWalkable(Position pos) {
        return isWithinBounds(pos)
                && getTile(pos).isWalkable()
                && getBlockAt(pos).isEmpty();
    }

    // ledakan berhenti di sini? iya kalau udah keluar map atau ada block.
    // Es NGGAK nahan ledakan (spek F04 no. 13)
    public boolean blocksExplosion(Position pos) {
        return !isWithinBounds(pos) || getBlockAt(pos).isPresent();
    }

    // tile ini es atau bukan?
    public boolean isIce(Position pos) {
        return isWithinBounds(pos) && getTile(pos).isSlippery();
    }

    // ================= MEKANISME ES =================

    // Ngitung player bakal berhenti di mana setelah masuk ke tile `entered`.
    // Aturan spek (F07.3.4):
    //   - di es, player terus meluncur ke arah `dir`
    //   - berhenti kalau udah sampai tile biasa
    //   - atau berhenti SEBELUM penghalang (block, ujung map, bomb, enemy)
    //
    // `occupied` = fungsi dari pemanggil buat ngecek ada bomb/enemy di suatu tile,
    // karena GameMap sendiri nggak tau posisi bomb/enemy.
    public Position getSlideEnd(Position entered, Direction dir, Predicate<Position> occupied) {
        Position current = entered;
        while (isIce(current)) {                        // selama masih di atas es...
            Position next = current.step(dir);          // ...lihat tile depannya
            if (!isWalkable(next) || occupied.test(next)) {
                break;                                  // depannya ketutup -> berhenti di sini
            }
            current = next;                             // depannya aman -> maju terus
        }
        return current;                                 // posisi akhir player
    }

    // ================= PERUBAHAN MAP =================

    // dipanggil setelah block D hancur, biar tile-nya bisa dilewatin
    public void removeBlock(Position pos) {
        Block b = blocks.get(pos);
        if (b != null) {
            b.deactivate();
            blocks.remove(pos);
        }
    }

    // pas restart, semua block dibangun ulang dari layout awal (spek F00.4)
    public void reset() {
        buildBlocks();
    }

    // ================= SPAWN & EXIT =================

    public Position getPlayerSpawn() {
        return playerSpawn;
    }

    // dibungkus unmodifiable biar list-nya nggak bisa diubah dari luar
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

    // Nyari tile kosong terdekat, dipakai pas respawn kalau titik spawn lagi ketutup
    // (spek F01.2.4 no. 3).
    // Pakai BFS: mulai dari `from`, cek tetangganya, lalu tetangganya tetangga, dst.
    // Karena BFS nyebar rata, tile yang pertama ketemu pasti yang paling dekat.
    public Position findNearestFreeTile(Position from, Predicate<Position> occupied) {
        Deque<Position> queue = new ArrayDeque<>();   // antrian tile yang mau dicek
        Set<Position> seen = new HashSet<>();         // tile yang udah pernah masuk antrian
        queue.add(from);
        seen.add(from);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (isWalkable(cur) && !occupied.test(cur)) {
                return cur;                           // ketemu tile kosong
            }
            for (Direction d : Direction.values()) {  // masukin 4 tetangga ke antrian
                Position n = cur.step(d);
                if (isWithinBounds(n) && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return from; // jaga-jaga kalau nggak ketemu sama sekali
    }

    // ================= BUAT TAMPILAN =================

    // simbol di posisi tertentu, urutan prioritas: block -> exit -> lantai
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

    // seluruh map dalam bentuk grid karakter, dipakai Renderer punya Sarah
    // (belum ada player/enemy/bomb, itu ditimpa sama Renderer)
    public char[][] toCharGrid() {
        char[][] grid = new char[HEIGHT][WIDTH];
        for (int r = 0; r < HEIGHT; r++) {
            for (int c = 0; c < WIDTH; c++) {
                grid[r][c] = symbolAt(new Position(r, c));
            }
        }
        return grid;
    }

    // layout asli dari file, dipakai MapLoader buat validasi
    char[][] getLayout() {
        return copyOf(layout);
    }

    // ================= MEMBANGUN MAP =================

    // baca layout satu per satu, bikin tile, sekalian catat posisi P, E, B, X
    private void buildTilesAndSpawns() {
        for (int r = 0; r < HEIGHT; r++) {
            for (int c = 0; c < WIDTH; c++) {
                Position pos = new Position(r, c);
                char ch = layout[r][c];
                // 'I' jadi IceTile, sisanya Tile biasa
                tiles[r][c] = (ch == 'I') ? new IceTile(pos) : new Tile(pos);
                switch (ch) {
                    case 'P' -> playerSpawn = pos;
                    case 'E' -> enemySpawns.add(pos);
                    case 'B' -> bossSpawn = pos;
                    case 'X' -> exit = pos;
                    default -> { } // simbol lain nggak perlu dicatat
                }
            }
        }
    }

    // bikin semua block dari layout ('#' jadi tembok, 'D' jadi block D).
    // Dipanggil waktu awal DAN waktu reset, makanya diawali clear().
    private void buildBlocks() {
        blocks.clear();
        Position remoteHolder = findRemoteDetonatorBlock();
        for (int r = 0; r < HEIGHT; r++) {
            for (int c = 0; c < WIDTH; c++) {
                Position pos = new Position(r, c);
                switch (layout[r][c]) {
                    case '#' -> blocks.put(pos, new IndestructibleBlock(pos));
                    // block D yang kepilih ditandai nyimpen Remote Detonator
                    case 'D' -> blocks.put(pos, pos.equals(remoteHolder)
                            ? new DestructibleBlock(pos, true)
                            : new DestructibleBlock(pos));
                    default -> { }
                }
            }
        }
    }

    // Nentuin block D mana yang nyimpen Remote Detonator (spek F06.3 no. 9).
    // Dipilih block D yang paling dekat dari spawn player (pakai BFS),
    // biar player pasti bisa dapet.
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
                return cur; // block D pertama yang ketemu = yang paling dekat
            }
            for (Direction d : Direction.values()) {
                Position n = cur.step(d);
                // tembok '#' nggak bisa dilewati, jadi nggak dimasukin antrian
                if (isWithinBounds(n) && layout[n.row()][n.col()] != '#' && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return null;
    }

    // bikin salinan array 2D, biar layout asli nggak keubah dari luar
    private static char[][] copyOf(char[][] src) {
        char[][] out = new char[src.length][];
        for (int i = 0; i < src.length; i++) {
            out[i] = src[i].clone();
        }
        return out;
    }
}
