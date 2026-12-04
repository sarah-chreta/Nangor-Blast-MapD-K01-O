import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import nangorblast.core.*;
import nangorblast.engine.GameEngine;
import nangorblast.enemy.*;
import nangorblast.input.PlayerCommand;
import nangorblast.ui.GameView;

public class Shot {

    static GameView view = new GameView();
    static GameWorld world = new GameWorld();
    static GameEngine engine;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        new File("shots").mkdirs();

        view.setSize(GameView.WIDTH, GameView.HEIGHT);
        world.setState(GameState.MENU);
        engine = new GameEngine(world, 20261204L);

        view.setMenuIndex(0);
        snap("01-menu", 0.8);

        view.setShowHowToPlay(true);
        snap("02-howtoplay", 0.3);
        view.setShowHowToPlay(false);

        engine.startNewGame();
        System.out.println("map=" + world.getMap().getName()
                + " enemy=" + world.normalEnemiesRemaining()
                + " bossHp=" + world.getBoss().getHealth());
        Thread.sleep(600);
        snap("03-gameplay-awal", 1.2);

        // Luncuran es
        Position before = world.getPlayer().getPosition();
        for (int i = 0; i < 3; i++) { engine.submit(PlayerCommand.MOVE_RIGHT); Thread.sleep(300); }
        Thread.sleep(600);
        System.out.println("SLIDE: " + before + " -> " + world.getPlayer().getPosition());
        snap("04-ice-slide", 2.0);

        // Bomb dan ledakan
        engine.submit(PlayerCommand.PLACE_BOMB);
        Thread.sleep(350);
        snap("05-bomb-dipasang", 2.6);
        for (int i = 0; i < 300 && world.getExplosions().isEmpty(); i++) Thread.sleep(20);
        snap("06-explosion", 3.2);
        System.out.println("explosion tiles=" + (world.getExplosions().isEmpty() ? 0
                : world.getExplosions().get(0).getTiles().size()));

        // Power-up tampil
        world.getPlayer().addBlastRange();
        world.getPlayer().addBombCapacity();
        world.getPlayer().unlockRemote();
        engine.submit(PlayerCommand.SELECT_PUMPED_BOMB);
        Thread.sleep(200);
        Position pu = world.getPlayer().getPosition().step(Direction.DOWN);
        world.addPowerUp(new nangorblast.entity.PowerUps.FireUp(pu));
        world.showNotice("Fire Up: Jangkauan ledakan +1 (maks 5)");
        Thread.sleep(150);
        snap("07-powerup", 3.8);

        // Fase peringatan boss
        for (int i = 0; i < 600; i++) {
            if (world.getBoss() != null && world.getBoss().isWarning()) break;
            Thread.sleep(30);
        }
        System.out.println("BOSS warning=" + world.getBoss().isWarning()
                + " pola=" + world.getBoss().getCurrentPatternName().orElse("-"));
        snap("08-boss-warning", 4.5);

        engine.pause();
        snap("09-pause", 5.0);
        engine.resume();

        // Layar menang
        for (Enemy e : world.getEnemies()) {
            if (!(e instanceof MantisBoss)) e.takeDamage(99, world.nextSourceId());
        }
        MantisBoss boss = world.getBoss();
        for (int i = 0; i < 600 && boss.isAlive(); i++) {
            if (boss.isVulnerable()) boss.takeDamage(8, world.nextSourceId());
            Thread.sleep(25);
        }
        Thread.sleep(200);
        world.getPlayer().respawnAt(world.getMap().getExit());
        Thread.sleep(700);
        System.out.println("state=" + world.getState() + " skor=" + world.getScore());
        snap("10-win", 6.0);

        engine.stop();
        System.out.println("SELESAI");
        System.exit(0);
    }

    static void snap(String name, double t) throws Exception {
        view.advanceTime(t - view.getTime());
        view.setSnapshot(world.snapshot());
        for (int i = 0; i < 12; i++) {   // beberapa frame supaya interpolasi mengendap
            BufferedImage warm = new BufferedImage(GameView.WIDTH, GameView.HEIGHT,
                    BufferedImage.TYPE_INT_RGB);
            Graphics2D wg = warm.createGraphics();
            view.paint(wg);
            wg.dispose();
        }
        BufferedImage img = new BufferedImage(GameView.WIDTH, GameView.HEIGHT,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        view.paint(g);
        g.dispose();
        ImageIO.write(img, "png", new File("shots/" + name + ".png"));
        System.out.println("  simpan shots/" + name + ".png");
    }
}
