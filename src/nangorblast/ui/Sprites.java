package nangorblast.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import nangorblast.core.Direction;
import nangorblast.entity.BombType;
import nangorblast.entity.PowerUpType;


final class Sprites {

    private Sprites() { }

    // Util gambar

    /** Gambar BufferedImage pas di kotak (x,y,s,s) */
    private static void drawTile(Graphics2D g, BufferedImage img, double x, double y, int s) {
        Object oldHint = g.getRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, (int) Math.round(x), (int) Math.round(y), s, s, null);
        if (oldHint != null) {
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    private static void drawTileAlpha(Graphics2D g, BufferedImage img, double x, double y, int s, double alpha) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                (float) Math.max(0, Math.min(1, alpha))));
        drawTile(g, img, x, y, s);
        g.setComposite(old);
    }

    private static boolean flickerAB(double t, double hz) {
        return ((int) (t * hz)) % 2 == 0;
    }

    private static int floorVariant(int x, int y) {
        int h = (x * 73856093) ^ (y * 19349663);
        return Math.floorMod(h, 4);
    }

    // Tile

    static void floor(Graphics2D g, int x, int y, int s) {
        String[] names = {"tile_floor_a", "tile_floor_b", "tile_floor_c", "tile_floor_d"};
        BufferedImage img = Assets.get("tile", names[floorVariant(x, y)]);
        if (img != null) {
            drawTile(g, img, x, y, s);
            return;
        }
        floorVector(g, x, y, s);
    }

    private static void floorVector(Graphics2D g, int x, int y, int s) {
        g.setColor(Theme.POLAR_MIDNIGHT);
        g.fillRect(x, y, s, s);
        g.setColor(Theme.alpha(Theme.MUTED_SLATE, 38));
        g.fillRect(x + s / 2 - 1, y + s / 2 - 1, 2, 2);
        g.setColor(Theme.alpha(Theme.GLACIER_NAVY, 70));
        g.drawRect(x, y, s - 1, s - 1);
    }

    static void indestructible(Graphics2D g, int x, int y, int s) {
        BufferedImage img = Assets.get("tile", "wall_inner");
        if (img != null) {
            drawTile(g, img, x, y, s);
            return;
        }
        indestructibleVector(g, x, y, s);
    }

    private static void indestructibleVector(Graphics2D g, int x, int y, int s) {
        g.setPaint(new GradientPaint(x, y, Theme.mix(Theme.NAVY_LIGHT, Theme.ARCTIC_CYAN, 0.30),
                                     x, y + s, Theme.GLACIER_NAVY));
        g.fillRect(x, y, s, s);
        g.setColor(Theme.alpha(Theme.SNOW_WHITE, 95));
        g.fillRect(x + 2, y + 2, s - 4, Math.max(2, s / 12));
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 120));
        g.fillRect(x + 2, y + s - 2 - Math.max(2, s / 12), s - 4, Math.max(2, s / 12));
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 85));
        g.setStroke(new BasicStroke(1.3f));
        g.drawLine(x + s / 4, y + s - 6, x + s / 2, y + s / 3);
        g.drawLine(x + s / 2, y + s / 3, x + s - s / 4, y + s - 6);
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 150));
        g.drawRect(x, y, s - 1, s - 1);
    }

    static void destructible(Graphics2D g, int x, int y, int s) {
        BufferedImage img = Assets.get("tile", "block_soft_0");
        if (img != null) {
            floor(g, x, y, s); // lantai di bawahnya
            drawTile(g, img, x, y, s);
            return;
        }
        destructibleVector(g, x, y, s);
    }

    private static void destructibleVector(Graphics2D g, int x, int y, int s) {
        g.setColor(Theme.POLAR_MIDNIGHT);
        g.fillRect(x, y, s, s);
        int m = Math.max(2, s / 14);
        g.setPaint(new GradientPaint(x, y, Theme.SNOW_WHITE,
                                     x, y + s, Theme.mix(Theme.FROZEN_MIST, Theme.ICE_DEEP, 0.55)));
        g.fillRoundRect(x + m, y + m, s - m * 2, s - m * 2, 5, 5);
        g.setColor(Theme.alpha(Theme.GLACIER_NAVY, 110));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(x + m, y + m, s - m * 2 - 1, s - m * 2 - 1, 5, 5);
        g.drawLine(x + m + 3, y + s / 2, x + s - m - 3, y + s / 2);
        g.drawLine(x + s / 2, y + m + 3, x + s / 2, y + s - m - 3);
        g.setColor(Theme.alpha(Theme.ICE_DEEP, 150));
        g.setStroke(new BasicStroke(1.2f));
        g.drawLine(x + s / 3, y + m + 4, x + s / 2 + 3, y + s / 2);
    }

    static void ice(Graphics2D g, int x, int y, int s, double shimmer) {
        BufferedImage img = Assets.get("tile", "tile_ice");
        if (img != null) {
            drawTile(g, img, x, y, s);
            // kilau berjalan tetap dipertahankan di atas gambar
            int off = (int) (((shimmer % 1.0) * (s * 2)) - s / 2);
            g.setColor(Theme.alpha(Theme.SNOW_WHITE, 70));
            g.setStroke(new BasicStroke(3f));
            g.drawLine(x + off, y + s, x + off + s / 2, y);
            return;
        }
        iceVector(g, x, y, s, shimmer);
    }

    private static void iceVector(Graphics2D g, int x, int y, int s, double shimmer) {
        g.setPaint(new GradientPaint(x, y, Theme.mix(Theme.ARCTIC_CYAN, Theme.POLAR_MIDNIGHT, 0.30),
                                     x, y + s, Theme.mix(Theme.ARCTIC_CYAN, Theme.POLAR_MIDNIGHT, 0.60)));
        g.fillRect(x, y, s, s);
        g.setColor(Theme.alpha(Theme.SNOW_WHITE, 55));
        g.setStroke(new BasicStroke(1.4f));
        for (int i = 1; i <= 3; i++) {
            int yy = y + s * i / 4;
            g.drawLine(x + 4, yy, x + s - 4, yy);
        }
        int off = (int) (((shimmer % 1.0) * (s * 2)) - s / 2);
        g.setColor(Theme.alpha(Theme.SNOW_WHITE, 70));
        g.setStroke(new BasicStroke(3f));
        g.drawLine(x + off, y + s, x + off + s / 2, y);
        g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 190));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRect(x, y, s - 1, s - 1);
    }

    static void exit(Graphics2D g, int x, int y, int s, boolean open, double pulse) {
        BufferedImage img = Assets.get("tile", open ? "exit_open" : "exit_closed");
        if (img != null) {
            floor(g, x, y, s);
            if (open) {
                g.setColor(Theme.alpha(Theme.AURORA_LAVENDER, (int) (50 + 50 * pulse)));
                g.fillRect(x, y, s, s);
            }
            drawTile(g, img, x, y, s);
            return;
        }
        exitVector(g, x, y, s, open, pulse);
    }

    private static void exitVector(Graphics2D g, int x, int y, int s, boolean open, double pulse) {
        g.setColor(Theme.POLAR_MIDNIGHT);
        g.fillRect(x, y, s, s);
        Color core = open ? Theme.AURORA_LAVENDER : Theme.MUTED_SLATE;
        if (open) {
            g.setColor(Theme.alpha(core, (int) (50 + 50 * pulse)));
            g.fillRect(x, y, s, s);
        }
        int m = Math.max(4, s / 5);
        int archW = s - m * 2;
        int archH = s - m - 3;
        g.setStroke(new BasicStroke(open ? 2.8f : 1.8f));
        g.setColor(Theme.alpha(core, open ? 235 : 130));
        g.drawArc(x + m, y + m, archW, archW, 0, 180);
        g.drawLine(x + m, y + m + archW / 2, x + m, y + archH);
        g.drawLine(x + s - m, y + m + archW / 2, x + s - m, y + archH);
        g.drawLine(x + m - 2, y + archH, x + s - m + 2, y + archH);
        if (open) {
            g.setColor(Theme.alpha(Theme.SNOW_WHITE, (int) (110 + 90 * pulse)));
            g.fillArc(x + m + 3, y + m + 3, archW - 6, archW - 6, 0, 180);
            g.fillRect(x + m + 3, y + m + archW / 2, archW - 6, archH - m - archW / 2);
        } else {
            g.setColor(Theme.alpha(Theme.MUTED_SLATE, 150));
            g.setStroke(new BasicStroke(2.4f));
            g.drawLine(x + m, y + archH - archW / 3, x + s - m, y + archH - archW / 3);
        }
    }

    // Entitas

    static void player(Graphics2D g, double px, double py, int s,
                       Direction dir, boolean invulnerable, boolean sliding,
                       double t) {
        int cx = (int) (px + s / 2.0);
        int cy = (int) (py + s / 2.0);

        if (sliding) {
            g.setColor(Theme.alpha(Theme.ARCTIC_CYAN, 90));
            g.fillOval(cx - s / 2, cy - s / 5, s, s / 2);
        }

        String dirName = switch (dir) {
            case UP -> "up";
            case DOWN -> "down";
            case LEFT -> "left";
            case RIGHT -> "right";
        };
        boolean frameA = flickerAB(t, 2.6);
        String spriteName = invulnerable
                ? (frameA ? "player_hurt0" : "player_hurt1")
                : "player_" + dirName + "_idle" + (frameA ? 0 : 1);
        BufferedImage img = Assets.get("player", spriteName);
        if (img == null) {
            img = Assets.get("player", "player_" + dirName + "_idle0");
        }
        if (img != null) {
            double alpha = (invulnerable && !frameA) ? 0.55 : 1.0;
            drawTileAlpha(g, img, px, py, s, alpha);
            return;
        }
        playerVector(g, px, py, s, dir, invulnerable, t);
    }

    private static void playerVector(Graphics2D g, double px, double py, int s,
                       Direction dir, boolean invulnerable, double t) {
        int cx = (int) (px + s / 2.0);
        int cy = (int) (py + s / 2.0);
        if (invulnerable && ((int) (t * 8) % 2 == 0)) {
            g.setColor(Theme.alpha(Theme.SNOW_WHITE, 70));
            g.fillOval(cx - s / 2 - 2, cy - s / 2 - 2, s + 4, s + 4);
        }
        int bodyW = (int) (s * 0.56);
        int bodyH = (int) (s * 0.60);
        g.setPaint(new GradientPaint(cx, cy - bodyH / 2, Theme.EMBER_GLOW,
                                     cx, cy + bodyH / 2, Theme.EMBER_DEEP));
        g.fill(new RoundRectangle2D.Double(cx - bodyW / 2.0, cy - bodyH / 2.0 + s * 0.08,
                                           bodyW, bodyH, 8, 8));
        int headR = (int) (s * 0.30);
        g.setColor(Theme.FROZEN_MIST);
        g.fill(new Ellipse2D.Double(cx - headR / 2.0, cy - s * 0.34, headR, headR));
        g.setColor(Theme.POLAR_MIDNIGHT);
        g.fill(new Ellipse2D.Double(cx - headR / 3.2, cy - s * 0.30, headR / 1.6, headR / 1.9));
        g.setColor(Theme.ARCTIC_CYAN);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int r = (int) (s * 0.40);
        g.drawLine(cx + dir.dCol() * r / 2, cy + dir.dRow() * r / 2,
                   cx + dir.dCol() * r, cy + dir.dRow() * r);
    }

    static void normalEnemy(Graphics2D g, double px, double py, int s,
                            boolean chasing, double t) {
        String spriteName;
        if (chasing) {
            spriteName = "enemy_frostling_chase";
        } else {
            int frame = ((int) (t * 4)) % 4;
            spriteName = "enemy_frostling_walk" + frame;
        }
        BufferedImage img = Assets.get("enemy", spriteName);
        if (img != null) {
            drawTile(g, img, px, py, s);
            return;
        }
        normalEnemyVector(g, px, py, s, chasing, t);
    }

    private static void normalEnemyVector(Graphics2D g, double px, double py, int s,
                            boolean chasing, double t) {
        int cx = (int) (px + s / 2.0);
        int cy = (int) (py + s / 2.0);
        Color base = chasing ? Theme.EMBER_GLOW : Theme.AURORA_LAVENDER;
        double bob = Math.sin(t * 5 + cx) * s * 0.04;
        if (chasing) {
            double pulse = 0.5 + 0.5 * Math.sin(t * 7);
            g.setColor(Theme.alpha(base, (int) (45 + 45 * pulse)));
            g.fillOval(cx - s / 2, cy - s / 2, s, s);
        }
        int w = (int) (s * 0.70);
        int h = (int) (s * 0.66);
        int top = (int) (cy - h / 2.0 + bob);
        Path2D.Double body = new Path2D.Double();
        body.moveTo(cx, top);
        body.curveTo(cx + w * 0.55, top + h * 0.18, cx + w * 0.50, top + h * 0.82, cx, top + h);
        body.curveTo(cx - w * 0.50, top + h * 0.82, cx - w * 0.55, top + h * 0.18, cx, top);
        body.closePath();
        g.setPaint(new GradientPaint(cx, top, Theme.mix(base, Theme.SNOW_WHITE, 0.30),
                                     cx, top + h, Theme.mix(base, Theme.POLAR_MIDNIGHT, 0.40)));
        g.fill(body);
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 160));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(body);
        g.setColor(Theme.mix(base, Theme.SNOW_WHITE, 0.45));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -1; i <= 1; i++) {
            int sx = cx + i * w / 4;
            g.drawLine(sx, top + h / 4, sx, top + h / 9);
        }
        int eyeR = Math.max(3, s / 11);
        g.setColor(Theme.SNOW_WHITE);
        g.fillOval(cx - w / 4 - eyeR / 2, top + (int) (h * 0.44), eyeR, eyeR);
        g.fillOval(cx + w / 4 - eyeR / 2, top + (int) (h * 0.44), eyeR, eyeR);
        g.setColor(Theme.POLAR_MIDNIGHT);
        int pr = Math.max(2, eyeR / 2);
        g.fillOval(cx - w / 4 - pr / 2, top + (int) (h * 0.47), pr, pr);
        g.fillOval(cx + w / 4 - pr / 2, top + (int) (h * 0.47), pr, pr);
    }

    static void hatchling(Graphics2D g, double px, double py, int s, double t) {
        String spriteName = "enemy_hatchling_walk" + (flickerAB(t, 4) ? 0 : 1);
        BufferedImage img = Assets.get("enemy", spriteName);
        if (img != null) {
            drawTile(g, img, px, py, s);
            return;
        }
        hatchlingVector(g, px, py, s, t);
    }

    private static void hatchlingVector(Graphics2D g, double px, double py, int s, double t) {
        int cx = (int) (px + s / 2.0);
        int cy = (int) (py + s / 2.0);
        int r = (int) (s * 0.40);
        double bob = Math.sin(t * 8 + cx) * s * 0.05;
        int top = (int) (cy - r / 2.0 + bob);
        g.setColor(Theme.alpha(Theme.AURORA_LAVENDER, 170));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -1; i <= 1; i += 2) {
            g.drawLine(cx + i * r / 3, top + r / 2, cx + i * (r / 2 + 3), top + r);
            g.drawLine(cx + i * r / 3, top + r / 3, cx + i * (r / 2 + 4), top + r / 5);
        }
        g.setPaint(new GradientPaint(cx, top, Theme.mix(Theme.AURORA_LAVENDER, Theme.SNOW_WHITE, 0.25),
                                     cx, top + r, Theme.mix(Theme.AURORA_LAVENDER, Theme.POLAR_MIDNIGHT, 0.45)));
        g.fillOval(cx - r / 2, top, r, r);
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 150));
        g.setStroke(new BasicStroke(1.2f));
        g.drawOval(cx - r / 2, top, r, r);
        g.setColor(Theme.EMBER_GLOW);
        int er = Math.max(2, s / 14);
        g.fillOval(cx - r / 5, top + r / 3, er, er);
        g.fillOval(cx + r / 8, top + r / 3, er, er);
    }

    static void mantis(Graphics2D g, double px, double py, int s,
                       Direction dir, boolean vulnerable, int phase, double t) {
        String spriteName = vulnerable ? "boss_mantis_dazed"
                           : "boss_mantis_idle" + (flickerAB(t, 2) ? 0 : 1);
        BufferedImage img = Assets.get("boss", spriteName);
        if (img != null) {
            if (vulnerable) {
                double pulse = 0.5 + 0.5 * Math.sin(t * 9);
                int cx = (int) (px + s / 2.0);
                int cy = (int) (py + s / 2.0);
                g.setColor(Theme.alpha(Theme.AURORA_LAVENDER, (int) (60 + 80 * pulse)));
                g.fillOval(cx - s, cy - s, s * 2, s * 2);
            }
            drawTile(g, img, px, py, s);
            if (phase >= 2) {
                g.setColor(Theme.EMBER_GLOW);
                g.setFont(Theme.display(Math.max(9, s / 5)));
                drawCentered(g, "II", (int) (px + s / 2.0), (int) (py + s * 0.95));
            }
            return;
        }
        mantisVector(g, px, py, s, dir, vulnerable, phase, t);
    }

    private static void mantisVector(Graphics2D g, double px, double py, int s,
                       Direction dir, boolean vulnerable, int phase, double t) {
        int cx = (int) (px + s / 2.0);
        int cy = (int) (py + s / 2.0);
        if (vulnerable) {
            double pulse = 0.5 + 0.5 * Math.sin(t * 9);
            g.setColor(Theme.alpha(Theme.AURORA_LAVENDER, (int) (60 + 80 * pulse)));
            g.fillOval(cx - s, cy - s, s * 2, s * 2);
            g.setColor(Theme.alpha(Theme.SNOW_WHITE, (int) (50 + 70 * pulse)));
            g.setStroke(new BasicStroke(2.5f));
            g.drawOval(cx - s / 2 - 4, cy - s / 2 - 4, s + 8, s + 8);
        }
        Color shell = phase >= 2 ? Theme.mix(Theme.ARCTIC_CYAN, Theme.EMBER_GLOW, 0.40) : Theme.ARCTIC_CYAN;
        double sway = Math.sin(t * 3) * s * 0.05;
        int w = (int) (s * 0.92);
        int h = (int) (s * 0.92);
        int bx = (int) (cx + sway);
        double fx = dir.dCol(), fy = dir.dRow();
        double sxv = -fy, syv = fx;
        g.setColor(Theme.mix(shell, Theme.SNOW_WHITE, 0.50));
        g.setStroke(new BasicStroke(Math.max(3f, s / 13f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int side = -1; side <= 1; side += 2) {
            double baseX = bx + sxv * side * w * 0.22 + fx * h * 0.05;
            double baseY = cy + syv * side * w * 0.22 + fy * h * 0.05;
            double elbowX = baseX + fx * w * 0.28 + sxv * side * w * 0.16;
            double elbowY = baseY + fy * h * 0.28 + syv * side * h * 0.16;
            double tipX = elbowX + fx * w * 0.20 - sxv * side * w * 0.10;
            double tipY = elbowY + fy * h * 0.20 - syv * side * h * 0.10;
            g.drawLine((int) baseX, (int) baseY, (int) elbowX, (int) elbowY);
            g.drawLine((int) elbowX, (int) elbowY, (int) tipX, (int) tipY);
        }
        Path2D.Double body = new Path2D.Double();
        body.moveTo(bx, cy - h * 0.46);
        body.lineTo(bx + w * 0.26, cy - h * 0.05);
        body.lineTo(bx + w * 0.14, cy + h * 0.46);
        body.lineTo(bx - w * 0.14, cy + h * 0.46);
        body.lineTo(bx - w * 0.26, cy - h * 0.05);
        body.closePath();
        g.setPaint(new GradientPaint(bx, (float) (cy - h * 0.5), Theme.mix(shell, Theme.SNOW_WHITE, 0.25),
                                     bx, (float) (cy + h * 0.5), Theme.mix(shell, Theme.POLAR_MIDNIGHT, 0.55)));
        g.fill(body);
        g.setColor(Theme.alpha(Theme.POLAR_MIDNIGHT, 170));
        g.setStroke(new BasicStroke(1.6f));
        g.draw(body);
        Path2D.Double head = new Path2D.Double();
        head.moveTo(bx, cy - h * 0.50);
        head.lineTo(bx + w * 0.17, cy - h * 0.30);
        head.lineTo(bx - w * 0.17, cy - h * 0.30);
        head.closePath();
        g.setColor(Theme.mix(shell, Theme.SNOW_WHITE, 0.35));
        g.fill(head);
        g.setColor(Theme.mix(shell, Theme.POLAR_MIDNIGHT, 0.3));
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(bx - 3, (int) (cy - h * 0.48), bx - (int) (w * 0.16), (int) (cy - h * 0.62));
        g.drawLine(bx + 3, (int) (cy - h * 0.48), bx + (int) (w * 0.16), (int) (cy - h * 0.62));
        g.setColor(Theme.EMBER_GLOW);
        int er = Math.max(3, s / 12);
        g.fillOval(bx - (int) (w * 0.11), (int) (cy - h * 0.40), er, er);
        g.fillOval(bx + (int) (w * 0.11) - er, (int) (cy - h * 0.40), er, er);
        if (phase >= 2) {
            g.setColor(Theme.EMBER_GLOW);
            g.setFont(Theme.display(Math.max(9, s / 5)));
            drawCentered(g, "II", bx, (int) (cy + h * 0.30));
        }
    }

    static void bomb(Graphics2D g, int x, int y, int s, BombType type,
                     double fuseRatio, double t) {
        double urgency = (fuseRatio < 0) ? 0.5 : (1.0 - fuseRatio);
        boolean frameA = flickerAB(t, 6 + 14 * urgency);
        String prefix = switch (type) {
            case NORMAL -> "bomb_normal_";
            case PUMPED -> "bomb_pumped_";
            case REMOTE -> "bomb_remote_";
        };
        BufferedImage img = Assets.get("bomb", prefix + (frameA ? 0 : 1));
        if (img != null) {
            int cx = x + s / 2;
            int cy = y + s / 2;
            g.setColor(Theme.alpha(Theme.EMBER_GLOW, (int) (40 + 70 * urgency)));
            int r = (int) (s * 0.33);
            g.fillOval(cx - r - 4, cy - r - 4, (r + 4) * 2, (r + 4) * 2);
            drawTile(g, img, x, y, s);
            return;
        }
        bombVector(g, x, y, s, type, fuseRatio, t);
    }

    private static void bombVector(Graphics2D g, int x, int y, int s, BombType type,
                     double fuseRatio, double t) {
        int cx = x + s / 2;
        int cy = y + s / 2;
        Color core = switch (type) {
            case NORMAL -> Theme.GLACIER_NAVY;
            case PUMPED -> Theme.mix(Theme.GLACIER_NAVY, Theme.EMBER_DEEP, 0.45);
            case REMOTE -> Theme.mix(Theme.GLACIER_NAVY, Theme.AURORA_LAVENDER, 0.45);
        };
        double urgency = (fuseRatio < 0) ? 0.5 : (1.0 - fuseRatio);
        double pulse = 1.0 + 0.12 * Math.sin(t * (6 + 14 * urgency));
        int r = (int) (s * 0.33 * pulse);
        g.setColor(Theme.alpha(Theme.EMBER_GLOW, (int) (40 + 70 * urgency)));
        g.fillOval(cx - r - 4, cy - r - 4, (r + 4) * 2, (r + 4) * 2);
        g.setPaint(new GradientPaint(cx - r, cy - r, Theme.mix(core, Theme.SNOW_WHITE, 0.25),
                                     cx + r, cy + r, core));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setColor(Theme.EMBER_GLOW);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(cx, cy - r, cx + 4, cy - r - 6);
        g.fillOval(cx + 3, cy - r - 10, 5, 5);
        if (type == BombType.REMOTE) {
            g.setColor(Theme.AURORA_LAVENDER);
            g.setFont(Theme.display(Math.max(9, s / 4)));
            drawCentered(g, "R", cx, cy + s / 10);
        } else if (type == BombType.PUMPED) {
            g.setColor(Theme.SNOW_WHITE);
            g.setFont(Theme.display(Math.max(9, s / 4)));
            drawCentered(g, "P", cx, cy + s / 10);
        }
    }

    static void explosion(Graphics2D g, int x, int y, int s, double intensity, double t) {
        String letter = flickerAB(t, 10) ? "a" : "b";
        BufferedImage img = Assets.get("explosion", "expl_center_" + letter);
        if (img != null) {
            drawTileAlpha(g, img, x, y, s, Math.max(0.35, intensity));
            return;
        }
        explosionVector(g, x, y, s, intensity, t);
    }

    private static void explosionVector(Graphics2D g, int x, int y, int s, double intensity, double t) {
        int cx = x + s / 2;
        int cy = y + s / 2;
        int r = (int) (s * (0.30 + 0.22 * intensity));
        g.setColor(Theme.alpha(Theme.EMBER_GLOW, (int) (190 * intensity)));
        g.fillRoundRect(x + 2, y + 2, s - 4, s - 4, 8, 8);
        g.setColor(Theme.alpha(Theme.SNOW_WHITE, (int) (210 * intensity)));
        g.fillOval(cx - r / 2, cy - r / 2, r, r);
        g.setColor(Theme.alpha(Theme.FROZEN_MIST, (int) (120 * intensity)));
        g.setStroke(new BasicStroke(2f));
        for (int i = 0; i < 4; i++) {
            double a = t * 6 + i * Math.PI / 2;
            g.drawLine(cx, cy, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r));
        }
    }

    static void warningTile(Graphics2D g, int x, int y, int s, double pulse) {
        BufferedImage img = Assets.get("tile", "warning_overlay");
        if (img != null) {
            drawTileAlpha(g, img, x, y, s, 0.45 + 0.4 * pulse);
            return;
        }
        warningTileVector(g, x, y, s, pulse);
    }

    private static void warningTileVector(Graphics2D g, int x, int y, int s, double pulse) {
        g.setColor(Theme.alpha(Theme.EMBER_GLOW, (int) (45 + 55 * pulse)));
        g.fillRect(x, y, s, s);
        g.setColor(Theme.alpha(Theme.EMBER_GLOW, (int) (150 + 90 * pulse)));
        g.setStroke(new BasicStroke(2f));
        g.drawRect(x + 2, y + 2, s - 5, s - 5);
        g.setFont(Theme.display(Math.max(12, s / 2)));
        g.setColor(Theme.SNOW_WHITE);
        drawCentered(g, "!", x + s / 2, y + s / 2 + s / 6);
    }

    static void activeAttackTile(Graphics2D g, int x, int y, int s, double t) {
        g.setColor(Theme.alpha(Theme.AURORA_LAVENDER, 170));
        g.fillRect(x, y, s, s);
        g.setColor(Theme.alpha(Theme.SNOW_WHITE, 130));
        g.setStroke(new BasicStroke(2.2f));
        g.drawLine(x + 4, y + 4, x + s - 4, y + s - 4);
        g.drawLine(x + s - 4, y + 4, x + 4, y + s - 4);
    }

    static void powerUp(Graphics2D g, int x, int y, int s, PowerUpType type, double t) {
        double bob = Math.sin(t * 4 + x) * s * 0.06;
        String name = switch (type) {
            case BOMB_UP -> "pu_bomb_up";
            case FIRE_UP -> "pu_fire_up";
            case SPEED_UP -> "pu_speed_up";
            case REMOTE_DETONATOR -> "pu_remote";
            case HEART -> "pu_heart";
        };
        BufferedImage img = Assets.get("powerup", name);
        if (img != null) {
            drawTile(g, img, x, y + bob, s);
            return;
        }
        powerUpVector(g, x, y, s, type, t);
    }

    private static void powerUpVector(Graphics2D g, int x, int y, int s, PowerUpType type, double t) {
        int cx = x + s / 2;
        int cy = y + s / 2;
        double bob = Math.sin(t * 4 + cx) * s * 0.06;
        Color c = switch (type) {
            case BOMB_UP -> Theme.ARCTIC_CYAN;
            case FIRE_UP -> Theme.EMBER_GLOW;
            case SPEED_UP -> Theme.FROZEN_MIST;
            case REMOTE_DETONATOR -> Theme.AURORA_LAVENDER;
            case HEART -> Theme.mix(Theme.EMBER_GLOW, Theme.AURORA_LAVENDER, 0.4);
        };
        g.setColor(Theme.alpha(c, 70));
        g.fillOval(cx - s / 3, (int) (cy - s / 3 + bob), s * 2 / 3, s * 2 / 3);
        int d = (int) (s * 0.46);
        g.setColor(c);
        g.fill(new RoundRectangle2D.Double(cx - d / 2.0, cy - d / 2.0 + bob, d, d, 6, 6));
        g.setColor(Theme.POLAR_MIDNIGHT);
        g.setFont(Theme.display(Math.max(10, s / 3)));
        drawCentered(g, String.valueOf(Character.toUpperCase(type.symbol())), cx, (int) (cy + s / 9 + bob));
    }

    static void drawCentered(Graphics2D g, String text, int cx, int baselineY) {
        int w = g.getFontMetrics().stringWidth(text);
        g.drawString(text, cx - w / 2, baselineY);
    }
}
