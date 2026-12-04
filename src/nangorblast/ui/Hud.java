package nangorblast.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import nangorblast.core.WorldSnapshot;
import nangorblast.entity.BombType;
import nangorblast.entity.Player;

// Panel samping: nyawa, skor, waktu, status bomb, dan keadaan boss.
final class Hud {

    private Hud() { }

    static void draw(Graphics2D g, WorldSnapshot s, int x, int y, int w, int h, double t) {
        if (s == null) return;

        panel(g, x, y, w, h);
        int cy = y + 26;

        cy = section(g, "STATUS DEEPER", x + 18, cy, w - 36);
        if (s.player() != null) {
            var p = s.player();
            cy = hearts(g, x + 18, cy, p.lives());
            cy = statRow(g, x + 18, cy, w - 36, "ui_bomb", "Kapasitas bomb",
                         p.activeBombs() + " / " + p.bombCapacity(),
                         p.bombCapacity(), Player.MAX_BOMB_CAPACITY, Theme.ARCTIC_CYAN);
            cy = statRow(g, x + 18, cy, w - 36, "ui_fire", "Jangkauan ledak",
                         p.blastRange() + " tile",
                         p.blastRange(), Player.MAX_BLAST_RANGE, Theme.EMBER_GLOW);
            cy = statRow(g, x + 18, cy, w - 36, "ui_speed", "Kecepatan",
                         String.format("%.0f%%", p.speedRatio() * 100),
                         (int) Math.round(p.speedRatio() * 100), 200, Theme.FROZEN_MIST);
            cy = bombSelector(g, x + 18, cy + 4, w - 36, p);
            if (p.sliding()) {
                cy = tag(g, x + 18, cy, "MELUNCUR DI ES", Theme.ARCTIC_CYAN);
            } else if (p.invulnerable()) {
                cy = tag(g, x + 18, cy, "KEBAL SEMENTARA", Theme.SNOW_WHITE);
            }
        }

        cy += 12;
        cy = section(g, "MISI", x + 18, cy, w - 36);
        BufferedImage enemyIcon = Assets.get("ui", "ui_enemy");
        int missionX = x + 18;
        if (enemyIcon != null) {
            g.drawImage(enemyIcon, missionX, cy - 12, 14, 14, null);
            missionX += 19;
        }
        cy = keyValue(g, missionX, cy, w - 36 - (missionX - (x + 18)), "Normal Enemy tersisa",
                      String.valueOf(s.enemiesRemaining()));
        cy = keyValue(g, x + 18, cy, w - 36, "Pintu keluar",
                      s.exitOpen() ? "TERBUKA" : "TERKUNCI");

        if (s.boss() != null) {
            cy += 10;
            bossBlock(g, x + 18, cy, w - 36, s.boss(), t);
        }

        footer(g, s, x + 18, y + h - 86, w - 36);
    }

