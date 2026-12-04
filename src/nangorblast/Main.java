package nangorblast;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import nangorblast.core.GameState;
import nangorblast.core.GameWorld;
import nangorblast.engine.GameEngine;
import nangorblast.ui.GameFrame;

// Titik masuk Nangor Blast, Map D: White Glacier.

public final class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        GameWorld world = new GameWorld();
        world.setState(GameState.MENU);
        GameEngine engine = new GameEngine(world, System.nanoTime());

        SwingUtilities.invokeLater(() -> new GameFrame(world, engine).setVisible(true));
    }
}
