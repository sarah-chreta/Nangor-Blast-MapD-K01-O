import java.util.List;
import java.util.function.Predicate;
import nangorblast.core.*;
import nangorblast.engine.GameEngine;
import nangorblast.enemy.*;
import nangorblast.entity.*;
import nangorblast.input.PlayerCommand;
import nangorblast.map.*;

public class Verify {
    static int pass = 0, fail = 0;

    static void check(String name, boolean ok, String detail) {
        System.out.println((ok ? "  LULUS  " : "  GAGAL  ") + name + "   " + detail);
        System.out.flush();
        if (ok) pass++; else fail++;
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        // Validasi map 
        GameMap map = MapLoader.load("config/map_d.txt");
        check("F00.3 ukuran map 14x10",
              GameMap.WIDTH == 14 && GameMap.HEIGHT == 10, "14x10");
        check("F00.3 jumlah Normal Enemy tepat 5",
              map.getEnemySpawns().size() == 5,
              "player=" + map.getPlayerSpawn() + " boss=" + map.getBossSpawn()
              + " exit=" + map.getExit());

        try {
            MapLoader.load("config/tidak-ada.txt");
            check("F00.3 map tidak ada ditolak", false, "tidak melempar exception");
        } catch (Exception e) {
            check("F00.3 map tidak ada ditolak", true, e.getClass().getSimpleName());
        }

        // Slide Ice Tile 
        Predicate<Position> kosong = p -> false;

        Position lorong = map.getSlideEnd(new Position(1, 4), Direction.DOWN, kosong);
        check("F07.3.4 lorong es (1,4) ke bawah berhenti di (3,4)",
              lorong.equals(new Position(3, 4)), "hasil=" + lorong);

        Position mendarat = map.getSlideEnd(new Position(1, 4), Direction.RIGHT, kosong);
        check("F07.3.4 meluncur ke kanan berhenti di lantai biasa (1,5)",
              mendarat.equals(new Position(1, 5)), "hasil=" + mendarat);

        check("F07.3.4 tile (1,4) memang es", map.isIce(new Position(1, 4)), "");
        check("F03.2 no.13 es tidak menahan ledakan",
              !map.blocksExplosion(new Position(1, 4)), "");

        // Remote Detonator dijamin 
        long dijamin = map.getBlocks().stream()
                .filter(b -> b instanceof DestructibleBlock d && d.holdsRemoteDetonator())
                .count();
        check("F06.3 no.9 ada block penjamin Remote Detonator",
              dijamin == 1, dijamin + " block");

        // Mesin permainan 
        GameWorld world = new GameWorld();
        GameEngine engine = new GameEngine(world, 777L);
        engine.startNewGame();
        Thread.sleep(300);

        check("F00.2 state PLAYING setelah inisialisasi",
              world.getState() == GameState.PLAYING, world.getState().toString());
        check("F00.2 timer mulai 300 detik",
              world.getTimerSeconds() >= 299, world.getTimerSeconds() + " detik");
        check("F05.2 lima Normal Enemy hidup",
              world.normalEnemiesRemaining() == 5,
              world.normalEnemiesRemaining() + " enemy");
        check("F05.3 Mantis 8 health",
              world.getBoss().getHealth() == 8, "hp=" + world.getBoss().getHealth());
        check("F01.1 nilai awal player benar",
              world.getPlayer().getLives() == 3
              && world.getPlayer().getBombCapacity() == 1
              && world.getPlayer().getBlastRange() == 1,
              "nyawa=" + world.getPlayer().getLives()
              + " kapasitas=" + world.getPlayer().getBombCapacity()
              + " range=" + world.getPlayer().getBlastRange());
        check("F09.4 pintu keluar terkunci di awal", !world.isExitOpen(), "");

        // Player meluncur sungguhan di dalam game 
        Position p0 = world.getPlayer().getPosition();
        for (int i = 0; i < 3; i++) {
            engine.submit(PlayerCommand.MOVE_RIGHT);
            Thread.sleep(300);
        }
        Thread.sleep(500);
        Position p1 = world.getPlayer().getPosition();
        check("F07.3.4 player benar-benar meluncur melewati es",
              p1.col() >= 5, p0 + " -> " + p1);

        // Bomb dan Explosion 
        engine.submit(PlayerCommand.PLACE_BOMB);
        Thread.sleep(250);
        check("F02.3 bomb terpasang", world.getBombs().size() == 1,
              world.getBombs().size() + " bomb");
        check("F01.2.5 kapasitas terpakai",
              world.getPlayer().getActiveBombs() == 1, "");

        Thread.sleep(3400);
        check("F02.2.1 Normal Bomb meledak setelah 3 detik",
              world.getBombs().isEmpty(), "sisa=" + world.getBombs().size());
        check("F01.2.5 kapasitas kembali",
              world.getPlayer().getActiveBombs() == 0, "");

        // Pause 
        int tSebelum = world.getTimerSeconds();
        engine.pause();
        Thread.sleep(1200);
        check("F09.5 pause membekukan timer",
              world.getTimerSeconds() == tSebelum,
              tSebelum + " -> " + world.getTimerSeconds());
        check("F09.2 state PAUSED", world.getState() == GameState.PAUSED, "");
        engine.resume();
        Thread.sleep(1600);
        check("F09.5 resume menjalankan timer lagi",
              world.getTimerSeconds() < tSebelum, "sekarang " + world.getTimerSeconds());

        // Engine menjalankan siklus boss 
        boolean lihatWarning = false;
        long batas = System.currentTimeMillis() + 9000;
        while (System.currentTimeMillis() < batas && world.getState() == GameState.PLAYING) {
            if (world.getBoss().isWarning()) { lihatWarning = true; break; }
            Thread.sleep(25);
        }
        check("F05.3.1 engine menjalankan fase Warning boss", lihatWarning, "");

        MantisBoss boss = world.getBoss();
        if (!boss.isVulnerable()) {
            int hpAwal = boss.getHealth();
            boolean kena = boss.takeDamage(1, world.nextSourceId());
            check("F05.3.1 boss kebal saat tidak rentan",
                  !kena && boss.getHealth() == hpAwal, "hp tetap " + boss.getHealth());
        }
        engine.stop();

        // Kondisi menang 
        GameWorld w2 = new GameWorld();
        GameEngine e2 = new GameEngine(w2, 2024L);
        e2.startNewGame();
        Thread.sleep(250);

        for (Enemy e : w2.getEnemies()) {
            if (e instanceof MantisBoss mb) {
                while (mb.isAlive()) {
                    mb.setDirection(Direction.LEFT);
                    forceKill(mb, w2);
                }
            } else {
                e.takeDamage(99, w2.nextSourceId());
            }
        }
        Thread.sleep(200);
        check("F09.4 pintu keluar terbuka setelah semua musuh mati",
              w2.isExitOpen(), "sisa=" + w2.normalEnemiesRemaining());

        int skorSebelumBonus = w2.getScore();
        w2.getPlayer().respawnAt(w2.getMap().getExit());
        Thread.sleep(600);
        check("F09.4 state WIN saat mencapai Exit",
              w2.getState() == GameState.WIN, w2.getState().toString());
        check("F08.1 bonus skor diberikan saat WIN",
              w2.getScore() > skorSebelumBonus,
              skorSebelumBonus + " -> " + w2.getScore());
        e2.stop();

        System.out.println();
        System.out.println("HASIL: " + pass + " lulus, " + fail + " gagal");
        System.out.flush();
        System.exit(fail == 0 ? 0 : 1);
    }

    /** Boss hanya bisa dilukai saat rentan */
    static void forceKill(MantisBoss boss, GameWorld w) throws Exception {
        for (int i = 0; i < 400 && boss.isAlive(); i++) {
            if (boss.isVulnerable()) {
                boss.takeDamage(8, w.nextSourceId());
            }
            Thread.sleep(25);
        }
    }
}
