package mazemaster;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manages the 15-level progression system, unlock state, and per-level personal bests
 * with local file persistence.
 */
public class LevelProgressManager {

    public static final int TOTAL_LEVELS = 15;

    public enum Category {
        BEGINNER("BEGINNER", "Levels 1–5"),
        INTERMEDIATE("INTERMEDIATE", "Levels 6–10"),
        ADVANCED("ADVANCED", "Levels 11–15");

        private final String title;
        private final String rangeLabel;

        Category(String title, String rangeLabel) {
            this.title = title;
            this.rangeLabel = rangeLabel;
        }

        public String getTitle() {
            return title;
        }

        public String getRangeLabel() {
            return rangeLabel;
        }
    }

    public record LevelDefinition(int number, Category category, int rows, int cols) {
        public String getSizeLabel() {
            return rows + "x" + cols;
        }
    }

    public static final class LevelStats {
        private boolean completed;
        private int bestTimeSeconds = -1;
        private int bestMoves = -1;

        public boolean isCompleted() {
            return completed;
        }

        public int getBestTimeSeconds() {
            return bestTimeSeconds;
        }

        public int getBestMoves() {
            return bestMoves;
        }

        public String getFormattedBestTime() {
            if (bestTimeSeconds < 0) {
                return "--:--";
            }
            return String.format("%02d:%02d", bestTimeSeconds / 60, bestTimeSeconds % 60);
        }

        void record(int timeSeconds, int moves) {
            this.completed = true;
            if (this.bestTimeSeconds < 0 || timeSeconds < this.bestTimeSeconds) {
                this.bestTimeSeconds = timeSeconds;
            }
            if (this.bestMoves < 0 || moves < this.bestMoves) {
                this.bestMoves = moves;
            }
        }
    }

    private static final List<LevelDefinition> DEFINITIONS = List.of(
        new LevelDefinition(1, Category.BEGINNER, 10, 10),
        new LevelDefinition(2, Category.BEGINNER, 12, 12),
        new LevelDefinition(3, Category.BEGINNER, 13, 13),
        new LevelDefinition(4, Category.BEGINNER, 14, 14),
        new LevelDefinition(5, Category.BEGINNER, 15, 15),

        new LevelDefinition(6, Category.INTERMEDIATE, 18, 18),
        new LevelDefinition(7, Category.INTERMEDIATE, 20, 20),
        new LevelDefinition(8, Category.INTERMEDIATE, 22, 22),
        new LevelDefinition(9, Category.INTERMEDIATE, 24, 24),
        new LevelDefinition(10, Category.INTERMEDIATE, 25, 25),

        new LevelDefinition(11, Category.ADVANCED, 28, 28),
        new LevelDefinition(12, Category.ADVANCED, 30, 30),
        new LevelDefinition(13, Category.ADVANCED, 32, 32),
        new LevelDefinition(14, Category.ADVANCED, 34, 34),
        new LevelDefinition(15, Category.ADVANCED, 35, 35)
    );

    private final Path storagePath;
    private final Map<Integer, LevelStats> statsByLevel = new HashMap<>();
    private final ExecutorService ioExecutor;
    private int highestUnlockedLevel = 1;

    public LevelProgressManager() {
        this(resolveDefaultStoragePath());
    }

