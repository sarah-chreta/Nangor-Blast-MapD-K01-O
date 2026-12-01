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

/**
 * Membaca file map dari folder config dan memvalidasinya (F00.3).
 *
 * Format file: 10 baris x 14 simbol sesuai legenda F07.2. Spasi dan '|'
 * diabaikan, jadi file boleh ditulis rapat ("#P..I...D...X#") atau berjarak.
 * Baris kosong, baris komentar "//", baris garis "+--+", dan baris nomor
 * kolom diabaikan.
 */
public final class MapLoader {

    /** Simbol yang dipakai Map D: White Glacier. */
    private static final String SUPPORTED = "#D.PEBXI";

    private static final int ENEMY_SPAWNS = 5;

    private MapLoader() {
    }

    /** Membaca, membangun, lalu memvalidasi map. Permainan tidak boleh mulai jika ini gagal. */
    public static GameMap load(String path) throws MapLoadException, InvalidMapException {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(path));
        } catch (IOException e) {
            throw new MapLoadException("Gagal membaca file map: " + path, e);
        }
        String name = Path.of(path).getFileName().toString();
        return loadFromLines(name, lines);
    }

    /** Versi tanpa file, berguna untuk pengujian. */
    public static GameMap loadFromLines(String name, List<String> lines)
            throws MapLoadException, InvalidMapException {
        char[][] layout = parse(lines);
        checkSymbolCounts(layout);
        GameMap map = new GameMap(name, layout);
        validate(map);
        return map;
    }

    /**
     * Validasi jalur (F00.3 no. 5-6): dengan BFS, player harus bisa mencapai
     * titik boss dan pintu keluar. Destructible Block dianggap bisa dilewati
     * (bisa dihancurkan bomb), Indestructible Block tidak. Gerakan di Ice
     * Tile disimulasikan meluncur sesuai aturan White Glacier.
     */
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

    // ------------------------------------------------------------------ parsing

    /**
     * Mengubah baris teks menjadi grid karakter.
     * Ukuran salah -> InvalidMapException, simbol tak dikenal -> MapLoadException
     * (mengikuti pembagian exception milik Sarah).
     */
    private static char[][] parse(List<String> lines) throws MapLoadException, InvalidMapException {
        List<String> rows = new ArrayList<>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("//") || line.startsWith("+")
                    || line.matches("[0-9 ]+")) {
                continue;
            }
            if (line.contains("|")) {
                line = line.substring(line.indexOf('|') + 1); // buang nomor baris di depan
            }
            rows.add(line.replace("|", "").replace(" ", ""));
        }

        if (rows.size() != GameMap.HEIGHT) {
            throw new InvalidMapException("Map harus " + GameMap.HEIGHT + " baris, ditemukan " + rows.size());
        }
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

    /** F00.3 no. 2: tepat 1 P, 5 E, 1 B, 1 X. Spawn otomatis di tile walkable dan tidak saling tumpuk. */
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

    // ------------------------------------------------------------------ BFS

    /**
     * BFS atas "titik berhenti" player. {@code stops} = tile tempat player bisa
     * berdiri diam; {@code touched} = semua tile yang pernah dilewati/disinggahi.
     */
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
            for (Direction d : Direction.values()) {
                Position next = cur.step(d);
                if (!passable(map, layout, next)) {
                    continue;
                }
                touched.add(next);
                // di atas es player terus meluncur sampai tile biasa / sebelum penghalang
                while (map.isIce(next) && passable(map, layout, next.step(d))) {
                    next = next.step(d);
                    touched.add(next);
                }
                if (stops.add(next)) {
                    queue.add(next);
                }
            }
        }
        return touched;
    }

    private static boolean passable(GameMap map, char[][] layout, Position p) {
        return map.isWithinBounds(p) && layout[p.row()][p.col()] != '#';
    }
}