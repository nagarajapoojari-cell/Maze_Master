package mazemaster;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manages two independent top-5 leaderboards (PLAYER and AI) and persists them
 * locally in the application data directory without blocking the Swing EDT.
 */
public class LeaderboardManager {

    public static final int MAX_ENTRIES = 5;

    public enum Category {
        PLAYER("PLAYER RECORDS"),
        AI("AI RECORDS");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public static final class ScoreRecord implements Comparable<ScoreRecord> {
        private final int score;
        private final int elapsedSeconds;
        private final int moves;
        private final Maze.Difficulty difficulty;
        private final long timestamp;

        public ScoreRecord(int score, int elapsedSeconds, int moves, Maze.Difficulty difficulty, long timestamp) {
            this.score = score;
            this.elapsedSeconds = elapsedSeconds;
            this.moves = moves;
            this.difficulty = difficulty;
            this.timestamp = timestamp;
        }

        public int getScore() {
            return score;
        }

        public int getElapsedSeconds() {
            return elapsedSeconds;
        }

        public int getMoves() {
            return moves;
        }

        public Maze.Difficulty getDifficulty() {
            return difficulty;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public String getFormattedTime() {
            int minutes = elapsedSeconds / 60;
            int seconds = elapsedSeconds % 60;
            return String.format("%02d:%02d", minutes, seconds);
        }

        @Override
        public int compareTo(ScoreRecord other) {
            int byScore = Integer.compare(other.score, this.score);
            if (byScore != 0) {
                return byScore;
            }
            int byTime = Integer.compare(this.elapsedSeconds, other.elapsedSeconds);
            if (byTime != 0) {
                return byTime;
            }
            int byMoves = Integer.compare(this.moves, other.moves);
            if (byMoves != 0) {
                return byMoves;
            }
            return Long.compare(this.timestamp, other.timestamp);
        }
    }

    private final Path storagePath;
    private final Map<Category, List<ScoreRecord>> recordsByCategory = new EnumMap<>(Category.class);
    private final ExecutorService ioExecutor;

    public LeaderboardManager() {
        this(resolveDefaultStoragePath());
    }

    public LeaderboardManager(Path storagePath) {
        this.storagePath = storagePath;
        for (Category c : Category.values()) {
            recordsByCategory.put(c, new ArrayList<>());
        }
        this.ioExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "mazemaster-leaderboard-io");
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
        return baseDir.resolve("MazeMaster").resolve("leaderboard.dat");
    }

    public synchronized boolean recordScore(
        Category category,
        int score,
        int elapsedSeconds,
        int moves,
        Maze.Difficulty difficulty
    ) {
        Category target = category != null ? category : Category.PLAYER;
        List<ScoreRecord> list = recordsByCategory.get(target);
        ScoreRecord entry = new ScoreRecord(
            Math.max(0, score),
            Math.max(0, elapsedSeconds),
            Math.max(0, moves),
            difficulty != null ? difficulty : Maze.Difficulty.MEDIUM,
            System.currentTimeMillis()
        );
        list.add(entry);
        Collections.sort(list);
        while (list.size() > MAX_ENTRIES) {
            list.remove(list.size() - 1);
        }
        boolean madeTopFive = list.contains(entry);
        saveAsync(createSnapshot());
        return madeTopFive;
    }

    public synchronized List<ScoreRecord> getTopRecords(Category category) {
        Category target = category != null ? category : Category.PLAYER;
        return Collections.unmodifiableList(new ArrayList<>(recordsByCategory.get(target)));
    }

    public synchronized Optional<ScoreRecord> getPersonalBest(Category category) {
        Category target = category != null ? category : Category.PLAYER;
        List<ScoreRecord> list = recordsByCategory.get(target);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public synchronized void resetCategory(Category category) {
        if (category == null) {
            return;
        }
        recordsByCategory.get(category).clear();
        saveAsync(createSnapshot());
    }

    public synchronized void resetAll() {
        for (Category c : Category.values()) {
            recordsByCategory.get(c).clear();
        }
        saveAsync(createSnapshot());
    }

    private Map<Category, List<ScoreRecord>> createSnapshot() {
        Map<Category, List<ScoreRecord>> snapshot = new EnumMap<>(Category.class);
        for (Category c : Category.values()) {
            snapshot.put(c, new ArrayList<>(recordsByCategory.get(c)));
        }
        return snapshot;
    }

    private synchronized void loadFromDisk() {
        for (Category c : Category.values()) {
            recordsByCategory.get(c).clear();
        }
        if (!Files.exists(storagePath)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(storagePath, StandardCharsets.UTF_8);
            for (String line : lines) {
                parseLine(line);
            }
            for (Category c : Category.values()) {
                List<ScoreRecord> list = recordsByCategory.get(c);
                Collections.sort(list);
                while (list.size() > MAX_ENTRIES) {
                    list.remove(list.size() - 1);
                }
            }
        } catch (IOException | SecurityException e) {
            for (Category c : Category.values()) {
                recordsByCategory.get(c).clear();
            }
        }
    }

    private void parseLine(String line) {
        if (line == null || line.isBlank() || line.startsWith("#")) {
            return;
        }
        String[] parts = line.trim().split("\\|");
        try {
            if (parts.length == 6) {
                // v2 format: CATEGORY|score|elapsedSeconds|moves|difficulty|timestamp
                Category category = Category.valueOf(parts[0]);
                ScoreRecord record = parseRecordFields(parts[1], parts[2], parts[3], parts[4], parts[5]);
                if (record != null) {
                    recordsByCategory.get(category).add(record);
                }
            } else if (parts.length == 5) {
                // v1 legacy format: score|elapsedSeconds|moves|difficulty|timestamp -> preserve as PLAYER
                ScoreRecord record = parseRecordFields(parts[0], parts[1], parts[2], parts[3], parts[4]);
                if (record != null) {
                    recordsByCategory.get(Category.PLAYER).add(record);
                }
            }
        } catch (IllegalArgumentException ignored) {
            // Skip corrupted lines safely
        }
    }

    private ScoreRecord parseRecordFields(
        String scoreStr,
        String secondsStr,
        String movesStr,
        String diffStr,
        String tsStr
    ) {
        int score = Integer.parseInt(scoreStr);
        int seconds = Integer.parseInt(secondsStr);
        int moves = Integer.parseInt(movesStr);
        Maze.Difficulty difficulty = Maze.Difficulty.valueOf(diffStr);
        long timestamp = Long.parseLong(tsStr);
        if (score < 0 || seconds < 0 || moves < 0) {
            return null;
        }
        return new ScoreRecord(score, seconds, moves, difficulty, timestamp);
    }

    private void saveAsync(Map<Category, List<ScoreRecord>> snapshot) {
        ioExecutor.submit(() -> writeSnapshot(snapshot));
    }

    private void writeSnapshot(Map<Category, List<ScoreRecord>> snapshot) {
        try {
            Path parent = storagePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            boolean allEmpty = snapshot.values().stream().allMatch(List::isEmpty);
            if (allEmpty) {
                Files.deleteIfExists(storagePath);
                return;
            }
            List<String> lines = new ArrayList<>();
            lines.add("# MAZE MASTER DUAL LEADERBOARD v2");
            for (Category c : Category.values()) {
                for (ScoreRecord r : snapshot.get(c)) {
                    lines.add(c.name() + "|" + r.score + "|" + r.elapsedSeconds + "|" + r.moves + "|" + r.difficulty.name() + "|" + r.timestamp);
                }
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
                // Keep in-memory state intact if disk write fails
            }
        }
    }
}
