import nangorblast.core.*;
import nangorblast.engine.GameEngine;
import java.nio.file.*;
import java.util.List;

public class GridCheck {
    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless","true");
        GameWorld w = new GameWorld();
        GameEngine e = new GameEngine(w, 1L);
        e.startNewGame();
        Thread.sleep(200);
        e.pause();

        char[][] grid = w.snapshot().tiles();
        List<String> file = Files.readAllLines(Path.of("config/map_d.txt"));

        System.out.println("baris | file          | render        | cocok");
        int beda = 0;
        for (int r = 0; r < grid.length; r++) {
            String rendered = new String(grid[r]);
            String expect = file.get(r).replaceAll("[PEB]", ".");
            boolean ok = rendered.equals(expect);
            if (!ok) beda++;
            System.out.printf("%5d | %s | %s | %s%n", r, expect, rendered, ok ? "ya" : "TIDAK");
        }
        System.out.println(beda == 0 ? "\nGRID COCOK SEMPURNA" : "\nADA " + beda + " BARIS BEDA");
        e.stop();
        System.exit(beda == 0 ? 0 : 1);
    }
}