    public LevelProgressManager(Path storagePath) {
        this.storagePath = storagePath;
        for (int i = 1; i <= TOTAL_LEVELS; i++) {
            statsByLevel.put(i, new LevelStats());
        }
        this.ioExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "mazemaster-progress-io");
            t.setDaemon(true);
            return t;
        });
        loadFromDisk();
    }

    public static Path resolveDefaultStoragePath() {
        String localAppData = System.getenv("LOCALAPPDATA");
        Path baseDir;
        if (localAppData != null && !localAppData.isBlank()) {
            baseDir = Paths.get(localAppData);
        } else {
            baseDir = Paths.get(System.getProperty("user.home"), ".local", "share");
        }
        return baseDir.resolve("MazeMaster").resolve("level_progress.dat");
    }

    public static List<LevelDefinition> getAllLevels() {
        return DEFINITIONS;
    }

    public static LevelDefinition getLevelDefinition(int levelNumber) {
        if (levelNumber < 1 || levelNumber > TOTAL_LEVELS) {
            throw new IllegalArgumentException("Invalid level number: " + levelNumber);
        }
        return DEFINITIONS.get(levelNumber - 1);
    }

    public synchronized int getHighestUnlockedLevel() {
        return highestUnlockedLevel;
    }

    public synchronized boolean isUnlocked(int levelNumber) {
        return levelNumber >= 1 && levelNumber <= highestUnlockedLevel;
    }

    public synchronized boolean isCompleted(int levelNumber) {
        LevelStats stats = statsByLevel.get(levelNumber);
        return stats != null && stats.isCompleted();
    }

    public synchronized LevelStats getStats(int levelNumber) {
        LevelStats source = statsByLevel.get(levelNumber);
        LevelStats copy = new LevelStats();
        if (source != null && source.isCompleted()) {
            copy.completed = true;
            copy.bestTimeSeconds = source.bestTimeSeconds;
            copy.bestMoves = source.bestMoves;
        }
        return copy;
    }

    public synchronized int getCompletedCount() {
        int count = 0;
        for (LevelStats s : statsByLevel.values()) {
            if (s.isCompleted()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Records a manual completion for the given level and unlocks the next level if applicable.
     * Returns true if a new level was unlocked.
     */
    public synchronized boolean recordManualCompletion(int levelNumber, int elapsedSeconds, int moves) {
        if (levelNumber < 1 || levelNumber > TOTAL_LEVELS) {
            return false;
        }
        LevelStats stats = statsByLevel.get(levelNumber);
        stats.record(Math.max(0, elapsedSeconds), Math.max(0, moves));

        boolean unlockedNext = false;
        if (levelNumber == highestUnlockedLevel && highestUnlockedLevel < TOTAL_LEVELS) {
            highestUnlockedLevel++;
            unlockedNext = true;
        }
        saveAsync(createSnapshotLines());
        return unlockedNext;
    }

    private List<String> createSnapshotLines() {
        List<String> lines = new ArrayList<>();
        lines.add("# MAZE MASTER LEVEL PROGRESS v1");
        lines.add("HIGHEST_UNLOCKED|" + highestUnlockedLevel);
        for (int i = 1; i <= TOTAL_LEVELS; i++) {
            LevelStats s = statsByLevel.get(i);
            if (s.isCompleted()) {
                lines.add("LEVEL|" + i + "|" + s.bestTimeSeconds + "|" + s.bestMoves);
            }
        }
        return Collections.unmodifiableList(lines);
    }

    private synchronized void loadFromDisk() {
        highestUnlockedLevel = 1;
        for (LevelStats s : statsByLevel.values()) {
            s.completed = false;
            s.bestTimeSeconds = -1;
            s.bestMoves = -1;
        }
        if (!Files.exists(storagePath)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(storagePath, StandardCharsets.UTF_8);
            for (String line : lines) {
                parseLine(line);
            }
            highestUnlockedLevel = Math.max(1, Math.min(TOTAL_LEVELS, highestUnlockedLevel));
        } catch (IOException | SecurityException e) {
            highestUnlockedLevel = 1;
        }
    }

    private void parseLine(String line) {
        if (line == null || line.isBlank() || line.startsWith("#")) {
            return;
        }
        String[] parts = line.trim().split("\\|");
        try {
            if ("HIGHEST_UNLOCKED".equals(parts[0]) && parts.length == 2) {
                int val = Integer.parseInt(parts[1]);
                highestUnlockedLevel = Math.max(1, Math.min(TOTAL_LEVELS, val));
            } else if ("LEVEL".equals(parts[0]) && parts.length == 4) {
                int lvl = Integer.parseInt(parts[1]);
                int time = Integer.parseInt(parts[2]);
                int moves = Integer.parseInt(parts[3]);
                if (lvl >= 1 && lvl <= TOTAL_LEVELS && time >= 0 && moves >= 0) {
                    statsByLevel.get(lvl).record(time, moves);
                    if (lvl >= highestUnlockedLevel && lvl < TOTAL_LEVELS) {
                        highestUnlockedLevel = Math.max(highestUnlockedLevel, lvl + 1);
                    }
                }
            }
        } catch (IllegalArgumentException ignored) {
            // Skip malformed lines safely
        }
    }

    private void saveAsync(List<String> lines) {
        ioExecutor.submit(() -> writeLines(lines));
    }

    private void writeLines(List<String> lines) {
        try {
            Path parent = storagePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempFile = storagePath.resolveSibling(storagePath.getFileName() + ".tmp");
            Files.write(tempFile, lines, StandardCharsets.UTF_8);
            Files.move(tempFile, storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Path tempFile = storagePath.resolveSibling(storagePath.getFileName() + ".tmp");
                if (Files.exists(tempFile)) {
                    Files.move(tempFile, storagePath, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ignored) {
                // Keep in-memory progress intact
            }
        }
    }
}
