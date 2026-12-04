package nangorblast.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Predicate;
import nangorblast.core.Direction;
import nangorblast.core.GameClock;
import nangorblast.core.GameState;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;
import nangorblast.enemy.AttackPattern;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.Hatchling;
import nangorblast.enemy.MantisBoss;
import nangorblast.enemy.NormalEnemy;
import nangorblast.entity.Bomb;
import nangorblast.entity.BombFactory;
import nangorblast.entity.BombType;
import nangorblast.entity.Explosion;
import nangorblast.entity.Player;
import nangorblast.entity.PowerUp;
import nangorblast.entity.PowerUpFactory;
import nangorblast.entity.PowerUpType;
import nangorblast.entity.RemoteBomb;
import nangorblast.event.BlockDestroyedEvent;
import nangorblast.event.EnemyKilledEvent;
import nangorblast.event.GameEventBus;
import nangorblast.event.PlayerDamagedEvent;
import nangorblast.event.PowerUpCollectedEvent;
import nangorblast.exception.NangorBlastException;
import nangorblast.input.PlayerCommand;
import nangorblast.map.GameMap;

// Spek F09.3. Mesin permainan: tiga thread pekerja yang jalan paralel sesuai
// flowchart Game Process di spek, ditambah Swing EDT sebagai penghasil input
// dan penggambar layar.
//
//   Thread "nb-game-loop"  : perintah pemain, aksi player, timer, cek akhir
//   Thread "nb-enemy-loop" : pergerakan Normal Enemy dan pola serangan Boss
//   Thread "nb-bombmap"    : sumbu bomb, Explosion, dan mekanisme lingkungan
//   Swing EDT              : nulis perintah ke antrean dan nggambar layar
//
// Semua thread ngambil waktu dari GameClock yang sama, jadi pause ngebekuin
// semuanya serentak tanpa tiap bagian perlu tahu soal pause.
public final class GameEngine {

    private static final int MAX_ALIVE_HATCHLINGS = 6;
    private static final int HATCHLING_HEALTH = 1;
    private static final double HATCHLING_SPEED = 2.2;
    private static final int HATCHLING_SCORE = 25;
    private static final int HATCHLING_CONTACT_DAMAGE = 1;

    private final GameWorld world;
    private final GameClock clock = new GameClock();
    private final GameEventBus bus = new GameEventBus();
    private final BlockingQueue<PlayerCommand> commands = new LinkedBlockingQueue<>();

    private final Random random;
    private final WorldInitializer initializer;
    private final ScoreManager scoreManager;
    private final ExplosionResolver explosionResolver;
    private final BombFactory bombFactory = new BombFactory();
    private final PowerUpFactory powerUpFactory;

    private final List<Thread> threads = new ArrayList<>();
    private volatile boolean running = false;
    private Runnable onStateChanged = () -> { };

    public GameEngine(GameWorld world, long seed) {
        this.world = world;
        this.random = new Random(seed);
        this.initializer = new WorldInitializer(random);
        this.powerUpFactory = new PowerUpFactory(random);
        this.scoreManager = new ScoreManager(world, bus);
        this.explosionResolver = new ExplosionResolver(world, bus);

        // Observer: Destructible Block yang hancur ngundi drop Power-Up.
        bus.subscribe(BlockDestroyedEvent.class, this::onBlockDestroyed);
    }

    public GameEventBus getEventBus() { return bus; }
    public GameClock getClock()       { return clock; }

    public void setOnStateChanged(Runnable r) { this.onStateChanged = r; }

    // ================= SIKLUS HIDUP =================

    public void startNewGame() throws NangorBlastException {
        stop();
        initializer.initialize(world);
        clock.resume();
        commands.clear();
        running = true;

        spawn("nb-game-loop", this::gameLoop);
        spawn("nb-enemy-loop", this::enemyLoop);
        spawn("nb-bombmap", this::bombMapLoop);
        onStateChanged.run();
    }

    private void spawn(String name, Runnable body) {
        Thread t = new Thread(body, name);
        t.setDaemon(true);
        t.start();
        threads.add(t);
    }

    public void stop() {
        running = false;
        for (Thread t : threads) {
            t.interrupt();
        }
        threads.clear();
    }

    // Menjeda seluruh proses permainan sekaligus.
    public void pause() {
        if (world.getState() != GameState.PLAYING) return;
        clock.pause();
        world.setState(GameState.PAUSED);
        onStateChanged.run();
    }

    public void resume() {
        if (world.getState() != GameState.PAUSED) return;
        clock.resume();
        world.setState(GameState.PLAYING);
        onStateChanged.run();
    }

    public void submit(PlayerCommand command) {
        if (world.getState() == GameState.PLAYING) {
            commands.offer(command);
        }
    }

