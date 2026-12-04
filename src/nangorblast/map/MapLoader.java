package nangorblast.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import nangorblast.core.Direction;
import nangorblast.core.Position;
import nangorblast.exception.InvalidMapException;
import nangorblast.exception.MapLoadException;
import nangorblast.exception.UnreachableObjectiveException;

// MapLoader = baca file map dari folder config, terus dicek valid atau nggak (spek F00.3).

// Format file: 10 baris x 14 simbol sesuai legenda spek.
// Spasi dan '|' diabaikan, jadi file boleh ditulis rapat ("#P..I...") atau pakai spasi.
// Baris kosong, komentar "//", garis "+--+", dan baris nomor kolom juga dilewati.

// Semua method-nya static, jadi cara pakainya langsung: MapLoader.load("config/map_d.txt")
public final class MapLoader {

    // simbol yang boleh ada di Map D (White Glacier)
    private static final String SUPPORTED = "#D.PEBXI";

    // spek: harus ada tepat 5 spawn enemy
    private static final int ENEMY_SPAWNS = 5;

    // constructor private biar MapLoader nggak bisa di-new (cuma kumpulan method static)
    private MapLoader() {
    }

    // Pintu masuk utama: baca file -> bangun map -> validasi.
    // Kalau ada yang salah, lempar exception dan game nggak boleh mulai.
    public static GameMap load(String path) throws MapLoadException, InvalidMapException {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(path));
        } catch (IOException e) {
            // file nggak ada / nggak bisa dibaca -> bungkus jadi MapLoadException (punya Sarah)
            throw new MapLoadException("Gagal membaca file map: " + path, e);
        }
        String name = Path.of(path).getFileName().toString();
        return loadFromLines(name, lines);
    }

    // sama kayak load(), tapi inputnya langsung list baris (gampang buat testing)
    public static GameMap loadFromLines(String name, List<String> lines)
            throws MapLoadException, InvalidMapException {
        char[][] layout = parse(lines);       // 1. teks -> grid karakter
        checkSymbolCounts(layout);            // 2. cek jumlah P, E, B, X
        GameMap map = new GameMap(name, layout); // 3. bangun objek map
        validate(map);                        // 4. cek ada jalan ke boss & exit
        return map;
    }

    // Validasi jalur (spek F00.3 no. 5-6):
    // pakai BFS dari spawn player, harus bisa nyampe ke boss DAN ke exit.
    // - tembok '#' nggak bisa dilewati
    // - block D dianggap bisa dilewati (karena bisa dibom)
    // - di es, gerakannya disimulasikan meluncur sesuai aturan White Glacier
    public static void validate(GameMap map) throws InvalidMapException {
        char[][] layout = map.getLayout();
        checkSymbolCounts(layout);

        Set<Position> reachable = reachableFrom(map, map.getPlayerSpawn());
        if (!reachable.contains(map.getBossSpawn())) {
            throw new UnreachableObjectiveException(
                    "Player tidak punya jalur ke area boss di " + map.getBossSpawn());
        }
        if (!reachable.contains(map.getExit())) {
            throw new UnreachableObjectiveException(
                    "Player tidak punya jalur ke pintu keluar di " + map.getExit());
        }
    }

    // ================= BACA FILE =================

    // Ubah baris-baris teks jadi grid karakter 10 x 14.
    // Ukuran salah -> InvalidMapException
    // Simbol aneh  -> MapLoadException (ngikutin pembagian exception punya Sarah)
    private static char[][] parse(List<String> lines) throws MapLoadException, InvalidMapException {
        // tahap 1: buang baris yang bukan isi map, rapikan sisanya
        List<String> rows = new ArrayList<>();
        for (String raw : lines) {
            String line = raw.strip();
            // lewati baris kosong, komentar, garis tabel, dan baris nomor kolom
            if (line.isEmpty() || line.startsWith("//") || line.startsWith("+")
                    || line.matches("[0-9 ]+")) {
                continue;
            }
            // kalau formatnya tabel kayak di spek ("2 | #| P|..."), buang nomor baris di depan
            if (line.contains("|")) {
                line = line.substring(line.indexOf('|') + 1);
            }
            // hapus semua '|' dan spasi, sisanya tinggal simbol map
            rows.add(line.replace("|", "").replace(" ", ""));
        }

        // tahap 2: cek jumlah baris
        if (rows.size() != GameMap.HEIGHT) {
            throw new InvalidMapException("Map harus " + GameMap.HEIGHT + " baris, ditemukan " + rows.size());
        }

        // tahap 3: cek panjang tiap baris & simbolnya
        char[][] layout = new char[GameMap.HEIGHT][];
        for (int r = 0; r < GameMap.HEIGHT; r++) {
            String row = rows.get(r);
            if (row.length() != GameMap.WIDTH) {
                throw new InvalidMapException("Baris " + (r + 1) + " harus " + GameMap.WIDTH
                        + " kolom, ditemukan " + row.length());
            }
            for (int c = 0; c < GameMap.WIDTH; c++) {
                if (SUPPORTED.indexOf(row.charAt(c)) < 0) {
                    throw new MapLoadException("Simbol '" + row.charAt(c) + "' tidak dikenal di baris "
                            + (r + 1) + " kolom " + (c + 1));
                }
            }
            layout[r] = row.toCharArray();
        }
        return layout;
    }

    // Spek F00.3 no. 2: harus tepat 1 player, 5 enemy, 1 boss, 1 exit.
    // (Spawn otomatis di tile yang bisa diinjek & nggak numpuk, karena
    //  tiap kotak di file cuma bisa diisi satu simbol.)
    private static void checkSymbolCounts(char[][] layout) throws InvalidMapException {
        int p = 0, e = 0, b = 0, x = 0;
        for (char[] row : layout) {
            for (char ch : row) {
                switch (ch) {
                    case 'P' -> p++;
                    case 'E' -> e++;
                    case 'B' -> b++;
                    case 'X' -> x++;
                    default -> { }
                }
            }
        }
        if (p != 1) throw new InvalidMapException("Spawn player harus tepat 1, ditemukan " + p);
        if (e != ENEMY_SPAWNS) throw new InvalidMapException("Spawn enemy harus tepat " + ENEMY_SPAWNS + ", ditemukan " + e);
        if (b != 1) throw new InvalidMapException("Spawn boss harus tepat 1, ditemukan " + b);
        if (x != 1) throw new InvalidMapException("Pintu keluar harus tepat 1, ditemukan " + x);
    }

    // ================= BFS CEK JALUR =================

    // Cari semua tile yang bisa dicapai player dari `start`.
    //
    // Ada dua kumpulan:
    //   stops   = tile tempat player bisa BERHENTI (dari sini dia bisa belok)
    //   touched = SEMUA tile yang pernah dilewati, termasuk es yang cuma dilalui pas meluncur
    
    // Kenapa dipisah? Di es player nggak bisa berhenti/belok di tengah,
    // jadi yang dijadikan titik lanjut BFS cuma `stops`.
    private static Set<Position> reachableFrom(GameMap map, Position start) {
        char[][] layout = map.getLayout();
        Set<Position> stops = new HashSet<>();
        Set<Position> touched = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        stops.add(start);
        touched.add(start);
        queue.add(start);

        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            for (Direction d : Direction.values()) {        // coba jalan ke 4 arah
                Position next = cur.step(d);
                if (!passable(map, layout, next)) {
                    continue;                               // ketutup tembok / keluar map
                }
                touched.add(next);
                // kalau masuk es, terus meluncur selama depannya masih bisa dilewati
                while (map.isIce(next) && passable(map, layout, next.step(d))) {
                    next = next.step(d);
                    touched.add(next);
                }
                // `next` sekarang = tempat player berhenti
                if (stops.add(next)) {
                    queue.add(next);                        // titik berhenti baru -> cek lagi dari sini
                }
            }
        }
        return touched;
    }

    // bisa dilewati buat validasi = masih di dalam map dan bukan tembok
    // (block D dianggap bisa dilewati karena nanti bisa dibom)
    private static boolean passable(GameMap map, char[][] layout, Position p) {
        return map.isWithinBounds(p) && layout[p.row()][p.col()] != '#';
    }
}
