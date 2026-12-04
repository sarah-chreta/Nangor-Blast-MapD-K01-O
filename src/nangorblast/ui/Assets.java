package nangorblast.ui;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;


final class Assets {

    private Assets() { }

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final java.util.Set<String> WARNED = new java.util.HashSet<>();

    static BufferedImage get(String category, String name) {
        String key = category + "/" + name;
        if (CACHE.containsKey(key)) {
            return CACHE.get(key);
        }
        BufferedImage img = loadFromDisk(category, name);
        if (img == null) {
            img = loadFromClasspath(category, name);
        }
        if (img == null && WARNED.add(key)) {
            System.err.println("[Assets] sprite tidak ketemu, pakai gambar vektor lama: " + key
                    + " (dicari di assets/" + category + "/" + name + ".png)");
        }
        CACHE.put(key, img);
        return img;
    }

    private static BufferedImage loadFromDisk(String category, String name) {
        File f = new File("assets" + File.separator + category + File.separator + name + ".png");
        if (!f.isFile()) return null;
        try {
            return ImageIO.read(f);
        } catch (IOException e) {
            return null;
        }
    }

    private static BufferedImage loadFromClasspath(String category, String name) {
        String path = "/assets/" + category + "/" + name + ".png";
        try (InputStream in = Assets.class.getResourceAsStream(path)) {
            if (in == null) return null;
            return ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }
}
