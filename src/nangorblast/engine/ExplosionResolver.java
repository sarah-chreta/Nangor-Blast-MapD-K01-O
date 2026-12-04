package nangorblast.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import nangorblast.core.Direction;
import nangorblast.core.GameWorld;
import nangorblast.core.Position;
import nangorblast.entity.Bomb;
import nangorblast.entity.Explosion;
import nangorblast.event.BlockDestroyedEvent;
import nangorblast.event.GameEventBus;
import nangorblast.map.Block;
import nangorblast.map.DestructibleBlock;
import nangorblast.map.GameMap;

// Ngitung area ledakan dan nerapin akibatnya.
//
// Aturan penyebaran yang dijaga di sini:
//   - nyebar ke atas, bawah, kiri, kanan, plus tile tengahnya
//   - Indestructible Block nahan; tile-nya BUKAN bagian area ledakan
//   - Destructible Block hancur, ledakan berhenti, dan tile-nya juga BUKAN
//     bagian area ledakan
//   - Ice Tile nggak nahan penyebaran sama sekali
//   - rantai ledakan micu bomb lain, dan dibatasi biar game nggak macet
public final class ExplosionResolver {

    // Batas rantai dalam satu aktivasi, mencegah permainan macet.
    public static final int MAX_CHAIN = 16;

    private final GameWorld world;
    private final GameEventBus bus;

    public ExplosionResolver(GameWorld world, GameEventBus bus) {
        this.world = world;
        this.bus = bus;
    }

    // Meledakkan satu bomb beserta seluruh rantainya.
    public List<Explosion> detonate(Bomb first) {
        List<Explosion> created = new ArrayList<>();
        Deque<Bomb> queue = new ArrayDeque<>();
        Set<Bomb> handled = new LinkedHashSet<>();
        queue.add(first);

        int guard = 0;
        while (!queue.isEmpty() && guard++ < MAX_CHAIN) {
            Bomb bomb = queue.poll();
            if (bomb == null || !bomb.isActive() || !handled.add(bomb)) {
                continue;
            }

            Explosion ex = explode(bomb);
            created.add(ex);

            // bomb yang kena ledakan langsung ikut terpicu.
            for (Bomb other : world.getBombs()) {
                if (other.isActive() && !handled.contains(other)
                        && ex.covers(other.getPosition())) {
                    other.trigger();
                    queue.add(other);
                }
            }
        }
        return created;
    }

    private Explosion explode(Bomb bomb) {
        GameMap map = world.getMap();
        Position center = bomb.getPosition();
        long sourceId = world.nextSourceId();

        List<Position> tiles = new ArrayList<>();
        tiles.add(center);                       

        for (Direction d : Direction.values()) {
            Position cur = center;
            for (int i = 0; i < bomb.getBlastRange(); i++) {
                cur = cur.step(d);
                if (!map.isWithinBounds(cur)) {
                    break;
                }

                Optional<Block> blockHere = map.getBlockAt(cur);
                if (blockHere.isPresent()) {
                    Block block = blockHere.get();
                    if (block instanceof DestructibleBlock destructible) {
                        boolean guaranteed = destructible.holdsRemoteDetonator();
                        destructible.takeDamage(1, sourceId);
                        map.removeBlock(cur);
                        bus.publish(new BlockDestroyedEvent(cur, guaranteed));
                    }
                    break;   
                }
                tiles.add(cur);
            }
        }

        bomb.deactivate();
        bomb.getOwner().onBombExploded();

        Explosion ex = new Explosion(center, tiles, bomb.getOwner(),
                bomb.getBossDamage(), sourceId);
        world.addExplosion(ex);
        return ex;
    }
}