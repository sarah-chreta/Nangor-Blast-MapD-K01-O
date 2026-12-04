package nangorblast.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Set;

/**
 * Identitas visual kelompok: palet "Whiteout" untuk Map D White Glacier.
 */
public final class Theme {

    private Theme() { }

    // Palet utama 
    public static final Color POLAR_MIDNIGHT  = new Color(0x10, 0x1C, 0x2C);
    public static final Color GLACIER_NAVY    = new Color(0x24, 0x3B, 0x50);
    public static final Color ARCTIC_CYAN     = new Color(0x83, 0xC5, 0xD1);
    public static final Color FROZEN_MIST     = new Color(0xDC, 0xEC, 0xEF);
    public static final Color SNOW_WHITE      = new Color(0xF7, 0xFA, 0xFC);
    public static final Color MUTED_SLATE     = new Color(0x8F, 0xA6, 0xB8);
    public static final Color AURORA_LAVENDER = new Color(0xA9, 0x9B, 0xCB);
    public static final Color EMBER_GLOW      = new Color(0xF0, 0xA4, 0x77);

    // Turunan untuk kedalaman 
    public static final Color NAVY_DEEP   = new Color(0x18, 0x2A, 0x3C);
    public static final Color NAVY_LIGHT  = new Color(0x31, 0x4E, 0x67);
    public static final Color ICE_DEEP    = new Color(0x4E, 0x8E, 0x9E);
    public static final Color EMBER_DEEP  = new Color(0xC8, 0x72, 0x4A);

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    public static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int) (a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    // Font 
    private static final Set<String> INSTALLED = Set.of(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());

    private static final String DISPLAY_FAMILY = pick("Rajdhani", "Oswald", "Impact", "SansSerif");
    private static final String BODY_FAMILY    = pick("Inter", "Segoe UI", "Helvetica Neue", "SansSerif");

    private static String pick(String... candidates) {
        for (String c : candidates) if (INSTALLED.contains(c)) return c;
        return Font.SANS_SERIF;
    }

    public static Font display(int size) { return new Font(DISPLAY_FAMILY, Font.BOLD, size); }
    public static Font body(int size)    { return new Font(BODY_FAMILY, Font.PLAIN, size); }
    public static Font bodyBold(int size){ return new Font(BODY_FAMILY, Font.BOLD, size); }
    public static Font mono(int size)    { return new Font(Font.MONOSPACED, Font.PLAIN, size); }
}
