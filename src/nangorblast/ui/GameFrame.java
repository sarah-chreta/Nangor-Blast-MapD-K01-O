package nangorblast.ui;

import java.awt.BorderLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import nangorblast.core.GameState;
import nangorblast.core.GameWorld;
import nangorblast.engine.GameEngine;
import nangorblast.exception.NangorBlastException;
import nangorblast.input.PlayerCommand;

public final class GameFrame extends JFrame {

    private static final int FPS = 60;

    private final GameWorld world;
    private final GameEngine engine;
    private final GameView view = new GameView();

    private int menuIndex = 0;
    private boolean howToPlay = false;
    private long lastFrameNano = System.nanoTime();

    public GameFrame(GameWorld world, GameEngine engine) {
        super("Nangor Blast — White Glacier");
        this.world = world;
        this.engine = engine;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(view, BorderLayout.CENTER);
        setResizable(true);
        pack();
        setLocationRelativeTo(null);

        view.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { handleKey(e); }
        });
        engine.setOnStateChanged(() -> SwingUtilities.invokeLater(view::repaint));

        new Timer(1000 / FPS, e -> renderTick()).start();
    }

    @Override
    public void setVisible(boolean b) {
        super.setVisible(b);
        if (b) view.requestFocusInWindow();
    }

    // Satu frame: ambil snapshot terbaru lalu gambar ulang.
    private void renderTick() {
        long now = System.nanoTime();
        double dt = (now - lastFrameNano) / 1_000_000_000.0;
        lastFrameNano = now;

        view.advanceTime(Math.min(dt, 0.1));
        view.setMenuIndex(menuIndex);
        view.setShowHowToPlay(howToPlay);
        view.setSnapshot(world.snapshot());
        view.repaint();
    }

    // INPUT 

    private void handleKey(KeyEvent e) {
        if (howToPlay) {
            if (e.getKeyCode() == KeyEvent.VK_ESCAPE || e.getKeyCode() == KeyEvent.VK_ENTER) {
                howToPlay = false;
            }
            return;
        }

        switch (world.getState()) {
            case MENU   -> handleMenuKey(e);
            case PLAYING -> handlePlayingKey(e);
            case PAUSED  -> handlePausedKey(e);
            case WIN, LOSE -> handleEndKey(e);
        }
    }

    private void handleMenuKey(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W, KeyEvent.VK_UP ->
                    menuIndex = (menuIndex + Screens.MENU_ITEMS.length - 1)
                                % Screens.MENU_ITEMS.length;
            case KeyEvent.VK_S, KeyEvent.VK_DOWN ->
                    menuIndex = (menuIndex + 1) % Screens.MENU_ITEMS.length;
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> activateMenuItem();
            case KeyEvent.VK_ESCAPE -> dispose();
            default -> { }
        }
    }

    private void activateMenuItem() {
        switch (menuIndex) {
            case 0 -> startGame();
            case 1 -> howToPlay = true;
            case 2 -> { engine.stop(); dispose(); }
            default -> { }
        }
    }

    // map tidak valid berarti permainan tidak dimulai.
    private void startGame() {
        try {
            view.setErrorMessage(null);
            view.resetSmoothing();
            engine.startNewGame();
        } catch (NangorBlastException ex) {
            world.setState(GameState.MENU);
            view.setErrorMessage("Permainan tidak dapat dimulai: " + ex.getMessage());
        }
    }

    private void handlePlayingKey(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W, KeyEvent.VK_UP    -> engine.submit(PlayerCommand.MOVE_UP);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN  -> engine.submit(PlayerCommand.MOVE_DOWN);
            case KeyEvent.VK_A, KeyEvent.VK_LEFT  -> engine.submit(PlayerCommand.MOVE_LEFT);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> engine.submit(PlayerCommand.MOVE_RIGHT);
            case KeyEvent.VK_SPACE -> engine.submit(PlayerCommand.PLACE_BOMB);
            case KeyEvent.VK_1 -> engine.submit(PlayerCommand.SELECT_NORMAL_BOMB);
            case KeyEvent.VK_2 -> engine.submit(PlayerCommand.SELECT_PUMPED_BOMB);
            case KeyEvent.VK_3 -> engine.submit(PlayerCommand.SELECT_REMOTE_BOMB);
            case KeyEvent.VK_Q -> engine.submit(PlayerCommand.DETONATE_REMOTE);
            case KeyEvent.VK_P -> engine.pause();
            case KeyEvent.VK_R -> startGame();
            case KeyEvent.VK_ESCAPE -> backToMenu();
            default -> { }
        }
    }

    private void handlePausedKey(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_P -> engine.resume();
            case KeyEvent.VK_R -> startGame();
            case KeyEvent.VK_ESCAPE -> backToMenu();
            default -> { }
        }
    }

    private void handleEndKey(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_R, KeyEvent.VK_ENTER -> startGame();
            case KeyEvent.VK_ESCAPE -> backToMenu();
            default -> { }
        }
    }

    private void backToMenu() {
        engine.stop();
        world.setState(GameState.MENU);
        menuIndex = 0;
    }
}