    // ================= THREAD 1: perintah, player, timer, akhir =================

    private void gameLoop() {
        GameClock.Ticker ticker = clock.newTicker();
        while (running && !Thread.currentThread().isInterrupted()) {
            double dt = ticker.tick();
            if (world.getState() == GameState.PLAYING) {
                drainCommands();
                tickPlayer(dt);
                world.consumeTime(dt);
                world.tickNotice(dt);
                checkGameOver();
            }
            sleep(8);
        }
    }

    private void drainCommands() {
        Player player = world.getPlayer();
        if (player == null) return;

        List<PlayerCommand> batch = new ArrayList<>();
        commands.drainTo(batch);
        for (PlayerCommand c : batch) {
            switch (c) {
                case MOVE_UP    -> player.requestMove(Direction.UP);
                case MOVE_DOWN  -> player.requestMove(Direction.DOWN);
                case MOVE_LEFT  -> player.requestMove(Direction.LEFT);
                case MOVE_RIGHT -> player.requestMove(Direction.RIGHT);
                case PLACE_BOMB -> placeBomb(player);
                case SELECT_NORMAL_BOMB -> selectBomb(player, BombType.NORMAL);
                case SELECT_PUMPED_BOMB -> selectBomb(player, BombType.PUMPED);
                case SELECT_REMOTE_BOMB -> selectBomb(player, BombType.REMOTE);
                case DETONATE_REMOTE    -> detonateRemote();
            }
        }
    }

    private void selectBomb(Player player, BombType type) {
        if (player.selectBomb(type)) {
            world.showNotice("Bomb dipilih: " + type.label());
        } else {
            world.showNotice("Remote Bomb terkunci, cari Remote Detonator dulu");
        }
    }

    private void placeBomb(Player player) {
        if (!player.canPlaceBomb()) {
            world.showNotice("Kapasitas bomb penuh");
            return;
        }
        Position at = player.getPosition();
        for (Bomb b : world.getBombs()) {
            if (b.isActive() && b.getPosition().equals(at)) {
                return;                            // spek F02.3 no. 5
            }
        }
        world.addBomb(bombFactory.create(player.getSelectedBomb(), at, player));
        player.onBombPlaced();
    }

    // Memicu seluruh Remote Bomb aktif milik player.
    private void detonateRemote() {
        List<RemoteBomb> remotes = world.entitiesOf(RemoteBomb.class);
        if (remotes.isEmpty()) {
            world.showNotice("Tidak ada Remote Bomb aktif");
            return;
        }
        for (RemoteBomb rb : remotes) {
            rb.trigger();
        }
    }

    private void tickPlayer(double dt) {
        Player player = world.getPlayer();
        if (player == null || !player.isAlive()) return;

        player.update(dt);
        player.updateWithContext(dt, world.getMap(), world.occupiedForPlayer());
        collectPowerUps(player);
        checkEnemyContact(player);
    }

    private void collectPowerUps(Player player) {
        for (PowerUp pu : world.getPowerUps()) {
            if (!pu.isActive() || !pu.getPosition().equals(player.getPosition())) {
                continue;
            }
            pu.apply(player);
            pu.deactivate();
            bus.publish(new PowerUpCollectedEvent(pu.getType().label()));
            world.showNotice(pu.getType().label() + ": " + pu.getType().description());
        }
    }

    private void checkEnemyContact(Player player) {
        for (Enemy e : world.getEnemies()) {
            if (!e.isAlive() || !e.getPosition().equals(player.getPosition())) {
                continue;
            }
            int dmg = (e instanceof Hatchling h) ? h.getContactDamage() : 1;
            if (damagePlayer(dmg)) return;
        }
    }

    private boolean damagePlayer(int amount) {
        Player player = world.getPlayer();
        if (player == null) return false;

        boolean hit = player.takeDamage(amount, world.nextSourceId());
        if (!hit) return false;

        bus.publish(new PlayerDamagedEvent(player.getLives()));
        if (player.isAlive()) {
            // cari tile kosong terdekat kalau spawn ditempati.
            Position spawn = world.getMap().findNearestFreeTile(
                    player.getSpawnPoint(), world.occupiedByAnything());
            player.respawnAt(spawn);
            world.showNotice("Nyawa berkurang, kebal 1,5 detik");
        }
        return true;
    }

    // ================= THREAD 2: Normal Enemy dan Boss =================

    private void enemyLoop() {
        GameClock.Ticker ticker = clock.newTicker();
        while (running && !Thread.currentThread().isInterrupted()) {
            double dt = ticker.tick();
            if (world.getState() == GameState.PLAYING) {
                Player player = world.getPlayer();
                if (player != null && player.isAlive()) {
                    tickEnemies(dt, player);
                    tickBoss(dt, player);
                }
            }
            sleep(12);
        }
    }

