package nangorblast.core;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Predicate;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.Hatchling;
import nangorblast.enemy.MantisBoss;
import nangorblast.enemy.NormalEnemy;
import nangorblast.entity.Bomb;
import nangorblast.entity.Explosion;
import nangorblast.entity.Player;
import nangorblast.entity.PowerUp;
import nangorblast.map.GameMap;

public final class GameWorld {

    public static final int INITIAL_TIMER_SECONDS = 300;

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    private volatile GameMap map;
    private volatile Player player;
    private volatile MantisBoss boss;

    private final List<Enemy> enemies = new CopyOnWriteArrayList<>();
    private final List<Bomb> bombs = new CopyOnWriteArrayList<>();
    private final List<Explosion> explosions = new CopyOnWriteArrayList<>();
    private final List<PowerUp> powerUps = new CopyOnWriteArrayList<>();

    private final AtomicInteger score = new AtomicInteger(0);
    private final AtomicLong timerMillis = new AtomicLong(INITIAL_TIMER_SECONDS * 1000L);
    private final AtomicLong sourceIdCounter = new AtomicLong(1);
    private volatile GameState state = GameState.MENU;

    private volatile String notice = "";
    private volatile double noticeRemaining = 0;

    // ================= AKSES DASAR =================

    public GameMap getMap()     { return map; }
    public Player getPlayer()   { return player; }
    public MantisBoss getBoss() { return boss; }

    public void setMap(GameMap map)      { this.map = map; }
    public void setPlayer(Player player) { this.player = player; }
    public void setBoss(MantisBoss boss) { this.boss = boss; }

    public List<Enemy> getEnemies()        { return enemies; }
    public List<Bomb> getBombs()           { return bombs; }
    public List<Explosion> getExplosions() { return explosions; }
    public List<PowerUp> getPowerUps()     { return powerUps; }

    public void addEnemy(Enemy e)         { enemies.add(e); }
    public void addBomb(Bomb b)           { bombs.add(b); }
    public void addExplosion(Explosion e) { explosions.add(e); }
    public void addPowerUp(PowerUp p)     { powerUps.add(p); }

    // ID unik per aktivasi serangan, mencegah damage ganda
    public long nextSourceId() {
        return sourceIdCounter.incrementAndGet();
    }

    public <T extends Entity> List<T> entitiesOf(Class<T> type) {
        lock.readLock().lock();
        try {
            List<T> out = new ArrayList<>();
            collect(type, enemies, out);
            collect(type, bombs, out);
            collect(type, explosions, out);
            collect(type, powerUps, out);
            Player p = player;
            if (p != null && p.isActive() && type.isInstance(p)) {
                out.add(type.cast(p));
            }
            return out;
        } finally {
            lock.readLock().unlock();
        }
    }

    private <T extends Entity> void collect(Class<T> type,
                                            List<? extends Entity> source, List<T> out) {
        for (Entity e : source) {
            if (e.isActive() && type.isInstance(e)) {
                out.add(type.cast(e));
            }
        }
    }

    // ================= PENGHALANG DINAMIS =================

    // Bomb aktif dan enemy menghalangi pergerakan player
    public Predicate<Position> occupiedForPlayer() {
        return p -> {
            for (Bomb b : bombs) {
                if (b.isActive() && b.getPosition().equals(p)) return true;
            }
            for (Enemy e : enemies) {
                if (e.isAlive() && e.getPosition().equals(p)) return true;
            }
            return false;
        };
    }

    // Dipakai enemy: boleh jalan kalau petaknya bisa dilalui, nggak ada bomb,
    // dan nggak ditempati enemy lain.
    public Predicate<Position> canEnterForEnemy(Enemy self) {
        GameMap m = map;
        return p -> {
            if (m == null || !m.isWalkable(p)) return false;
            for (Bomb b : bombs) {
                if (b.isActive() && b.getPosition().equals(p)) return false;
            }
            for (Enemy e : enemies) {
                if (e != self && e.isAlive() && e.getPosition().equals(p)) return false;
            }
            return true;
        };
    }

    // Versi tanpa pengecualian, dipakai buat nyari petak kosong.
    public Predicate<Position> occupiedByAnything() {
        return p -> {
            for (Bomb b : bombs) {
                if (b.isActive() && b.getPosition().equals(p)) return true;
            }
            for (Enemy e : enemies) {
                if (e.isAlive() && e.getPosition().equals(p)) return true;
            }
            Player pl = player;
            return pl != null && pl.isAlive() && pl.getPosition().equals(p);
        };
    }

    // ================= SKOR, WAKTU, STATE =================

    public int getScore()            { return score.get(); }
    public void addScore(int delta)  { score.addAndGet(delta); }
    public void setScore(int value)  { score.set(value); }

    public int getTimerSeconds()        { return (int) Math.ceil(timerMillis.get() / 1000.0); }
    public void consumeTime(double dt)  { timerMillis.addAndGet(-(long) (dt * 1000)); }
    public boolean isTimeUp()           { return timerMillis.get() <= 0; }
    public void resetTimer()            { timerMillis.set(INITIAL_TIMER_SECONDS * 1000L); }

