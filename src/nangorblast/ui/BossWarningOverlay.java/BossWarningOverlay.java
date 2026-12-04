package nangorblast.ui;

import nangorblast.core.Position;
import nangorblast.core.WorldSnapshot;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/** Draws Mantis attack telegraphs and status on the existing game canvas. */
public final class BossWarningOverlay {
    private static final Color WARNING_TINT = new Color(238, 60, 69, 145);
    private static final Color WARNING_BORDER = new Color(255, 217, 105, 230);
    private static final Color PANEL_BACKGROUND = new Color(13, 20, 34, 220);
    private static final Color PANEL_BORDER = new Color(162, 188, 217, 220);
    private static final Color READY_COLOR = new Color(111, 224, 167);
    private static final Color VULNERABLE_COLOR = new Color(115, 220, 255);
    private static final Color DANGER_COLOR = new Color(255, 116, 105);
    private static final Font STATUS_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    private static final Font DETAIL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);

    private final BufferedImage warningTile;

    public BossWarningOverlay() {
        this(loadWarningTile());
    }

    /** Allows a host asset manager to supply the warning tile image. */
    public BossWarningOverlay(BufferedImage warningTile) {
        this.warningTile = warningTile;
    }

    /**
     * Draw warning cells and a boss status card from the immutable world view.
     * Call after drawing map tiles and before entities, using pixel coordinates.
     */
    public void draw(Graphics2D graphics, WorldSnapshot.BossView boss,
                     int originX, int originY, int tileSize, int viewportWidth) {
        Objects.requireNonNull(graphics, "graphics cannot be null");
        if (tileSize <= 0 || viewportWidth <= 0) {
            throw new IllegalArgumentException("tileSize and viewportWidth must be positive");
        }
        if (boss == null) return;

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (boss.warning()) drawWarningTiles(g, boss, originX, originY, tileSize);
            drawStatusCard(g, boss, viewportWidth);
        } finally {
            g.dispose();
        }
    }

    private void drawWarningTiles(Graphics2D g, WorldSnapshot.BossView boss,
                                  int originX, int originY, int tileSize) {
        float pulse = (float) (0.68 + 0.20 * Math.sin(System.nanoTime() / 140_000_000.0));
        for (Position tile : boss.warningTiles()) {
            int x = originX + tile.col() * tileSize;
            int y = originY + tile.row() * tileSize;
            if (warningTile != null) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, pulse));
                g.drawImage(warningTile, x, y, tileSize, tileSize, null);
                g.setComposite(AlphaComposite.SrcOver);
            } else {
                g.setColor(WARNING_TINT);
                g.fillRoundRect(x + 3, y + 3, tileSize - 6, tileSize - 6, 10, 10);
            }
            g.setColor(WARNING_BORDER);
            g.drawRoundRect(x + 2, y + 2, tileSize - 5, tileSize - 5, 9, 9);
        }
    }

    private void drawStatusCard(Graphics2D g, WorldSnapshot.BossView boss, int viewportWidth) {
        int x = Math.max(8, viewportWidth - 224);
        int y = 12;
        int width = 212;
        int height = boss.warning() ? 74 : 62;
        g.setColor(PANEL_BACKGROUND);
        g.fillRoundRect(x, y, width, height, 14, 14);
        g.setColor(PANEL_BORDER);
        g.drawRoundRect(x, y, width, height, 14, 14);
        g.setFont(STATUS_FONT);
        g.setColor(Color.WHITE);
        g.drawString("MANTIS  ·  PHASE " + boss.phase(), x + 14, y + 22);

        String state;
        Color stateColor;
        if (boss.warning()) {
            state = "ATTACK INCOMING  " + formatSeconds(boss.warningRemaining());
            stateColor = DANGER_COLOR;
        } else if (boss.vulnerable()) {
            state = "VULNERABLE  " + formatSeconds(boss.vulnerableRemaining());
            stateColor = VULNERABLE_COLOR;
        } else if (boss.cooldownRemaining() > 0) {
            state = "RECOVERING  " + formatSeconds(boss.cooldownRemaining());
            stateColor = READY_COLOR;
        } else {
            state = "WATCHING PLAYER";
            stateColor = READY_COLOR;
        }
        g.setFont(DETAIL_FONT);
        g.setColor(stateColor);
        g.drawString(state, x + 14, y + 43);
        if (boss.warning()) {
            String pattern = boss.attackName().isBlank() ? "Attack" : boss.attackName();
            g.setColor(new Color(226, 234, 245));
            g.drawString(pattern, x + 14, y + 63);
        }
    }

    private static String formatSeconds(double seconds) {
        return String.format(java.util.Locale.ROOT, "%.1fs", Math.max(0, seconds));
    }

    private static BufferedImage loadWarningTile() {
        try (InputStream stream = BossWarningOverlay.class
                .getResourceAsStream("/assets/tile/warning_overlay.png")) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException ignored) {
            return null;
        }
    }
}