    private void tickEnemies(double dt, Player player) {
        for (Enemy e : world.getEnemies()) {
            if (!e.isAlive() || e instanceof MantisBoss) continue;

            Predicate<Position> canEnter = world.canEnterForEnemy(e);
            if (e instanceof NormalEnemy ne) {
                ne.updateWithContext(dt, player.getPosition(), canEnter);
            } else if (e instanceof Hatchling h) {
                boolean touched = h.updateWithContext(dt, player.getPosition(), canEnter);
                if (touched) {
                    damagePlayer(h.getContactDamage());
                }
            }
        }
    }

    private void tickBoss(double dt, Player player) {
        MantisBoss boss = world.getBoss();
        if (boss == null || !boss.isAlive()) return;

        boss.update(dt);

        if (boss.isAttackReadyToResolve()) {
            boss.getCurrentPlan().ifPresent(plan -> applyAttack(boss, plan, player));
            boss.completeAttack();
            return;
        }

        if (!boss.isWarning() && !boss.isOnCooldown()) {
            // arah dikunci saat Warning dimulai.
            boss.setDirection(directionToward(boss.getPosition(), player.getPosition()));
            boss.startNextAttack(buildAttackContext(boss, player));
        }

        // Kontak langsung dengan boss juga melukai player.
        if (boss.getPosition().equals(player.getPosition())) {
            damagePlayer(1);
        }
    }

    private AttackPattern.AttackContext buildAttackContext(MantisBoss boss, Player player) {
        return new AttackPattern.AttackContext(
                boss.getPosition(),
                boss.getDirection(),
                player.getPosition(),
                boss.getCurrentPhase(),
                freeSpawnPositions(boss),
                wallPath(boss, player));
    }

    // Tile kosong di sekitar Mantis buat menaruh Hatchling.
    private List<Position> freeSpawnPositions(MantisBoss boss) {
        GameMap map = world.getMap();
        Predicate<Position> occupied = world.occupiedByAnything();
        List<Position> out = new ArrayList<>();

        for (int radius = 1; radius <= 2 && out.size() < 4; radius++) {
            for (int dr = -radius; dr <= radius; dr++) {
                for (int dc = -radius; dc <= radius; dc++) {
                    if (Math.abs(dr) != radius && Math.abs(dc) != radius) continue;
                    Position p = new Position(boss.getPosition().row() + dr,
                                              boss.getPosition().col() + dc);
                    if (map.isWalkable(p) && !occupied.test(p) && !out.contains(p)) {
                        out.add(p);
                    }
                }
            }
        }
        return out;
    }

    // Jalur menyusuri dinding arena buat Wall Crawl. Tile terakhir jadi tujuan.
    private List<Position> wallPath(MantisBoss boss, Player player) {
        GameMap map = world.getMap();
        Position start = boss.getPosition();

        Map<Position, Position> parent = new HashMap<>();
        Map<Position, Integer> dist = new HashMap<>();
        Deque<Position> queue = new ArrayDeque<>();
        Set<Position> seen = new HashSet<>();

        queue.add(start);
        seen.add(start);
        dist.put(start, 0);

        Position best = null;
        int bestDist = -1;

        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            int d = dist.get(cur);
            if (d > 9) continue;

            if (d >= 4 && touchesWall(map, cur) && !cur.equals(player.getPosition())
                    && d > bestDist) {
                best = cur;
                bestDist = d;
            }
            for (Direction dir : Direction.values()) {
                Position next = cur.step(dir);
                if (!map.isWalkable(next) || !seen.add(next)) continue;
                parent.put(next, cur);
                dist.put(next, d + 1);
                queue.add(next);
            }
        }

        if (best == null) return List.of();