    public GameState getState()           { return state; }
    public void setState(GameState state) { this.state = state; }

    // Pesan singkat di HUD, misalnya power-up yang baru diambil.
    public void showNotice(String text) {
        this.notice = text;
        this.noticeRemaining = 2.5;
    }

    public void tickNotice(double dt) {
        if (noticeRemaining > 0) {
            noticeRemaining -= dt;
            if (noticeRemaining <= 0) {
                noticeRemaining = 0;
                notice = "";
            }
        }
    }

    // ================= KONDISI AKHIR (F09.4) =================

    public int normalEnemiesRemaining() {
        int n = 0;
        for (Enemy e : enemies) {
            if (e instanceof NormalEnemy && e.isAlive()) n++;
        }
        return n;
    }

    public int aliveHatchlings() {
        int n = 0;
        for (Enemy e : enemies) {
            if (e instanceof Hatchling && e.isAlive()) n++;
        }
        return n;
    }

    public boolean isExitOpen() {
        MantisBoss b = boss;
        return normalEnemiesRemaining() == 0 && (b == null || !b.isAlive());
    }

    // ================= SNAPSHOT BUAT VIEW =================

    public WorldSnapshot snapshot() {
        lock.readLock().lock();
        try {
            GameMap m = map;
            char[][] grid = (m == null) ? new char[1][1] : m.toCharGrid();

            Player p = player;
            WorldSnapshot.PlayerView pv = (p == null) ? null
                    : new WorldSnapshot.PlayerView(
                        p.getPosition().row(), p.getPosition().col(), p.getDirection(),
                        p.getLives(), p.getBombCapacity(), p.getActiveBombs(),
                        p.getBlastRange(), p.getSpeed() / Player.BASE_SPEED,
                        p.isInvulnerable(), p.isSliding(), p.isRemoteUnlocked(),
                        p.getSelectedBomb());

            List<WorldSnapshot.EnemyView> ev = new ArrayList<>();
            for (Enemy e : enemies) {
                if (!e.isAlive() || e instanceof MantisBoss) continue;
                boolean hatch = e instanceof Hatchling;
                boolean chasing = (e instanceof NormalEnemy ne)
                        && ne.getState() == NormalEnemy.State.CHASE;
                ev.add(new WorldSnapshot.EnemyView(
                        System.identityHashCode(e),
                        e.getPosition().row(), e.getPosition().col(),
                        hatch ? "Hatchling" : "Normal Enemy", chasing, hatch));
            }

            MantisBoss b = boss;
            WorldSnapshot.BossView bv = (b == null || !b.isAlive()) ? null
                    : new WorldSnapshot.BossView(
                        System.identityHashCode(b),
                        b.getPosition().row(), b.getPosition().col(), b.getDirection(),
                        b.getHealth(), b.getMaxHealth(), b.getCurrentPhase(),
                        b.isVulnerable(), b.isWarning(), b.getCooldownRemaining(),
                        b.isWarning() ? b.getCurrentPlan()
                                .map(pl -> pl.warningTiles()).orElse(List.of())
                                : List.of(),
                        List.of(),
                        b.getCurrentPatternName().orElse(""));

            List<WorldSnapshot.BombView> bombView = new ArrayList<>();
            for (Bomb bo : bombs) {
                if (!bo.isActive()) continue;
                double ratio = Double.isInfinite(bo.getTotalFuse()) ? -1
                        : Math.max(0, bo.getFuseRemaining() / bo.getTotalFuse());
                bombView.add(new WorldSnapshot.BombView(
                        bo.getPosition().row(), bo.getPosition().col(),
                        bo.getType(), ratio));
            }

            List<WorldSnapshot.ExplosionView> expView = new ArrayList<>();
            for (Explosion x : explosions) {
                if (x.isActive()) {
                    expView.add(new WorldSnapshot.ExplosionView(x.getTiles(), x.getIntensity()));
                }
            }

            List<WorldSnapshot.PowerUpView> puView = new ArrayList<>();
            for (PowerUp pu : powerUps) {
                if (pu.isActive()) {
                    puView.add(new WorldSnapshot.PowerUpView(
                            pu.getPosition().row(), pu.getPosition().col(), pu.getType()));
                }
            }

            return new WorldSnapshot(grid, pv, ev, bv, bombView, expView, puView,
                    m == null ? null : m.getExit(),
                    score.get(), getTimerSeconds(), state,
                    normalEnemiesRemaining(), isExitOpen(), notice, noticeRemaining);
        } finally {
            lock.readLock().unlock();
        }
    }

    // Dipakai WorldInitializer: bersihkan semua entitas dan hitungan.
    public void clearAll() {
        lock.writeLock().lock();
        try {
            enemies.clear();
            bombs.clear();
            explosions.clear();
            powerUps.clear();
            score.set(0);
            resetTimer();
            sourceIdCounter.set(1);
            notice = "";
            noticeRemaining = 0;
            boss = null;
            player = null;
        } finally {
            lock.writeLock().unlock();
        }
    }
}
