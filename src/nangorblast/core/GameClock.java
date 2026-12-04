package nangorblast.core;

public final class GameClock {

    // Batas atas satu langkah, melindungi dari lonjakan setelah stall.
    private static final double MAX_STEP = 0.1;

    private volatile boolean paused = false;

    public Ticker newTicker() {
        return new Ticker();
    }

    public void pause()       { paused = true; }
    public void resume()      { paused = false; }
    public boolean isPaused() { return paused; }

    // Penghitung waktu milik satu thread.
    public final class Ticker {

        private long lastNano = System.nanoTime();

        // Detik yang berlalu sejak pemanggilan terakhir. 0 saat pause.
        public double tick() {
            long now = System.nanoTime();
            double delta = (now - lastNano) / 1_000_000_000.0;
            lastNano = now;
            if (paused) {
                return 0.0;
            }
            return Math.min(delta, MAX_STEP);
        }
    }
}