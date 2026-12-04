package nangorblast.engine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import nangorblast.core.Direction;
import nangorblast.core.GameState;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;
import nangorblast.enemy.MantisBoss;
import nangorblast.enemy.NormalEnemy;
import nangorblast.entity.Player;
import nangorblast.exception.InvalidMapException;
import nangorblast.exception.MapLoadException;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;

// Nyiapin semua komponen sebelum permainan dimulai:
//   1. muat map yang ditentukan buat kelompok (Map D: White Glacier)
//   2. bikin entitas berdasarkan informasi di map
//   3. taruh Player dan Normal Enemy di titik spawn masing-masing
//   4. taruh Boss Enemy di area boss
//   5. Bomb dan Explosion dimulai kosong
//   6. skor 0 dan timer 300 detik
//   7. permainan masuk state PLAYING
public final class WorldInitializer {

    private static final String MAP_PATH = "config/map_d.txt";

    // Tiga pengejar dan dua pemantau; totalnya tetap lima.
    private static final NormalEnemy.Behavior[] BEHAVIORS = {
            NormalEnemy.Behavior.CHASE,
            NormalEnemy.Behavior.PATROL,
            NormalEnemy.Behavior.CHASE,
            NormalEnemy.Behavior.PATROL,
            NormalEnemy.Behavior.CHASE
    };

    private static final double NORMAL_ENEMY_SPEED = 1.8;
    private static final double BOSS_SPEED = 1.2;
    private static final int BOSS_SCORE = 500;
    private static final int MAX_PATROL_LEG = 5;

    private final Random random;

    public WorldInitializer(Random random) {
        this.random = random;
    }

    public void initialize(GameWorld world) throws MapLoadException, InvalidMapException {
        if (!Files.exists(Path.of(MAP_PATH))) {
            throw new MapLoadException("File map tidak ditemukan: " + MAP_PATH
                    + ". Jalankan permainan dari folder akar repo.");
        }

        GameMap map = MapLoader.load(MAP_PATH);
        world.clearAll();
        world.setMap(map);

        world.setPlayer(new Player(map.getPlayerSpawn()));

        List<Position> spawns = map.getEnemySpawns();
        for (int i = 0; i < spawns.size(); i++) {
            Position spawn = spawns.get(i);
            world.addEnemy(new NormalEnemy(
                    spawn,
                    BEHAVIORS[i % BEHAVIORS.length],
                    buildPatrolRoute(map, spawn),
                    NORMAL_ENEMY_SPEED));
        }

        MantisBoss boss = new MantisBoss(
                map.getBossSpawn(), BOSS_SPEED, BOSS_SCORE, Direction.LEFT, random);
        world.setBoss(boss);
        world.addEnemy(boss);

        world.setState(GameState.PLAYING);
    }

    // Jalur patrol tetap: jalan sejauh mungkin dari spawn ke satu arah, lalu
    // balik lagi. Dihitung sekali waktu enemy dibuat, jadi benar-benar "jalur
    // patrol yang telah ditentukan" 
    
    // NormalEnemy minta jalurnya minimal 2 titik dan harus memuat titik spawn.
    static List<Position> buildPatrolRoute(GameMap map, Position spawn) {
        List<Position> bestLeg = new ArrayList<>();

        for (Direction d : Direction.values()) {
            List<Position> leg = new ArrayList<>();
            Position cur = spawn;
            for (int i = 0; i < MAX_PATROL_LEG; i++) {
                Position next = cur.step(d);
                if (!map.isWalkable(next)) break;
                cur = next;
                leg.add(cur);
            }
            if (leg.size() > bestLeg.size()) {
                bestLeg = leg;
            }
        }

        List<Position> route = new ArrayList<>();
        route.add(spawn);
        route.addAll(bestLeg);
        // jalan balik, tanpa mengulang titik ujung dan titik spawn
        for (int i = bestLeg.size() - 2; i >= 0; i--) {
            route.add(bestLeg.get(i));
        }

        if (route.size() < 2) {
            // Spawn benar-benar terkurung: buat jalur dua titik supaya
            // constructor NormalEnemy tetap sah.
            route.add(spawn);
        }
        return route;
    }
}