        List<Position> path = new ArrayList<>();
        for (Position cur = best; cur != null && !cur.equals(start); cur = parent.get(cur)) {
            path.add(0, cur);
        }
        return path;
    }

    private boolean touchesWall(GameMap map, Position p) {
        for (Direction d : Direction.values()) {
            Position n = p.step(d);
            if (!map.isWithinBounds(n) || !map.isWalkable(n)) return true;
        }
        return false;
    }

    // Menerapkan akibat serangan tepat saat serangan berubah jadi aktif.
    private void applyAttack(MantisBoss boss, AttackPattern.AttackPlan plan, Player player) {
        switch (plan.effect()) {
            case DAMAGE_PLAYER -> {
                plan.bossDestination().ifPresent(boss::setPosition);   // Jump Slam
                if (plan.affectedTiles().contains(player.getPosition())) {
                    damagePlayer(1);
                }
            }
            case SUMMON_HATCHLINGS -> summonHatchlings(plan);
            case WALL_CRAWL_THEN_SCYTHE_SWIPE -> {
                plan.bossDestination().ifPresent(boss::setPosition);
                if (plan.affectedTiles().contains(player.getPosition())) {
                    damagePlayer(1);
                }
            }
        }
        world.showNotice("Mantis: " + boss.getCurrentPatternName().orElse("menyerang"));
    }

    private void summonHatchlings(AttackPattern.AttackPlan plan) {
        int room = MAX_ALIVE_HATCHLINGS - world.aliveHatchlings();
        int n = Math.min(plan.hatchlingCount(), Math.max(0, room));
        List<Position> spots = plan.warningTiles();

        for (int i = 0; i < n && i < spots.size(); i++) {
            world.addEnemy(new Hatchling(spots.get(i), HATCHLING_HEALTH,
                    HATCHLING_SPEED, HATCHLING_SCORE, HATCHLING_CONTACT_DAMAGE));
        }
    }

    private static Direction directionToward(Position from, Position to) {
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        if (Math.abs(dr) >= Math.abs(dc)) {
            return dr < 0 ? Direction.UP : Direction.DOWN;
        }
        return dc < 0 ? Direction.LEFT : Direction.RIGHT;
    }

    // ================= THREAD 3: bomb, ledakan, lingkungan =================

    private void bombMapLoop() {
        GameClock.Ticker ticker = clock.newTicker();
        while (running && !Thread.currentThread().isInterrupted()) {
            double dt = ticker.tick();
            if (world.getState() == GameState.PLAYING) {
                tickBombs(dt);
                tickExplosions(dt);
                sweepInactive();
            }
            sleep(10);
        }
    }

    private void tickBombs(double dt) {
        for (Bomb b : world.getBombs()) {
            if (!b.isActive()) continue;
            b.update(dt);
            if (b.isReady()) {
                explosionResolver.detonate(b);
            }
        }
    }

    private void tickExplosions(double dt) {
        Player player = world.getPlayer();

        for (Explosion ex : world.getExplosions()) {
            if (!ex.isActive()) continue;
            ex.update(dt);

            // player nggak kebal terhadap bomb sendiri.
            if (player != null && player.isAlive() && ex.covers(player.getPosition())) {
                if (player.takeDamage(1, ex.getSourceId())) {
                    bus.publish(new PlayerDamagedEvent(player.getLives()));
                    if (player.isAlive()) {
                        Position spawn = world.getMap().findNearestFreeTile(
                                player.getSpawnPoint(), world.occupiedByAnything());
                        player.respawnAt(spawn);
                        world.showNotice("Kena ledakan sendiri!");
                    }
                }
            }

            for (Enemy e : world.getEnemies()) {
                if (!e.isAlive() || !ex.covers(e.getPosition())) continue;
                int dmg = (e instanceof MantisBoss) ? ex.getBossDamage() : 1;
                boolean hit = e.takeDamage(dmg, ex.getSourceId());
                if (hit && !e.isAlive()) {
                    String name = (e instanceof MantisBoss) ? "Mantis"
                            : (e instanceof Hatchling) ? "Hatchling" : "Normal Enemy";
                    bus.publish(new EnemyKilledEvent(
                            name, e.getScoreValue(), e instanceof MantisBoss));
                    world.showNotice(name + " dikalahkan! +" + e.getScoreValue());
                }
            }
        }
    }

    private void sweepInactive() {
        world.getBombs().removeIf(b -> !b.isActive());
        world.getExplosions().removeIf(e -> !e.isActive());
        world.getPowerUps().removeIf(p -> !p.isActive());
    }

    // undian drop 30%, kecuali block yang dijamin Remote.
    private void onBlockDestroyed(BlockDestroyedEvent e) {
        if (e.guaranteedRemote()) {
            world.addPowerUp(powerUpFactory.create(
                    PowerUpType.REMOTE_DETONATOR, e.position()));
            world.showNotice("Remote Detonator muncul!");
            return;
        }
        if (powerUpFactory.rollDrop()) {
            world.addPowerUp(powerUpFactory.createRandom(e.position()));
        }
    }

    // ================= SPEK F09.4: KONDISI AKHIR =================

    private void checkGameOver() {
        Player player = world.getPlayer();
        if (player == null) return;

        if (!player.isAlive()) { finish(GameState.LOSE); return; }
        if (world.isTimeUp())  { finish(GameState.LOSE); return; }

        if (world.isExitOpen() && player.getPosition().equals(world.getMap().getExit())) {
            scoreManager.applyWinBonus();
            finish(GameState.WIN);
        }
    }

    private void finish(GameState result) {
        world.setState(result);
        clock.pause();
        onStateChanged.run();
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
