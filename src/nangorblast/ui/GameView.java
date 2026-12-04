package nangorblast.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JPanel;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.core.WorldSnapshot;

// Lapisan View. Cuma baca WorldSnapshot dan nggak pernah nyentuh model,
// jadi nggak ada kemungkinan View ikut ngubah keadaan permainan.

// Satu panel nggambar semua layar (menu, cara bermain, permainan, jeda,
// menang, kalah) 

public final class GameView extends JPanel {

    public static final int WIDTH = 1120;
    public static final int HEIGHT = 720;
    private static final int SIDEBAR = 300;
    private static final int PAD = 22;

    private volatile WorldSnapshot snapshot;
    private volatile int menuIndex = 0;
    private volatile boolean showHowToPlay = false;
    private volatile String errorMessage = null;
    private double time = 0;

    private int tileSize = 48;
    private int boardX = PAD;
    private int boardY = PAD;

    // Posisi halus tiap entitas, dipakai supaya perpindahan antar petak nggak kelihatan patah-patah
    private final Map<Integer, double[]> smoothed = new HashMap<>();
    private double playerRow = 0;
    private double playerCol = 0;

    public GameView() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Theme.POLAR_MIDNIGHT);
        setFocusable(true);
        setDoubleBuffered(true);
    }

    public void setSnapshot(WorldSnapshot s)   { this.snapshot = s; }
    public void setMenuIndex(int i)            { this.menuIndex = i; }
    public void setShowHowToPlay(boolean b)    { this.showHowToPlay = b; }
    public void setErrorMessage(String m)      { this.errorMessage = m; }
    public void advanceTime(double dt)         { this.time += dt; }
    public double getTime()                    { return time; }

    public void resetSmoothing() {
        smoothed.clear();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                           RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        WorldSnapshot s = snapshot;
        GameState state = (s == null) ? GameState.MENU : s.state();

        if (showHowToPlay) {
            // Latar penuh (langit, aurora, gunung) ditambah makhluk kecil
            Screens.howToPlayBackdrop(g, getWidth(), getHeight(), time);
            Screens.drawHowToPlay(g, getWidth(), getHeight(), time);
        } else if (state == GameState.MENU) {
            Screens.drawMenu(g, getWidth(), getHeight(), menuIndex, time, errorMessage);
        } else {
            drawBackdrop(g);
            drawBoard(g, s);
            Hud.draw(g, s, getWidth() - SIDEBAR + 8, PAD, SIDEBAR - PAD - 8,
                     getHeight() - PAD * 2, time);
            if (state == GameState.PAUSED) {
                Screens.drawPauseOverlay(g, getWidth(), getHeight(), time);
            } else if (state == GameState.WIN || state == GameState.LOSE) {
                Screens.drawEndOverlay(g, getWidth(), getHeight(), s, time);
            }
        }
        g.dispose();
    }

    // Aurora samar di latar, memberi kesan kawasan es pada malam hari.
    private void drawBackdrop(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, Theme.POLAR_MIDNIGHT,
                                     0, getHeight(), Theme.NAVY_DEEP));
        g.fillRect(0, 0, getWidth(), getHeight());

        for (int i = 0; i < 3; i++) {
            double phase = time * 0.18 + i * 1.9;
            int cy = (int) (getHeight() * (0.12 + 0.07 * i) + Math.sin(phase) * 22);
            Color c = (i % 2 == 0) ? Theme.AURORA_LAVENDER : Theme.ARCTIC_CYAN;
            g.setPaint(new GradientPaint(0, cy - 70, Theme.alpha(c, 0),
                                         0, cy + 70, Theme.alpha(c, 26)));
            g.fillRect(0, cy - 70, getWidth(), 140);
        }
    }

    // PAPAN PERMAINAN 

    private void drawBoard(Graphics2D g, WorldSnapshot s) {
        if (s == null || s.tiles() == null) return;
        int rows = s.tiles().length;
        int cols = s.tiles()[0].length;

        int availW = getWidth() - SIDEBAR - PAD * 2;
        int availH = getHeight() - PAD * 2 - 46;
        tileSize = Math.max(16, Math.min(availW / cols, availH / rows));
        int boardW = tileSize * cols;
        int boardH = tileSize * rows;
        boardX = PAD + (availW - boardW) / 2;
        boardY = PAD + 46 + (availH - boardH) / 2;

        drawBoardFrame(g, boardW, boardH);
        drawTitleStrip(g);

        // 1. Tile dasar
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = tileX(c);
                int y = tileY(r);
                char ch = s.tiles()[r][c];
                switch (ch) {
                    case '#' -> Sprites.indestructible(g, x, y, tileSize);
                    case 'D' -> Sprites.destructible(g, x, y, tileSize);
                    case 'I' -> Sprites.ice(g, x, y, tileSize, time * 0.35 + (r + c) * 0.12);
                    case 'X' -> Sprites.exit(g, x, y, tileSize, s.exitOpen(),
                                             0.5 + 0.5 * Math.sin(time * 4));
                    default -> Sprites.floor(g, x, y, tileSize);
                }
            }
        }

        // 2. Peringatan serangan boss
        if (s.boss() != null) {
            double pulse = 0.5 + 0.5 * Math.sin(time * 10);
            for (Position p : s.boss().warningTiles()) {
                if (inGrid(p, rows, cols)) {
                    Sprites.warningTile(g, tileX(p.col()), tileY(p.row()), tileSize, pulse);
                }
            }
        }

        // 3. Power-Up
        for (WorldSnapshot.PowerUpView pu : s.powerUps()) {
            Sprites.powerUp(g, tileX(pu.col()), tileY(pu.row()), tileSize, pu.type(), time);
        }

        // 4. Bomb
        for (WorldSnapshot.BombView b : s.bombs()) {
            Sprites.bomb(g, tileX(b.col()), tileY(b.row()), tileSize,
                         b.type(), b.fuseRatio(), time);
        }

        // 5. Enemy, boss, player (posisi dihaluskan di sisi tampilan)
        double smoothing = Math.min(1.0, 0.25);
        for (WorldSnapshot.EnemyView e : s.enemies()) {
            double[] pos = smooth(e.id(), e.row(), e.col(), smoothing);
            double x = boardX + pos[1] * tileSize;
            double y = boardY + pos[0] * tileSize;
            if (e.hatchling()) {
                Sprites.hatchling(g, x, y, tileSize, time);
            } else {
                Sprites.normalEnemy(g, x, y, tileSize, e.chasing(), time);
            }
        }

        if (s.boss() != null) {
            var b = s.boss();
            double[] pos = smooth(b.id(), b.row(), b.col(), smoothing);
            Sprites.mantis(g, boardX + pos[1] * tileSize, boardY + pos[0] * tileSize,
                           tileSize, b.direction(), b.vulnerable(), b.phase(), time);
        }

        if (s.player() != null) {
            var p = s.player();
            playerRow += (p.row() - playerRow) * 0.3;
            playerCol += (p.col() - playerCol) * 0.3;
            if (Math.abs(p.row() - playerRow) < 0.01) playerRow = p.row();
            if (Math.abs(p.col() - playerCol) < 0.01) playerCol = p.col();
            Sprites.player(g, boardX + playerCol * tileSize, boardY + playerRow * tileSize,
                           tileSize, p.direction(), p.invulnerable(), p.sliding(), time);
        }

        // 6. Explosion paling atas
        for (WorldSnapshot.ExplosionView ex : s.explosions()) {
            for (Position p : ex.tiles()) {
                if (inGrid(p, rows, cols)) {
                    Sprites.explosion(g, tileX(p.col()), tileY(p.row()),
                                      tileSize, ex.intensity(), time);
                }
            }
        }

        drawNotice(g, s, boardW, boardH);
    }

    private double[] smooth(int id, int row, int col, double k) {
        double[] cur = smoothed.get(id);
        if (cur == null) {
            cur = new double[] { row, col };
            smoothed.put(id, cur);
            return cur;
        }
        cur[0] += (row - cur[0]) * k;
        cur[1] += (col - cur[1]) * k;
        if (Math.abs(row - cur[0]) < 0.01) cur[0] = row;
        if (Math.abs(col - cur[1]) < 0.01) cur[1] = col;
        return cur;
    }

    private boolean inGrid(Position p, int rows, int cols) {
        return p.row() >= 0 && p.row() < rows && p.col() >= 0 && p.col() < cols;
    }

    private void drawBoardFrame(Graphics2D g, int boardW, int boardH) {
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 180));
        g.fillRoundRect(boardX - 10, boardY - 10, boardW + 20, boardH + 20, 14, 14);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 90));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(boardX - 10, boardY - 10, boardW + 20, boardH + 20, 14, 14);
    }

    private void drawTitleStrip(Graphics2D g) {
        g.setFont(Theme.display(23));
        g.setColor(Theme.SNOW_WHITE);
        g.drawString("NANGOR BLAST", boardX - 10, boardY - 26);

        g.setFont(Theme.body(12));
        g.setColor(Theme.MUTED_SLATE);
        g.drawString("MAP D  ·  WHITE GLACIER  ·  BOSS: MANTIS", boardX - 9, boardY - 12);
    }

    private void drawNotice(Graphics2D g, WorldSnapshot s, int boardW, int boardH) {
        if (s.notice() == null || s.notice().isBlank()) return;
        double fade = Math.min(1.0, s.noticeRemaining() / 0.6);

        g.setFont(Theme.bodyBold(13));
        int w = g.getFontMetrics().stringWidth(s.notice()) + 26;
        int x = boardX + (boardW - w) / 2;
        int y = boardY + boardH - 44;

        g.setColor(Theme.alpha(Theme.GLACIER_NAVY, (int) (225 * fade)));
        g.fillRoundRect(x, y, w, 30, 15, 15);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, (int) (140 * fade)));
        g.drawRoundRect(x, y, w, 30, 15, 15);
        g.setColor(Theme.alpha(Theme.SNOW_WHITE, (int) (255 * fade)));
        Sprites.drawCentered(g, s.notice(), x + w / 2, y + 20);
    }

    private int tileX(int col) { return boardX + col * tileSize; }
    private int tileY(int row) { return boardY + row * tileSize; }
}
