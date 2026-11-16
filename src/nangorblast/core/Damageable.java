package nangorblast.core;

public interface Damageable {
    boolean takeDamage(int amount, long sourceId);
    boolean isAlive();
}
