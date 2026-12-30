package mazemaster;

import java.util.function.Consumer;
import javax.swing.Timer;

/**
 * Swing-safe elapsed time tracker for a maze session.
 */
public class GameTimer {

    private final Timer swingTimer;
    private int elapsedSeconds;
    private boolean running;
    private final Consumer<String> onTick;

    public GameTimer(Consumer<String> onTick) {
        this.onTick = onTick;
        this.elapsedSeconds = 0;
        this.running = false;
        this.swingTimer = new Timer(1000, e -> {
            elapsedSeconds++;
            notifyTick();
        });
    }

    public void start() {
        if (!running) {
            running = true;
            swingTimer.start();
        }
    }

    public void stop() {
        if (running) {
            running = false;
            swingTimer.stop();
        }
    }

    public void reset() {
        stop();
        elapsedSeconds = 0;
        notifyTick();
    }

    public boolean isRunning() {
        return running;
    }

    public int getElapsedSeconds() {
        return elapsedSeconds;
    }

    public String getFormattedTime() {
        int minutes = elapsedSeconds / 60;
        int seconds = elapsedSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private void notifyTick() {
        if (onTick != null) {
            onTick.accept(getFormattedTime());
        }
    }
}