    private static void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(Theme.alpha(Theme.GLACIER_NAVY, 215));
        g.fillRoundRect(x, y, w, h, 16, 16);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 70));
        g.setStroke(new BasicStroke(1.4f));
        g.drawRoundRect(x, y, w, h, 16, 16);
    }

    private static int section(Graphics2D g, String title, int x, int y, int w) {
        g.setFont(Theme.display(14));
        g.setColor(Theme.ARCTIC_CYAN);
        g.drawString(title, x, y);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 80));
        g.setStroke(new BasicStroke(1f));
        g.drawLine(x, y + 7, x + w, y + 7);
        return y + 26;
    }


    private static int bossHeading(Graphics2D g, String name, String phase, int x, int y, int w) {
        g.setFont(Theme.display(14));
        g.setColor(Theme.ARCTIC_CYAN);
        g.drawString(name, x, y);
        int nameW = g.getFontMetrics().stringWidth(name);

        g.setFont(Theme.bodyBold(10));
        int padH = 8;
        int phaseW = g.getFontMetrics().stringWidth(phase) + padH * 2;
        int chipH = 17;
        int chipX = x + nameW + 10;
        int chipY = y - chipH + 3;
        g.setColor(Theme.alpha(Theme.AURORA_LAVENDER, 55));
        g.fillRoundRect(chipX, chipY, phaseW, chipH, chipH, chipH);
        g.setColor(Theme.alpha(Theme.AURORA_LAVENDER, 190));
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(chipX, chipY, phaseW, chipH, chipH, chipH);
        g.setColor(Theme.SNOW_WHITE);
        g.drawString(phase, chipX + padH, y - 2);

        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 80));
        g.setStroke(new BasicStroke(1f));
        g.drawLine(x, y + 7, x + w, y + 7);
        return y + 26;
    }

    private static int hearts(Graphics2D g, int x, int y, int lives) {
        g.setFont(Theme.body(12));
        g.setColor(Theme.MUTED_SLATE);
        g.drawString("Nyawa", x, y);

        BufferedImage full = Assets.get("ui", "ui_heart");
        BufferedImage empty = Assets.get("ui", "ui_heart_empty");
        for (int i = 0; i < Player.MAX_LIVES; i++) {
            int hx = x + 72 + i * 22;
            boolean filled = i < lives;
            BufferedImage icon = filled ? full : empty;
            if (icon != null) {
                g.drawImage(icon, hx, y - 12, 16, 16, null);
                continue;
            }
            g.setColor(filled ? Theme.EMBER_GLOW : Theme.alpha(Theme.MUTED_SLATE, 70));
            if (filled) {
                g.fillOval(hx, y - 11, 13, 13);
            } else {
                g.setStroke(new BasicStroke(1.4f));
                g.drawOval(hx, y - 11, 13, 13);
            }
        }
        return y + 24;
    }

    private static int statRow(Graphics2D g, int x, int y, int w, String iconName, String label,
                               String value, int current, int max, Color color) {
        BufferedImage icon = Assets.get("ui", iconName);
        int labelX = x;
        if (icon != null) {
            g.drawImage(icon, x, y - 12, 14, 14, null);
            labelX = x + 19;
        }
        g.setFont(Theme.body(12));
        g.setColor(Theme.MUTED_SLATE);
        g.drawString(label, labelX, y);

        g.setFont(Theme.bodyBold(12));
        g.setColor(Theme.SNOW_WHITE);
        int vw = g.getFontMetrics().stringWidth(value);
        g.drawString(value, x + w - vw, y);

        int barY = y + 6;
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 160));
        g.fillRoundRect(x, barY, w, 5, 4, 4);
        int fill = (int) (w * Math.min(1.0, current / (double) max));
        g.setColor(color);
        g.fillRoundRect(x, barY, fill, 5, 4, 4);
        return y + 28;
    }

    private static int bombSelector(Graphics2D g, int x, int y, int w,
                                    WorldSnapshot.PlayerView p) {
        g.setFont(Theme.body(12));
        g.setColor(Theme.MUTED_SLATE);
        g.drawString("Bomb aktif", x, y);
        y += 10;

        BombType[] types = BombType.values();
        int bw = (w - 12) / 3;
        for (int i = 0; i < types.length; i++) {
            BombType t = types[i];
            boolean selected = p.selectedBomb() == t;
            boolean locked = (t == BombType.REMOTE) && !p.remoteUnlocked();
            int bx = x + i * (bw + 6);

            Color base = locked ? Theme.alpha(Theme.MUTED_SLATE, 50)
                       : selected ? Theme.AURORA_LAVENDER
                       : Theme.alpha(Theme.POLAR_MIDNIGHT, 150);
            g.setColor(base);
            g.fillRoundRect(bx, y, bw, 26, 8, 8);

            if (selected) {
                g.setColor(Theme.SNOW_WHITE);
                g.setStroke(new BasicStroke(1.6f));
                g.drawRoundRect(bx, y, bw, 26, 8, 8);
            }

            g.setFont(Theme.bodyBold(11));
            g.setColor(locked ? Theme.alpha(Theme.MUTED_SLATE, 150)
                              : selected ? Theme.POLAR_MIDNIGHT : Theme.FROZEN_MIST);
            String label = switch (t) {
                case NORMAL -> "NORMAL";
                case PUMPED -> "PUMPED";
                case REMOTE -> locked ? "LOCK" : "REMOTE";
            };
            Sprites.drawCentered(g, label, bx + bw / 2, y + 17);
        }
        return y + 40;
    }

    private static int tag(Graphics2D g, int x, int y, String text, Color color) {
        g.setFont(Theme.bodyBold(11));
        int w = g.getFontMetrics().stringWidth(text) + 18;
        g.setColor(Theme.alpha(color, 45));
        g.fillRoundRect(x, y - 12, w, 20, 10, 10);
        g.setColor(color);
        g.drawString(text, x + 9, y + 2);
        return y + 26;
    }

    private static int keyValue(Graphics2D g, int x, int y, int w, String k, String v) {
        g.setFont(Theme.body(12));
        g.setColor(Theme.MUTED_SLATE);
        g.drawString(k, x, y);
        g.setFont(Theme.bodyBold(12));
        g.setColor(Theme.SNOW_WHITE);
        int vw = g.getFontMetrics().stringWidth(v);
        g.drawString(v, x + w - vw, y);
        return y + 20;
    }

    private static void bossBlock(Graphics2D g, int x, int y, int w,
                                  WorldSnapshot.BossView b, double t) {
        y = bossHeading(g, "MANTIS", "FASE " + b.phase(), x, y, w);

        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 170));
        g.fillRoundRect(x, y - 10, w, 12, 6, 6);
        int fill = (int) (w * (b.health() / (double) b.maxHealth()));
        g.setColor(b.vulnerable() ? Theme.AURORA_LAVENDER : Theme.ARCTIC_CYAN);
        g.fillRoundRect(x, y - 10, fill, 12, 6, 6);
        g.setFont(Theme.bodyBold(11));
        g.setColor(Theme.POLAR_MIDNIGHT);
        Sprites.drawCentered(g, b.health() + " / " + b.maxHealth(), x + w / 2, y);
        y += 20;

        String stateText;
        Color stateColor;
        if (b.warning()) {
            stateText = "BERSIAP: " + b.attackName();
            stateColor = Theme.EMBER_GLOW;
        } else if (b.vulnerable()) {
            stateText = "RENTAN, SERANG SEKARANG";
            stateColor = Theme.AURORA_LAVENDER;
        } else {
            stateText = String.format("COOLDOWN %.1f detik", Math.max(0, b.cooldownRemaining()));
            stateColor = Theme.MUTED_SLATE;
        }

        if (b.vulnerable()) {
            double pulse = 0.5 + 0.5 * Math.sin(t * 8);
            g.setColor(Theme.alpha(Theme.AURORA_LAVENDER, (int) (40 + 60 * pulse)));
            g.fillRoundRect(x - 4, y - 14, w + 8, 24, 10, 10);
        }
        g.setFont(Theme.bodyBold(12));
        g.setColor(stateColor);
        g.drawString(stateText, x, y);
    }

    private static void footer(Graphics2D g, WorldSnapshot s, int x, int y, int w) {
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 70));
        g.setStroke(new BasicStroke(1f));
        g.drawLine(x, y, x + w, y);

        g.setFont(Theme.body(12));
        g.setColor(Theme.MUTED_SLATE);
        g.drawString("SKOR", x, y + 22);
        g.drawString("WAKTU", x + w / 2 + 10, y + 22);

        BufferedImage star = Assets.get("ui", "ui_star");
        BufferedImage clock = Assets.get("ui", "ui_clock");
        int iconY = y + 32;
        if (star != null) g.drawImage(star, x, iconY, 18, 18, null);
        if (clock != null) g.drawImage(clock, x + w / 2 + 10, iconY, 18, 18, null);
        int numX = (star != null) ? x + 24 : x;
        int numX2 = (clock != null) ? x + w / 2 + 10 + 24 : x + w / 2 + 10;

        g.setFont(Theme.display(26));
        g.setColor(Theme.SNOW_WHITE);
        g.drawString(String.valueOf(s.score()), numX, y + 50);

        int secs = Math.max(0, s.timerSeconds());
        g.setColor(secs <= 30 ? Theme.EMBER_GLOW : Theme.SNOW_WHITE);
        g.drawString(String.format("%d:%02d", secs / 60, secs % 60), numX2, y + 50);

        // Tombol pintasan sebagai chip bergaya game, bukan teks dipisah titik.
        int ky = y + 66;
        int kx = x;
        kx = shortcutKey(g, kx, ky, "P", "Jeda");
        kx += 10;
        kx = shortcutKey(g, kx, ky, "R", "Restart");
        kx += 10;
        shortcutKey(g, kx, ky, "ESC", "Menu");
    }

    private static int shortcutKey(Graphics2D g, int x, int y, String key, String label) {
        g.setFont(Theme.bodyBold(10));
        int kw = Math.max(22, g.getFontMetrics().stringWidth(key) + 12);
        int kh = 18;
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 190));
        g.fillRoundRect(x, y - kh + 4, kw, kh, 6, 6);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 110));
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(x, y - kh + 4, kw, kh, 6, 6);
        g.setColor(Theme.SNOW_WHITE);
        g.drawString(key, x + (kw - g.getFontMetrics().stringWidth(key)) / 2, y - 3);

        g.setFont(Theme.body(10));
        g.setColor(Theme.alpha(Theme.MUTED_SLATE, 210));
        int lx = x + kw + 5;
        g.drawString(label, lx, y);
        return lx + g.getFontMetrics().stringWidth(label);
    }
}
