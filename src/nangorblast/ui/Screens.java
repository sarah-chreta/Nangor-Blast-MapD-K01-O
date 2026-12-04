package nangorblast.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.FontMetrics;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import nangorblast.core.Direction;
import nangorblast.core.GameState;
import nangorblast.core.WorldSnapshot;

/** Layar menu, cara bermain, jeda, menang, dan kalah. */
final class Screens {

    static final String[] MENU_ITEMS = { "START GAME", "HOW TO PLAY", "EXIT" };

    private Screens() { }

    // Menu utama

    static void drawMenu(Graphics2D g, int w, int h, int index, double t, String error) {
        menuBackdrop(g, w, h, t);
        menuMascots(g, w, h, t);

        int cx = w / 2;
        int titleY = (int) (h * 0.33);

        // Cahaya lembut di belakang judul, memberi kesan aurora menerpa teks.
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx, titleY - 24f), Math.max(w, h) * 0.38f,
                new float[] { 0f, 1f },
                new Color[] { Theme.alpha(Theme.ARCTIC_CYAN, 52),
                              Theme.alpha(Theme.ARCTIC_CYAN, 0) }));
        g.fillRect(0, 0, w, h);

        // Judul: beberapa lapis bayangan tipis, lalu isi bergradasi.
        g.setFont(Theme.display(76));
        for (int i = 7; i >= 1; i--) {
            g.setColor(Theme.alpha(Theme.ICE_DEEP, 14));
            Sprites.drawCentered(g, "NANGOR BLAST", cx, titleY + i);
        }
        g.setPaint(new GradientPaint(0, titleY - 54, Theme.SNOW_WHITE,
                                     0, titleY + 8,
                                     Theme.mix(Theme.ARCTIC_CYAN, Theme.FROZEN_MIST, 0.45)));
        Sprites.drawCentered(g, "NANGOR BLAST", cx, titleY);

        // Subjudul diapit garis tipis.
        g.setFont(Theme.display(19));
        g.setColor(Theme.ARCTIC_CYAN);
        String sub = "W H I T E   G L A C I E R";
        int subW = g.getFontMetrics().stringWidth(sub);
        Sprites.drawCentered(g, sub, cx, titleY + 32);
        g.setStroke(new BasicStroke(1f));
        for (int dir = -1; dir <= 1; dir += 2) {
            int x0 = cx + dir * (subW / 2 + 18);
            int x1 = cx + dir * (subW / 2 + 86);
            g.setPaint(new GradientPaint(x0, 0, Theme.alpha(Theme.ARCTIC_CYAN, 170),
                                         x1, 0, Theme.alpha(Theme.ARCTIC_CYAN, 0)));
            g.drawLine(x0, titleY + 26, x1, titleY + 26);
        }

        badgeRow(g, cx, titleY + 46, t);

        g.setFont(Theme.body(12));
        g.setColor(Theme.alpha(Theme.MUTED_SLATE, 200));
        Sprites.drawCentered(g, "Hati-hati, esnya licin", cx, titleY + 104);

        // --- Tombol menu --------------------------------------------
        int bw = 322, bh = 48;
        int firstY = (int) (h * 0.515);

        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(cx, firstY + 86f), bw * 1.05f,
                new float[] { 0f, 1f },
                new Color[] { Theme.alpha(Theme.POLAR_MIDNIGHT, 180),
                              Theme.alpha(Theme.POLAR_MIDNIGHT, 0) }));
        g.fillRect(0, firstY - 80, w, 300);

        for (int i = 0; i < MENU_ITEMS.length; i++) {
            boolean selected = (i == index);
            int by = firstY + i * 62;
            int bx = cx - bw / 2;

            if (selected) {
                double pulse = 0.5 + 0.5 * Math.sin(t * 4.2);

                // Halo di belakang tombol terpilih.
                g.setPaint(new RadialGradientPaint(
                        new Point2D.Float(cx, by + bh / 2f), bw * 0.72f,
                        new float[] { 0f, 1f },
                        new Color[] { Theme.alpha(Theme.ARCTIC_CYAN, (int) (34 + 26 * pulse)),
                                      Theme.alpha(Theme.ARCTIC_CYAN, 0) }));
                g.fillRect(bx - bw / 2, by - 26, bw * 2, bh + 52);

                BufferedImage btn = Assets.get("menu", "button_bg");
                if (btn != null) {
                    // Bentuk tombol asli dari Figma sudah membawa border
                    // cyan-nya sendiri untuk status terpilih.
                    g.drawImage(btn, bx, by, bw, bh, null);
                } else {
                    g.setPaint(new GradientPaint(bx, by, Theme.alpha(Theme.NAVY_LIGHT, 235),
                                                 bx + bw, by + bh, Theme.alpha(Theme.ICE_DEEP, 150)));
                    g.fillRoundRect(bx, by, bw, bh, 14, 14);
                }

                g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, (int) (190 + 60 * pulse)));
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(bx, by, bw, bh, 14, 14);

                // Sorotan tipis di tepi atas, seperti pantulan es.
                g.setPaint(new GradientPaint(bx, by, Theme.alpha(Theme.SNOW_WHITE, 120),
                                             bx + bw, by, Theme.alpha(Theme.SNOW_WHITE, 0)));
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(bx + 12, by + 2, bx + bw - 12, by + 2);

                chevron(g, bx - 26, by + bh / 2, 9, Theme.ARCTIC_CYAN);
                chevron(g, cx + bw / 2 + 17, by + bh / 2, 9,
                        Theme.alpha(Theme.ARCTIC_CYAN, 110));
            } else {
                g.setPaint(new GradientPaint(bx, by, Theme.alpha(Theme.GLACIER_NAVY, 120),
                                             bx, by + bh, Theme.alpha(Theme.NAVY_DEEP, 120)));
                g.fillRoundRect(bx, by, bw, bh, 14, 14);
                g.setColor(Theme.alpha(Theme.MUTED_SLATE, 60));
                g.setStroke(new BasicStroke(1f));
                g.drawRoundRect(bx, by, bw, bh, 14, 14);
            }

            g.setFont(Theme.display(23));
            if (selected) {
                g.setPaint(new GradientPaint(0, by + 10, Theme.SNOW_WHITE,
                                             0, by + bh - 8, Theme.FROZEN_MIST));
            } else {
                g.setPaint(Theme.alpha(Theme.MUTED_SLATE, 205));
            }
            Sprites.drawCentered(g, MENU_ITEMS[i], cx, by + bh / 2 + 8);
        }

        g.setFont(Theme.body(12));
        g.setColor(Theme.alpha(Theme.MUTED_SLATE, 190));
        Sprites.drawCentered(g, "W / S atau panah untuk memilih  ·  ENTER untuk pilih",
                             cx, h - 56);

        if (error != null) {
            g.setFont(Theme.bodyBold(13));
            g.setColor(Theme.EMBER_GLOW);
            Sprites.drawCentered(g, error, cx, h - 30);
        } else {
            g.setFont(Theme.body(11));
            g.setColor(Theme.alpha(Theme.MUTED_SLATE, 130));
            Sprites.drawCentered(g, "IF2010 Pemrograman Berorientasi Objek 2026", cx, h - 30);
        }
    }

    /**
     * Deeper dan dua musuh kecil berdiri diam di sudut layar menu,
     */
    private static void menuMascots(Graphics2D g, int w, int h, double t) {
        if (Assets.get("player", "player_down_idle0") != null) {
            int ps = 96;
            Sprites.player(g, w * 0.085, h - ps - 18, ps, Direction.DOWN, false, false, t);
        }
        if (Assets.get("enemy", "enemy_hatchling_walk0") != null) {
            int es = 68;
            Sprites.hatchling(g, w * 0.86, h - es - 46, es, t);
        }
        if (Assets.get("enemy", "enemy_frostling_walk0") != null) {
            int es = 56;
            Sprites.normalEnemy(g, w * 0.935, h - es - 14, es, false, t);
        }
    }

    /**
     * Dua lencana kapsul berdampingan: "MAP D" dengan ikon gunung kecil,
     * dan "BOSS: MANTIS" dengan sosok Mantis mini yang ikut bernapas.
     */
    private static void badgeRow(Graphics2D g, int cx, int y, double t) {
        g.setFont(Theme.bodyBold(13));
        FontMetrics fm = g.getFontMetrics();
        String mapLabel = "MAP D";
        String bossLabel = "BOSS: MANTIS";

        int padH = 16, iconW = 22, iconGap = 9, pillH = 36, gapBetween = 14;
        int mapPillW = padH * 2 + iconW + iconGap + fm.stringWidth(mapLabel);
        int bossPillW = padH * 2 + iconW + iconGap + fm.stringWidth(bossLabel);
        int totalW = mapPillW + gapBetween + bossPillW;

        int mapX = cx - totalW / 2;
        int bossX = mapX + mapPillW + gapBetween;

        // Lencana peta
        badgePill(g, mapX, y, mapPillW, pillH, Theme.ARCTIC_CYAN);
        mountainIcon(g, mapX + padH + iconW / 2, y + pillH / 2, iconW, Theme.ARCTIC_CYAN);
        g.setFont(Theme.bodyBold(13));
        g.setColor(Theme.SNOW_WHITE);
        g.drawString(mapLabel, mapX + padH + iconW + iconGap, y + pillH / 2 + 5);

        // Lencana boss, dengan Mantis mini yang berdenyut
        double pulse = 0.5 + 0.5 * Math.sin(t * 2.4);
        badgePill(g, bossX, y, bossPillW, pillH, Theme.EMBER_GLOW);
        Sprites.mantis(g, bossX + padH, y + (pillH - iconW) / 2.0, iconW,
                       Direction.DOWN, pulse > 0.72, 1, t);
        g.setColor(Theme.SNOW_WHITE);
        g.drawString(bossLabel, bossX + padH + iconW + iconGap, y + pillH / 2 + 5);
    }

    private static void badgePill(Graphics2D g, int x, int y, int w, int h, Color accent) {
        g.setPaint(new GradientPaint(x, y, Theme.alpha(Theme.NAVY_LIGHT, 225),
                                     x, y + h, Theme.alpha(Theme.NAVY_DEEP, 225)));
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(Theme.alpha(accent, 150));
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(x, y, w, h, h, h);
    }

    private static void mountainIcon(Graphics2D g, int cx, int cy, int size, Color color) {
        double s = size;
        Path2D.Double path = new Path2D.Double();
        path.moveTo(cx - s / 2, cy + s / 3.2);
        path.lineTo(cx - s / 5, cy - s / 2.6);
        path.lineTo(cx + s / 18, cy - s / 10);
        path.lineTo(cx + s / 3.4, cy - s / 3.1);
        path.lineTo(cx + s / 2, cy + s / 3.2);
        path.closePath();
        g.setColor(Theme.alpha(color, 235));
        g.fill(path);
        g.setColor(Theme.alpha(Theme.SNOW_WHITE, 200));
        g.fillOval((int) (cx + s / 3.4 - s / 10), (int) (cy - s / 3.1), (int) (s / 5), (int) (s / 5));
    }

    private enum MissionIcon { ENEMY, MANTIS, EXIT, CLOCK }

    private static int missionChip(Graphics2D g, int x, int y, MissionIcon icon, String label) {
        return missionChip(g, x, y, icon, label, 0);
    }

    private static int missionChip(Graphics2D g, int x, int y, MissionIcon icon, String label, double t) {
        g.setFont(Theme.bodyBold(11));
        FontMetrics fm = g.getFontMetrics();
        int iconS = 20, padH = 10, iconGap = 7, chipH = 28;
        int chipW = padH * 2 + iconS + iconGap + fm.stringWidth(label);

        g.setPaint(new GradientPaint(x, y, Theme.alpha(Theme.NAVY_LIGHT, 230),
                                     x, y + chipH, Theme.alpha(Theme.NAVY_DEEP, 230)));
        g.fillRoundRect(x, y, chipW, chipH, chipH, chipH);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 100));
        g.setStroke(new BasicStroke(1.1f));
        g.drawRoundRect(x, y, chipW, chipH, chipH, chipH);

        int iconCx = x + padH + iconS / 2;
        int iconCy = y + chipH / 2;
        switch (icon) {
            case ENEMY -> Sprites.normalEnemy(g, iconCx - iconS / 2.0, iconCy - iconS / 2.0, iconS, false, t);
            case MANTIS -> Sprites.mantis(g, iconCx - iconS / 2.0, iconCy - iconS / 2.0, iconS,
                                          nangorblast.core.Direction.DOWN,
                                          Math.sin(t * 2.4) > 0.6, 1, t);
            case EXIT -> Sprites.exit(g, iconCx - iconS / 2, iconCy - iconS / 2, iconS, true, 0.8);
            case CLOCK -> clockIcon(g, iconCx, iconCy, iconS);
        }

        g.setFont(Theme.bodyBold(11));
        g.setColor(Theme.FROZEN_MIST);
        g.drawString(label, x + padH + iconS + iconGap, y + chipH / 2 + 4);
        return x + chipW;
    }

    /** Panah kecil penghubung antar-chip misi, menandakan urutan. */
    private static int missionArrow(Graphics2D g, int x, int y) {
        int gap = 14;
        int cy = y + 14;
        chevron(g, x + gap / 2 + 2, cy, 7, Theme.alpha(Theme.MUTED_SLATE, 190));
        return x + gap + 6;
    }

    /** Jam kecil bersegmen, ikon untuk batas waktu. */
    private static void clockIcon(Graphics2D g, int cx, int cy, int size) {
        int r = size / 2 - 1;
        g.setColor(Theme.alpha(Theme.EMBER_GLOW, 230));
        g.setStroke(new BasicStroke(1.8f));
        g.drawOval(cx - r, cy - r, r * 2, r * 2);
        g.drawLine(cx, cy, cx, cy - (int) (r * 0.62));
        g.drawLine(cx, cy, cx + (int) (r * 0.45), cy + (int) (r * 0.1));
    }

    private static void missionBadgeIcon(Graphics2D g, int x, int y, int size) {
        g.setPaint(new GradientPaint(x, y, Theme.ARCTIC_CYAN,
                                     x, y + size, Theme.mix(Theme.ARCTIC_CYAN, Theme.NAVY_DEEP, 0.4)));
        g.fillRoundRect(x, y, size, size, 10, 10);
        g.setColor(Theme.alpha(Theme.SNOW_WHITE, 220));
        g.setStroke(new BasicStroke(1.6f));
        int m = size / 4;
        g.drawLine(x + m, y + size - m, x + size / 2, y + m);
        g.drawLine(x + size / 2, y + m, x + size - m, y + size - m);
        g.drawLine(x + size / 2 - 3, y + size / 2 + 2, x + size / 2 + 3, y + size / 2 + 2);
    }

    private static void chevron(Graphics2D g, int cx, int cy, int size, Color color) {
        Path2D.Double tri = new Path2D.Double();
        tri.moveTo(cx - size * 0.45, cy - size * 0.62);
        tri.lineTo(cx + size * 0.55, cy);
        tri.lineTo(cx - size * 0.45, cy + size * 0.62);
        tri.closePath();
        g.setColor(color);
        g.fill(tri);
    }

    // Latar How to Play

    static void howToPlayBackdrop(Graphics2D g, int w, int h, double t) {
        menuBackdrop(g, w, h, t);
        driftingCreatures(g, w, h, t);
    }

    private static void driftingCreatures(Graphics2D g, int w, int h, double t) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.34f));

        drift(g, w, h, t, 0.0,  0.045, 52, true,  false);
        drift(g, w, h, t, 3.1,  0.030, 70, false, true);
        drift(g, w, h, t, 1.7,  0.062, 36, true,  true);
        drift(g, w, h, t, 5.4,  0.022, 88, false, false);
        drift(g, w, h, t, 2.4,  0.050, 44, true,  false);

        g.setComposite(old);
    }

    /**
     * Satu makhluk melayang: posisi horizontalnya berulang dari tepi ke tepi
     */
    private static void drift(Graphics2D g, int w, int h, double t, double seed,
                              double speed, int size, boolean hatchling,
                              boolean reverse) {
        double laneT = (seed * 37) % 1.0;
        double laneY = h * (0.08 + 0.58 * laneT);

        double cycle = ((t * speed + seed) % 1.0 + 1.0) % 1.0;
        double progress = reverse ? 1.0 - cycle : cycle;
        double x = -size + progress * (w + size * 2);
        double y = laneY + Math.sin(t * 1.1 + seed * 6.0) * (size * 0.3);

        if (hatchling) {
            Sprites.hatchling(g, x, y, size, t * 1.4 + seed * 9);
        } else {
            Sprites.normalEnemy(g, x, y, size, false, t * 1.2 + seed * 9);
        }
    }

    private static void menuBackdrop(Graphics2D g, int w, int h, double t) {
        BufferedImage bg = Assets.get("menu", "bg_glacier_night");
        if (bg != null) {
    
            g.drawImage(bg, 0, 0, w, h, null);
            snowfall(g, w, h, t);
            vignette(g, w, h);
            return;
        }
        menuBackdropVector(g, w, h, t);
    }

    private static void menuBackdropVector(Graphics2D g, int w, int h, double t) {
        int horizon = (int) (h * 0.80);

        g.setPaint(new LinearGradientPaint(
                new Point2D.Float(0, 0), new Point2D.Float(0, horizon),
                new float[] { 0f, 0.55f, 1f },
                new Color[] { new Color(0x0A, 0x12, 0x1E),
                              Theme.POLAR_MIDNIGHT,
                              Theme.mix(Theme.NAVY_DEEP, Theme.GLACIER_NAVY, 0.55) }));
        g.fillRect(0, 0, w, horizon + 2);

        g.setPaint(new GradientPaint(0, horizon, Theme.mix(Theme.NAVY_DEEP, Theme.GLACIER_NAVY, 0.5),
                                     0, h, new Color(0x0C, 0x16, 0x24)));
        g.fillRect(0, horizon, w, h - horizon);

        stars(g, w, horizon, t);
        aurora(g, w, horizon, t);
        peaks(g, w, h, horizon, t);
        snowfall(g, w, h, t);
        vignette(g, w, h);
    }

    private static void stars(Graphics2D g, int w, int horizon, double t) {
        for (int i = 0; i < 90; i++) {
            double sx = (i * 173.3) % w;
            double sy = (i * 91.7) % (horizon * 0.86);
            double fade = 1.0 - sy / (horizon * 0.95);
            double twinkle = 0.55 + 0.45 * Math.sin(t * 1.8 + i * 0.9);
            int a = (int) (170 * fade * twinkle);
            if (a <= 4) continue;
            g.setColor(Theme.alpha(i % 7 == 0 ? Theme.AURORA_LAVENDER : Theme.SNOW_WHITE, a));
            int r = (i % 11 == 0) ? 2 : 1;
            g.fillOval((int) sx, (int) sy, r, r);
        }
    }

    private static void aurora(Graphics2D g, int w, int horizon, double t) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));

        Color[] tints = { Theme.AURORA_LAVENDER, Theme.ARCTIC_CYAN,
                          Theme.mix(Theme.ARCTIC_CYAN, Theme.AURORA_LAVENDER, 0.5) };

        for (int band = 0; band < 3; band++) {
            double phase = t * 0.22 + band * 2.1;
            double baseY = horizon * (0.115 + 0.085 * band);
            double amp = 26 + 10 * band;
            double thick = 54 - 10 * band;

            Path2D.Double ribbon = new Path2D.Double();
            boolean first = true;
            for (int x = -20; x <= w + 20; x += 10) {
                double y = baseY + Math.sin(x * 0.0062 + phase) * amp
                                 + Math.sin(x * 0.0135 + phase * 1.7) * amp * 0.35;
                if (first) { ribbon.moveTo(x, y); first = false; }
                else ribbon.lineTo(x, y);
            }
            for (int x = w + 20; x >= -20; x -= 10) {
                double y = baseY + Math.sin(x * 0.0062 + phase) * amp
                                 + Math.sin(x * 0.0135 + phase * 1.7) * amp * 0.35;
                ribbon.lineTo(x, y + thick);
            }
            ribbon.closePath();

            Color tint = tints[band];
            g.setPaint(new LinearGradientPaint(
                    new Point2D.Float(0, (float) baseY),
                    new Point2D.Float(0, (float) (baseY + thick)),
                    new float[] { 0f, 0.4f, 1f },
                    new Color[] { Theme.alpha(tint, 0),
                                  Theme.alpha(tint, 118 - band * 22),
                                  Theme.alpha(tint, 0) }));
            g.fill(ribbon);

            g.setStroke(new BasicStroke(3.4f));
            for (int x = -10; x < w + 10; x += 17) {
                double y = baseY + Math.sin(x * 0.0062 + phase) * amp
                                 + Math.sin(x * 0.0135 + phase * 1.7) * amp * 0.35;
                double envelope = 0.5 + 0.5 * Math.sin(x * 0.0041 + phase * 0.8);
                double len = thick * (0.35 + 0.9 * envelope)
                           * (0.7 + 0.3 * Math.sin(x * 0.033 + phase * 2.1));
                if (len < 10) continue;
                g.setPaint(new GradientPaint(x, (float) y, Theme.alpha(tint, (int) (30 * envelope)),
                                             x, (float) (y + len), Theme.alpha(tint, 0)));
                g.drawLine(x, (int) y, x, (int) (y + len));
            }
        }
        g.setComposite(old);
    }

    private static void peaks(Graphics2D g, int w, int h, int horizon, double t) {
        g.setPaint(new GradientPaint(0, horizon - 70, Theme.alpha(Theme.ARCTIC_CYAN, 0),
                                     0, horizon + 10, Theme.alpha(Theme.ARCTIC_CYAN, 34)));
        g.fillRect(0, horizon - 70, w, 80);

        Color[][] ramps = {
            { Theme.mix(Theme.GLACIER_NAVY, Theme.ICE_DEEP, 0.32), Theme.alpha(Theme.NAVY_DEEP, 255) },
            { Theme.mix(Theme.NAVY_LIGHT,   Theme.ICE_DEEP, 0.40), Theme.alpha(Theme.NAVY_DEEP, 255) },
            { Theme.mix(Theme.ICE_DEEP,     Theme.FROZEN_MIST, 0.22), Theme.GLACIER_NAVY }
        };
        int[] heights = { 150, 108, 70 };
        int[] widths  = { 272, 198, 138 };
        int[] drops   = { 4, 30, 56 };

        for (int layer = 0; layer < ramps.length; layer++) {
            int base = horizon + drops[layer];
            Path2D.Double path = new Path2D.Double();
            path.moveTo(-60, h);
            int x = -60;
            int i = 0;
            while (x < w + 100) {
                double peakY = base - heights[layer] + Math.sin(i * 1.7 + layer * 2.3) * 28;
                path.lineTo(x + widths[layer] / 2.0, peakY);
                path.lineTo(x + widths[layer], base);
                x += widths[layer];
                i++;
            }
            path.lineTo(w + 100, h);
            path.closePath();

            g.setPaint(new GradientPaint(0, base - heights[layer], ramps[layer][0],
                                         0, base + 40, ramps[layer][1]));
            g.fill(path);

            g.setColor(Theme.alpha(Theme.FROZEN_MIST, 46 - layer * 12));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(path);
        }
    }

    private static void snowfall(Graphics2D g, int w, int h, double t) {
        for (int i = 0; i < 58; i++) {
            double drift = Math.sin(t * 0.7 + i) * 14;
            double sx = ((i * 137.5) % w) + drift;
            double sy = ((i * 61.3) + t * (16 + (i % 5) * 10)) % h;
            g.setColor(Theme.alpha(Theme.SNOW_WHITE, 26 + (i % 4) * 20));
            int r = 1 + (i % 3);
            g.fillOval((int) sx, (int) sy, r, r);
        }
    }

    private static void vignette(Graphics2D g, int w, int h) {
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(w / 2f, h / 2f), Math.max(w, h) * 0.72f,
                new float[] { 0.45f, 1f },
                new Color[] { new Color(0, 0, 0, 0), new Color(0, 0, 0, 120) }));
        g.fillRect(0, 0, w, h);
    }

    // How to Play

    static void drawHowToPlay(Graphics2D g, int w, int h, double t) {
        int x = 70, y = 64;
        int panelW = w - 140;

        g.setColor(Theme.alpha(Theme.GLACIER_NAVY, 220));
        g.fillRoundRect(x, y, panelW, h - 128, 18, 18);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 90));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(x, y, panelW, h - 128, 18, 18);

        // Judul dengan lencana kecil di sampingnya
        int titleIconS = 30;
        missionBadgeIcon(g, x + 34, y + 20, titleIconS);
        g.setFont(Theme.display(28));
        g.setColor(Theme.SNOW_WHITE);
        g.drawString("CARA BERMAIN", x + 34 + titleIconS + 14, y + 44);

        g.setStroke(new BasicStroke(3f));
        g.setPaint(new GradientPaint(x + 34, 0, Theme.ARCTIC_CYAN,
                                     x + 190, 0, Theme.alpha(Theme.ARCTIC_CYAN, 0)));
        g.drawLine(x + 34, y + 56, x + 190, y + 56);

        // Target misi sebagai rentetan chip beraikon
        int chipY = y + 74;
        int cx2 = x + 34;
        cx2 = missionChip(g, cx2, chipY, MissionIcon.ENEMY, "5 NORMAL ENEMY");
        cx2 = missionArrow(g, cx2, chipY);
        cx2 = missionChip(g, cx2, chipY, MissionIcon.MANTIS, "BOSS MANTIS", t);
        cx2 = missionArrow(g, cx2, chipY);
        cx2 = missionChip(g, cx2, chipY, MissionIcon.EXIT, "PINTU KELUAR");
        cx2 = missionArrow(g, cx2, chipY);
        missionChip(g, cx2, chipY, MissionIcon.CLOCK, "< 300 DETIK");

        int colY = y + 148;
        int leftX = x + 34;
        int rightX = x + panelW / 2 + 12;

        heading(g, "KONTROL", leftX, colY);
        String[][] controls = {
                { "W A S D / Panah", "Bergerak" },
                { "SPASI", "Pasang bomb" },
                { "1 / 2 / 3", "Pilih Normal / Pumped / Remote" },
                { "Q", "Detonate Remote Bomb" },
                { "P", "Jeda permainan" },
                { "R", "Restart" },
                { "ESC", "Kembali ke menu" },
        };
        int ly = colY + 28;
        for (String[] row : controls) {
            key(g, leftX, ly, row[0]);
            g.setFont(Theme.body(12));
            g.setColor(Theme.FROZEN_MIST);
            g.drawString(row[1], leftX + 160, ly + 4);
            ly += 30;
        }

        heading(g, "MEKANISME WHITE GLACIER", rightX, colY);
        g.setFont(Theme.body(12));
        g.setColor(Theme.FROZEN_MIST);
        String[] notes = {
                "Tile es membuatmu terus meluncur ke arah",
                "gerak terakhir. Selama meluncur, arah tidak",
                "bisa diubah; kamu berhenti di lantai biasa",
                "atau tepat sebelum penghalang.",
                "",
                "Mantis punya 8 health dan 2 fase. Dia hanya",
                "bisa dilukai pada 4 detik pertama cooldown",
                "setelah Scythe Swipe atau Jump Slam.",
                "",
                "Pumped Bomb memberi 2 damage ke boss,",
                "Normal dan Remote memberi 1.",
                "",
                "Tile bertanda ! akan terkena serangan boss",
                "satu detik lagi. Menyingkir dari situ.",
        };
        int ry = colY + 28;
        for (String line : notes) {
            g.drawString(line, rightX, ry);
            ry += 19;
        }

        legendRow(g, leftX, colY + 28 + controls.length * 30 + 22);

        g.setFont(Theme.body(12));
        g.setColor(Theme.MUTED_SLATE);
        Sprites.drawCentered(g, "Tekan ESC atau ENTER untuk kembali ke menu", w / 2, h - 46);
    }

    private static void heading(Graphics2D g, String text, int x, int y) {
        g.setFont(Theme.display(15));
        g.setColor(Theme.ARCTIC_CYAN);
        g.drawString(text, x, y);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 70));
        g.drawLine(x, y + 7, x + 320, y + 7);
    }

    /**
     * Baris legenda tile/power-up di bawah daftar kontrol
     */
    private static void legendRow(Graphics2D g, int x, int y) {
        record LegendItem(String category, String name, String label) { }
        LegendItem[] items = {
                new LegendItem("tile", "tile_ice", "Ice"),
                new LegendItem("tile", "block_soft_0", "Blok"),
                new LegendItem("tile", "block_reinforced", "Reinforced"),
                new LegendItem("tile", "exit_closed", "Pintu"),
                new LegendItem("tile", "warning_overlay", "Bahaya"),
                new LegendItem("powerup", "pu_fire_up", "Power-up"),
        };
        boolean any = false;
        for (LegendItem it : items) {
            if (Assets.get(it.category(), it.name()) != null) { any = true; break; }
        }
        if (!any) {
            return;
        }

        heading(g, "LEGENDA", x, y);
        int iconS = 26, gap = 8, labelW = 62;
        int ix = x;
        int iconY = y + 16;
        for (LegendItem it : items) {
            BufferedImage img = Assets.get(it.category(), it.name());
            g.setColor(Theme.alpha(Theme.NAVY_LIGHT, 200));
            g.fillRoundRect(ix, iconY, iconS, iconS, 8, 8);
            g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 90));
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(ix, iconY, iconS, iconS, 8, 8);
            if (img != null) {
                g.drawImage(img, ix + 2, iconY + 2, iconS - 4, iconS - 4, null);
            }
            g.setFont(Theme.body(10));
            g.setColor(Theme.MUTED_SLATE);
            Sprites.drawCentered(g, it.label(), ix + iconS / 2, iconY + iconS + 13);
            ix += labelW + gap;
        }
    }

    private static void key(Graphics2D g, int x, int y, String label) {
        g.setFont(Theme.bodyBold(11));
        int w = Math.max(54, g.getFontMetrics().stringWidth(label) + 18);
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 190));
        g.fillRoundRect(x, y - 11, w, 24, 7, 7);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 120));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(x, y - 11, w, 24, 7, 7);
        g.setColor(Theme.SNOW_WHITE);
        g.drawString(label, x + 9, y + 5);
    }

    // Overlay jeda dan akhir permainan

    static void drawPauseOverlay(Graphics2D g, int w, int h, double t) {
        scrim(g, w, h, 170);

        int bw = 420, bh = 250;
        int bx = (w - bw) / 2, by = (h - bh) / 2;
        card(g, bx, by, bw, bh);
        drawPlayerPortrait(g, w / 2, by - 58, 92, "idle", t);

        g.setFont(Theme.display(38));
        g.setColor(Theme.SNOW_WHITE);
        Sprites.drawCentered(g, "DIJEDA", w / 2, by + 68);

        g.setFont(Theme.body(13));
        g.setColor(Theme.MUTED_SLATE);
        Sprites.drawCentered(g,
                "Seluruh proses berhenti: enemy, fuse bomb, dan timer.", w / 2, by + 96);

        String[][] opts = {
                { "P", "Lanjutkan permainan" },
                { "R", "Restart dari awal" },
                { "ESC", "Kembali ke menu utama" },
        };
        int oy = by + 134;
        for (String[] o : opts) {
            key(g, bx + 56, oy, o[0]);
            g.setFont(Theme.body(13));
            g.setColor(Theme.FROZEN_MIST);
            g.drawString(o[1], bx + 130, oy + 5);
            oy += 34;
        }
    }

    static void drawEndOverlay(Graphics2D g, int w, int h, WorldSnapshot s, double t) {
        boolean win = s.state() == GameState.WIN;
        scrim(g, w, h, 195);

        int bw = 500, bh = 300;
        int bx = (w - bw) / 2, by = (h - bh) / 2;
        card(g, bx, by, bw, bh);
        drawPlayerPortrait(g, w / 2, by - 76, 112, win ? "win" : "dead", t);

        Color accent = win ? Theme.ARCTIC_CYAN : Theme.EMBER_GLOW;
        g.setFont(Theme.display(46));
        g.setColor(accent);
        Sprites.drawCentered(g, win ? "MISI SELESAI" : "MISI GAGAL", w / 2, by + 78);

        g.setFont(Theme.body(13));
        g.setColor(Theme.MUTED_SLATE);
        Sprites.drawCentered(g, win
                ? "Deeper berhasil keluar dari White Glacier."
                : "Deeper kehabisan nyawa atau waktu di White Glacier.",
                w / 2, by + 106);

        g.setFont(Theme.body(13));
        g.setColor(Theme.MUTED_SLATE);
        Sprites.drawCentered(g, "SKOR AKHIR", w / 2, by + 150);
        g.setFont(Theme.display(54));
        g.setColor(Theme.SNOW_WHITE);
        Sprites.drawCentered(g, String.valueOf(s.score()), w / 2, by + 204);

        if (win) {
            g.setFont(Theme.body(12));
            g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 210));
            Sprites.drawCentered(g,
                    "Termasuk bonus nyawa tersisa dan sisa waktu", w / 2, by + 226);
        }

        endFooter(g, w, by + bh - 28);
    }

    private static void endFooter(Graphics2D g, int w, int y) {
        String[][] opts = { { "R", "Main lagi" }, { "ESC", "Ke menu" } };
        int gap = 24;

        int[] chipW = new int[opts.length];
        int[] labelW = new int[opts.length];
        int total = 0;
        for (int i = 0; i < opts.length; i++) {
            g.setFont(Theme.bodyBold(11));
            chipW[i] = g.getFontMetrics().stringWidth(opts[i][0]) + 16;
            g.setFont(Theme.body(13));
            labelW[i] = g.getFontMetrics().stringWidth(opts[i][1]);
            total += chipW[i] + 8 + labelW[i];
            if (i > 0) total += gap;
        }

        int x = w / 2 - total / 2;
        for (int i = 0; i < opts.length; i++) {
            g.setFont(Theme.bodyBold(11));
            g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 190));
            g.fillRoundRect(x, y - 15, chipW[i], 20, 7, 7);
            g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 120));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(x, y - 15, chipW[i], 20, 7, 7);
            g.setColor(Theme.SNOW_WHITE);
            Sprites.drawCentered(g, opts[i][0], x + chipW[i] / 2, y);
            x += chipW[i] + 8;

            g.setFont(Theme.body(13));
            g.setColor(Theme.FROZEN_MIST);
            g.drawString(opts[i][1], x, y + 5);
            x += labelW[i] + gap;
        }
    }

    private static void scrim(Graphics2D g, int w, int h, int alpha) {
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, alpha));
        g.fillRect(0, 0, w, h);
    }

    private static void card(Graphics2D g, int x, int y, int w, int h) {
        g.setPaint(new GradientPaint(x, y, Theme.GLACIER_NAVY, x, y + h, Theme.NAVY_DEEP));
        g.fillRoundRect(x, y, w, h, 20, 20);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 110));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(x, y, w, h, 20, 20);
    }

    /**
     * Potret Deeper kecil mengintip di atas kartu jeda / akhir permainan,
     */
    private static void drawPlayerPortrait(Graphics2D g, int cx, int topY, int s, String mood, double t) {
        int frame = (int) (t * 3);
        String name = switch (mood) {
            case "win" -> (frame % 2 == 0) ? "player_win0" : "player_win1";
            case "dead" -> switch (frame % 3) {
                case 0 -> "player_dead0";
                case 1 -> "player_dead1";
                default -> "player_dead2";
            };
            default -> (frame % 2 == 0) ? "player_down_idle0" : "player_down_idle1";
        };
        BufferedImage img = Assets.get("player", name);
        if (img == null) {
            img = Assets.get("player", "player_down_idle0");
        }
        if (img == null) {
            return;
        }
        int pw = s;
        int ph = (int) Math.round(s * (double) img.getHeight() / img.getWidth());
        g.drawImage(img, cx - pw / 2, topY, pw, ph, null);
    }
}
