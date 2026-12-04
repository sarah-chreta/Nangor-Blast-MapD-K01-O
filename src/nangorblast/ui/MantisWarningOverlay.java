package nangorblast.ui;

import nangorblast.core.Position;
import nangorblast.core.WorldSnapshot;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Objects;

/** Draws Mantis attack warning tiles and phase status from a world snapshot. */
public final class MantisWarningOverlay {
    private static final Color WARNING = new Color(238, 60, 69, 145);
    private static final Color BORDER = new Color(255, 217, 105, 230);
    private static final Color PANEL = new Color(13, 20, 34, 220);
    private final BufferedImage warningTile;

    public MantisWarningOverlay() { this(loadWarningTile()); }
    public MantisWarningOverlay(BufferedImage warningTile) { this.warningTile = warningTile; }

    /** Call after map tiles and before entities. Coordinates and sizes are pixels. */
    public void draw(Graphics2D graphics, WorldSnapshot.BossView boss, int originX, int originY, int tileSize, int viewportWidth) {
        Objects.requireNonNull(graphics, "graphics cannot be null");
        if (tileSize <= 0 || viewportWidth <= 0) throw new IllegalArgumentException("tileSize and viewportWidth must be positive");
        if (boss == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (boss.warning()) {
                float pulse = (float) (0.68 + 0.20 * Math.sin(System.nanoTime() / 140_000_000.0));
                for (Position tile : boss.warningTiles()) {
                    int x = originX + tile.col() * tileSize, y = originY + tile.row() * tileSize;
                    if (warningTile == null) {
                        g.setColor(WARNING); g.fillRoundRect(x + 3, y + 3, tileSize - 6, tileSize - 6, 10, 10);
                    } else {
                        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, pulse));
                        g.drawImage(warningTile, x, y, tileSize, tileSize, null);
                        g.setComposite(AlphaComposite.SrcOver);
                    }
                    g.setColor(BORDER); g.drawRoundRect(x + 2, y + 2, tileSize - 5, tileSize - 5, 9, 9);
                }
            }
            drawStatus(g, boss, viewportWidth);
        } finally { g.dispose(); }
    }

    private static void drawStatus(Graphics2D g, WorldSnapshot.BossView boss, int viewportWidth) {
        int x = Math.max(8, viewportWidth - 224), y = 12, width = 212, height = boss.warning() ? 74 : 62;
        g.setColor(PANEL); g.fillRoundRect(x, y, width, height, 14, 14);
        g.setColor(new Color(162, 188, 217, 220)); g.drawRoundRect(x, y, width, height, 14, 14);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13)); g.setColor(Color.WHITE);
        g.drawString("MANTIS · PHASE " + boss.phase(), x + 14, y + 22);
        String state = boss.warning() ? "ATTACK INCOMING " + seconds(boss.warningRemaining())
                : boss.vulnerable() ? "VULNERABLE " + seconds(boss.vulnerableRemaining())
                : boss.cooldownRemaining() > 0 ? "RECOVERING " + seconds(boss.cooldownRemaining()) : "WATCHING PLAYER";
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.setColor(boss.warning() ? new Color(255, 116, 105) : boss.vulnerable() ? new Color(115, 220, 255) : new Color(111, 224, 167));
        g.drawString(state, x + 14, y + 43);
        if (boss.warning()) { g.setColor(new Color(226, 234, 245)); g.drawString(boss.attackName().isBlank() ? "Attack" : boss.attackName(), x + 14, y + 63); }
    }

    private static String seconds(double value) { return String.format(Locale.ROOT, "%.1fs", Math.max(0, value)); }
    private static BufferedImage loadWarningTile() {
        try (InputStream stream = MantisWarningOverlay.class.getResourceAsStream("/assets/tile/warning_overlay.png")) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException ignored) { return null; }
    }
}
