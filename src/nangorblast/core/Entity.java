package nangorblast.core;

/**
 * Akar hierarki objek hidup: Player, Enemy, Bomb, Explosion, PowerUp.
 */
public abstract class Entity implements Updatable, Renderable {

    protected volatile Position position;
    protected volatile boolean active = true;

    protected Entity(Position position) {
        this.position = position;
    }

    public Position getPosition() { return position; }
    public void setPosition(Position position) { this.position = position; }

    public boolean isActive() { return active; }
    public void deactivate() { this.active = false; }
}