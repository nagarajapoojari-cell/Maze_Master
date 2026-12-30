package mazemaster;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import javax.swing.Timer;

/**
 * Coordinates game state, level progression, pause/settings, user actions,
 * timer, and view updates.
 */
public class GameController {

    public interface ViewListener {
        void onTimeUpdated(String formattedTime);
        void onMovesUpdated(int moves);
        void onStatusUpdated(String status, boolean solved);
        void onDifficultyUpdated(Maze.Difficulty difficulty);
        void onLevelChanged(int levelNumber, String levelLabel, MazeThemeManager.MazeTheme theme, CharacterRenderer.CharacterProfile hero);
        void onLevelProgressUpdated();
        void onPauseStateChanged(boolean paused);
        void onReturnToLevelSelectionRequested();
        void onLeaderboardUpdated(
            List<LeaderboardManager.ScoreRecord> playerRecords,
            List<LeaderboardManager.ScoreRecord> aiRecords,
            Optional<LeaderboardManager.ScoreRecord> playerBest
        );
    }

    private final MazeGenerator generator;
    private final MazeSolver solver;
    private final MazePanel mazePanel;
    private final GameTimer gameTimer;
    private final LeaderboardManager leaderboardManager;
    private final LevelProgressManager levelProgressManager;
    private final SettingsManager settingsManager;
    private final ViewListener viewListener;

    private Maze.Difficulty currentDifficulty = Maze.Difficulty.EASY;
    private MazeGenerator.Algorithm generationAlgorithm = MazeGenerator.Algorithm.DFS;
    private MazeSolver.Algorithm solverAlgorithm = MazeSolver.Algorithm.BFS;
    private int currentLevel = 1;
    private Maze currentMaze;
    private Player player;
    private Player player2;
    private boolean twoPlayerMode;
    private boolean solved;
    private boolean paused;
    private boolean victoryTriggered;
    private boolean autoSolving;
    private boolean completedBySolver;
    private Timer autoSolveTimer;
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final Random powerUpRandom = new Random();
    private boolean p1WallPhase;
    private boolean p2WallPhase;
    private boolean timeFrozen;
    private Timer pathPulseTimer;
    private Timer timeFreezeTimer;

    public GameController(MazePanel mazePanel, ViewListener viewListener) {
        this(mazePanel, viewListener, new LeaderboardManager(), new LevelProgressManager(), new SettingsManager());
    }

    public GameController(
        MazePanel mazePanel,
        ViewListener viewListener,
        LeaderboardManager leaderboardManager,
        LevelProgressManager levelProgressManager
    ) {
        this(mazePanel, viewListener, leaderboardManager, levelProgressManager, new SettingsManager());
    }

    public GameController(
        MazePanel mazePanel,
        ViewListener viewListener,
        LeaderboardManager leaderboardManager,
        LevelProgressManager levelProgressManager,
        SettingsManager settingsManager
    ) {
        this.generator = new MazeGenerator();
        this.solver = new MazeSolver();
        this.mazePanel = mazePanel;
        this.viewListener = viewListener;
        this.leaderboardManager = leaderboardManager;
        this.levelProgressManager = levelProgressManager;
        this.settingsManager = settingsManager;
        this.mazePanel.setSettingsManager(settingsManager);
        this.gameTimer = new GameTimer(time -> {
            if (this.viewListener != null) {
                this.viewListener.onTimeUpdated(time);
            }
        });
        selectLevel(1);
        notifyLeaderboard();
    }

    public void setDifficulty(Maze.Difficulty difficulty) {
        if (difficulty == null) {
            return;
        }
        this.currentLevel = 0; // Free Play mode
        this.currentDifficulty = difficulty;
        MazeThemeManager.MazeTheme theme = MazeThemeManager.getThemeForDifficulty(difficulty);
        CharacterRenderer.CharacterProfile hero = CharacterRenderer.getProfileForLevel(theme.levelNumber());
        if (viewListener != null) {
            viewListener.onDifficultyUpdated(difficulty);
            viewListener.onLevelChanged(0, "FREE PLAY · " + difficulty.getRows() + "x" + difficulty.getCols(), theme, hero);
        }
        startNewMaze();
    }

    public boolean selectLevel(int levelNumber) {
        if (!levelProgressManager.isUnlocked(levelNumber)) {
            return false;
        }
        LevelProgressManager.LevelDefinition def = LevelProgressManager.getLevelDefinition(levelNumber);
        this.currentLevel = levelNumber;
        this.currentDifficulty = switch (def.category()) {
            case BEGINNER -> Maze.Difficulty.EASY;
            case INTERMEDIATE -> Maze.Difficulty.MEDIUM;
            case ADVANCED -> Maze.Difficulty.HARD;
        };
        MazeThemeManager.MazeTheme theme = MazeThemeManager.getThemeForLevel(levelNumber);
        CharacterRenderer.CharacterProfile hero = CharacterRenderer.getProfileForLevel(levelNumber);
        if (viewListener != null) {
            viewListener.onDifficultyUpdated(currentDifficulty);
            viewListener.onLevelChanged(
                levelNumber,
                "LEVEL " + String.format("%02d", levelNumber) + " · " + def.category().getTitle() + " (" + def.getSizeLabel() + ")",
                theme,
                hero
            );
        }
        startNewMaze();
        return true;
    }

    public void nextLevel() {
        if (currentLevel >= 1 && currentLevel < LevelProgressManager.TOTAL_LEVELS
            && levelProgressManager.isUnlocked(currentLevel + 1)) {
            selectLevel(currentLevel + 1);
        }
    }

    public int getCurrentLevel() {
        return currentLevel;
    }

    public LevelProgressManager getLevelProgressManager() {
        return levelProgressManager;
    }

    public SettingsManager getSettingsManager() {
        return settingsManager;
    }

    public Maze.Difficulty getDifficulty() {
        return currentDifficulty;
    }

    public MazeGenerator.Algorithm getGenerationAlgorithm() {
        return generationAlgorithm;
    }

    public void setGenerationAlgorithm(MazeGenerator.Algorithm algorithm) {
        if (algorithm != null) {
            this.generationAlgorithm = algorithm;
        }
    }

    public MazeSolver.Algorithm getSolverAlgorithm() {
        return solverAlgorithm;
    }

    public void setSolverAlgorithm(MazeSolver.Algorithm algorithm) {
        if (algorithm != null) {
            this.solverAlgorithm = algorithm;
        }
    }

    public boolean isTwoPlayerMode() {
        return twoPlayerMode;
    }

    public void setTwoPlayerMode(boolean twoPlayerMode) {
        if (this.twoPlayerMode != twoPlayerMode) {
            this.twoPlayerMode = twoPlayerMode;
            startNewMaze();
        }
    }

    public boolean isPaused() {
        return paused;
    }

    public void togglePause() {
        setPaused(!paused);
    }

    public void setPaused(boolean pause) {
        if (solved || this.paused == pause) {
            return;
        }
        this.paused = pause;
        if (pause) {
            gameTimer.stop();
            if (autoSolveTimer != null) {
                autoSolveTimer.stop();
            }
            notifyStatus("PAUSED", false);
        } else {
            if (player != null && player.getMoves() > 0) {
                gameTimer.start();
            }
            if (autoSolving && autoSolveTimer != null) {
                autoSolveTimer.start();
            }
            notifyStatus(autoSolving ? "SOLVING" : (player != null && player.getMoves() > 0 ? "IN PROGRESS" : "READY"), false);
        }
        if (viewListener != null) {
            viewListener.onPauseStateChanged(paused);
        }
    }

    public void startNewMaze() {
        stopAutoSolve();
        this.paused = false;
        mazePanel.stopVictoryAnimation();
        gameTimer.reset();

        MazeThemeManager.MazeTheme theme;
        if (currentLevel >= 1) {
            LevelProgressManager.LevelDefinition def = LevelProgressManager.getLevelDefinition(currentLevel);
            this.currentMaze = generator.generate(def.rows(), def.cols(), generationAlgorithm);
            theme = MazeThemeManager.getThemeForLevel(currentLevel);
        } else {
            this.currentMaze = generator.generate(currentDifficulty, generationAlgorithm);
            theme = MazeThemeManager.getThemeForDifficulty(currentDifficulty);
        }

        this.player = new Player(currentMaze.getStart());
        this.player2 = twoPlayerMode ? new Player(currentMaze.getStart()) : null;
        this.solved = false;
        this.victoryTriggered = false;
        this.completedBySolver = false;
        resetPowerUpState();
        spawnPowerUps();

        int heroLevel = currentLevel >= 1 ? currentLevel : theme.levelNumber();
        mazePanel.setPowerUps(powerUps);
        mazePanel.setGameState(currentMaze, player, player2, twoPlayerMode, Collections.emptyList(), theme, heroLevel, true);
        if (currentLevel >= 1 && !twoPlayerMode) {
            mazePanel.showLevelIntro(currentLevel, currentDifficulty.getLabel(), theme, CharacterRenderer.getProfileForLevel(heroLevel));
        }
        notifyMoves(0);
        notifyStatus(twoPlayerMode ? "2P RACE READY" : "READY", false);
    }

    public void resetCurrentMaze() {
        if (currentMaze == null) {
            return;
        }
        stopAutoSolve();
        this.paused = false;
        mazePanel.stopVictoryAnimation();
        gameTimer.reset();
        player.reset(currentMaze.getStart());
        if (twoPlayerMode) {
            if (player2 == null) {
                player2 = new Player(currentMaze.getStart());
            } else {
                player2.reset(currentMaze.getStart());
            }
        } else {
            player2 = null;
        }
        this.solved = false;
        this.victoryTriggered = false;
        this.completedBySolver = false;
        resetPowerUpState();
        spawnPowerUps();

        MazeThemeManager.MazeTheme theme = currentLevel >= 1
            ? MazeThemeManager.getThemeForLevel(currentLevel)
            : MazeThemeManager.getThemeForDifficulty(currentDifficulty);
        int heroLevel = currentLevel >= 1 ? currentLevel : theme.levelNumber();
        mazePanel.setPowerUps(powerUps);
        mazePanel.setGameState(currentMaze, player, player2, twoPlayerMode, Collections.emptyList(), theme, heroLevel, false);
        notifyMoves(0);
        notifyStatus(twoPlayerMode ? "2P RACE READY" : "READY", false);
    }

    public void solveMaze() {
        if (currentMaze == null || solved || autoSolving || paused) {
            return;
        }
        mazePanel.dismissLevelIntro();
        MazeSolver.SolveResult result = solver.solveWithStats(
            currentMaze,
            player.getPosition(),
            currentMaze.getExit(),
            solverAlgorithm
        );
        List<Point> path = result.path();
        mazePanel.setSolution(path, result.exploredCells());
        if (path.size() < 2) {
            return;
        }

        autoSolving = true;
        completedBySolver = true;
        if (!gameTimer.isRunning()) {
            gameTimer.start();
        }
        notifyStatus("SOLVING · " + solverAlgorithm.getLabel() + " (" + result.exploredCells().size() + " visited)", false);

        final int[] stepIndex = {1};
        int stepDelayMs = currentDifficulty == Maze.Difficulty.HARD ? 26 : 40;
        autoSolveTimer = new Timer(stepDelayMs, e -> {
            if (paused || solved || stepIndex[0] >= path.size()) {
                if (!paused) {
                    stopAutoSolve();
                }
                return;
            }
            Point from = player.getPosition();
            Point to = path.get(stepIndex[0]++);
            int dir = directionBetween(from, to);
            if (dir != -1 && player.move(currentMaze, dir)) {
                mazePanel.onPlayerMoved(dir);
                notifyMoves(player.getMoves());
                mazePanel.repaint();
                if (player.getPosition().equals(currentMaze.getExit())) {
                    stopAutoSolve();
                    triggerVictory();
                }
            } else {
                stopAutoSolve();
            }
        });
        autoSolveTimer.start();
    }

    public void movePlayer1(int direction) {
        movePlayer(direction);
    }

    public void movePlayer2(int direction) {
        if (!twoPlayerMode) {
            movePlayer(direction);
            return;
        }
        if (currentMaze == null || solved || autoSolving || paused || player2 == null) {
            return;
        }
        mazePanel.dismissLevelIntro();
        completedBySolver = false;
        if (!player2.move(currentMaze, direction)) {
            if (!(p2WallPhase && tryPhaseWall(player2, direction, false))) {
                return;
            }
        }

        settingsManager.playStepSound();
        mazePanel.onPlayer2Moved(direction);
        checkPowerUpPickup(player2, false);

        if (!gameTimer.isRunning() && !timeFrozen) {
            gameTimer.start();
        }
        notifyMoves(Math.max(player.getMoves(), player2.getMoves()));
        notifyStatus(settingsManager.getPlayer1Name() + ": " + player.getMoves()
            + "  |  " + settingsManager.getPlayer2Name() + ": " + player2.getMoves(), false);

        if (player2.getPosition().equals(currentMaze.getExit())) {
            mazePanel.setWinnerBannerText(settingsManager.getPlayer2Name().toUpperCase() + " WINS!");
            triggerVictory(player2);
        }
        mazePanel.repaint();
    }

    public void movePlayer(int direction) {
        if (currentMaze == null || solved || autoSolving || paused) {
            return;
        }
        mazePanel.dismissLevelIntro();
        completedBySolver = false;
        boolean moved = player.move(currentMaze, direction);
        if (!moved) {
            if (!(p1WallPhase && tryPhaseWall(player, direction, true))) {
                return;
            }
        }

        settingsManager.playStepSound();
        mazePanel.onPlayerMoved(direction);
        checkPowerUpPickup(player, true);

        if (!gameTimer.isRunning() && !timeFrozen) {
            gameTimer.start();
            if (!twoPlayerMode) {
                notifyStatus("IN PROGRESS", false);
            }
        }

        if (twoPlayerMode && player2 != null) {
            notifyMoves(Math.max(player.getMoves(), player2.getMoves()));
            notifyStatus(settingsManager.getPlayer1Name() + ": " + player.getMoves()
                + "  |  " + settingsManager.getPlayer2Name() + ": " + player2.getMoves(), false);
        } else {
            notifyMoves(player.getMoves());
        }

        if (player.getPosition().equals(currentMaze.getExit())) {
            if (twoPlayerMode) {
                mazePanel.setWinnerBannerText(settingsManager.getPlayer1Name().toUpperCase() + " WINS!");
            }
            triggerVictory(player);
        }

        mazePanel.repaint();
    }

    private void triggerVictory() {
        triggerVictory(player);
    }

    private void triggerVictory(Player winningPlayer) {
        if (victoryTriggered) {
            return;
        }
        Player scorer = winningPlayer != null ? winningPlayer : player;
        victoryTriggered = true;
        solved = true;
        paused = false;
        gameTimer.stop();

        int finalScore = computeFinalScore(scorer);
        int stars = computeStars(scorer);
        LeaderboardManager.Category category = completedBySolver
            ? LeaderboardManager.Category.AI
            : LeaderboardManager.Category.PLAYER;

        Optional<LeaderboardManager.ScoreRecord> prevBest = leaderboardManager.getPersonalBest(category);
        int prevBestScore = prevBest.map(LeaderboardManager.ScoreRecord::getScore).orElse(0);
        boolean isNewBest = finalScore > prevBestScore;

        leaderboardManager.recordScore(
            category,
            finalScore,
            gameTimer.getElapsedSeconds(),
            scorer.getMoves(),
            currentDifficulty
        );

        boolean unlockedNext = false;
        if (!completedBySolver && currentLevel >= 1) {
            unlockedNext = levelProgressManager.recordManualCompletion(
                currentLevel,
                gameTimer.getElapsedSeconds(),
                scorer.getMoves()
            );
            if (viewListener != null) {
                viewListener.onLevelProgressUpdated();
            }
        }

        if (unlockedNext) {
            settingsManager.playUnlockSound();
        } else {
            settingsManager.playVictorySound();
        }

        notifyLeaderboard();
        notifyStatus("SOLVED", true);

        boolean hasNextLevel = currentLevel >= 1
            && currentLevel < LevelProgressManager.TOTAL_LEVELS
            && levelProgressManager.isUnlocked(currentLevel + 1);
        boolean campaignComplete = !completedBySolver && !twoPlayerMode && currentLevel == LevelProgressManager.TOTAL_LEVELS;

        mazePanel.startVictoryAnimation(
            completedBySolver,
            currentLevel,
            hasNextLevel,
            campaignComplete,
            stars,
            prevBestScore,
            isNewBest,
            gameTimer.getFormattedTime(),
            scorer.getMoves(),
            finalScore,
            this::resetCurrentMaze,
            this::startNewMaze,
            this::nextLevel,
            () -> {
                if (viewListener != null) {
                    viewListener.onReturnToLevelSelectionRequested();
                }
            }
        );
    }

    public List<LeaderboardManager.ScoreRecord> getLeaderboardRecords(LeaderboardManager.Category category) {
        return leaderboardManager.getTopRecords(category);
    }

    public Optional<LeaderboardManager.ScoreRecord> getPersonalBest(LeaderboardManager.Category category) {
        return leaderboardManager.getPersonalBest(category);
    }

    public void resetLeaderboardCategory(LeaderboardManager.Category category) {
        leaderboardManager.resetCategory(category);
        notifyLeaderboard();
    }

    private void notifyLeaderboard() {
        if (viewListener != null) {
            viewListener.onLeaderboardUpdated(
                leaderboardManager.getTopRecords(LeaderboardManager.Category.PLAYER),
                leaderboardManager.getTopRecords(LeaderboardManager.Category.AI),
                leaderboardManager.getPersonalBest(LeaderboardManager.Category.PLAYER)
            );
        }
    }

    private int computeFinalScore(Player scorer) {
        int base = switch (currentDifficulty) {
            case EASY -> 1000;
            case MEDIUM -> 2000;
            case HARD -> 3500;
        };
        List<Point> optimalPath = solver.solve(currentMaze, currentMaze.getStart(), currentMaze.getExit());
        int optimalMoves = Math.max(1, optimalPath.size() - 1);
        int extraMoves = Math.max(0, scorer.getMoves() - optimalMoves);
        int timePenalty = gameTimer.getElapsedSeconds() * 8;
        int movePenalty = extraMoves * 15;
        return Math.max(100, base - timePenalty - movePenalty);
    }

    private int computeStars(Player scorer) {
        List<Point> optimalPath = solver.solve(currentMaze, currentMaze.getStart(), currentMaze.getExit());
        int optimalMoves = Math.max(1, optimalPath.size() - 1);
        double moveRatio = (double) scorer.getMoves() / optimalMoves;
        int maxThreeStarSeconds = Math.max(18, optimalMoves / 2 + currentDifficulty.getRows());

        if (moveRatio <= 1.18 && gameTimer.getElapsedSeconds() <= maxThreeStarSeconds) {
            return 3;
        }
        if (moveRatio <= 1.55) {
            return 2;
        }
        return 1;
    }

    private int directionBetween(Point from, Point to) {
        int dr = to.y - from.y;
        int dc = to.x - from.x;
        if (dr == -1 && dc == 0) return Maze.TOP;
        if (dr == 0 && dc == 1) return Maze.RIGHT;
        if (dr == 1 && dc == 0) return Maze.BOTTOM;
        if (dr == 0 && dc == -1) return Maze.LEFT;
        return -1;
    }

    private void stopAutoSolve() {
        autoSolving = false;
        if (autoSolveTimer != null) {
            autoSolveTimer.stop();
            autoSolveTimer = null;
        }
    }

    private void resetPowerUpState() {
        p1WallPhase = false;
        p2WallPhase = false;
        timeFrozen = false;
        if (pathPulseTimer != null) {
            pathPulseTimer.stop();
            pathPulseTimer = null;
        }
        if (timeFreezeTimer != null) {
            timeFreezeTimer.stop();
            timeFreezeTimer = null;
        }
    }

    private void spawnPowerUps() {
        powerUps.clear();
        if (currentMaze == null) {
            return;
        }
        int rows = currentMaze.getRows();
        int cols = currentMaze.getCols();
        PowerUp.Type[] types = PowerUp.Type.values();
        int count = Math.min(types.length, Math.max(2, rows / 4));
        Point start = currentMaze.getStart();
        Point exit = currentMaze.getExit();

        for (int i = 0; i < count; i++) {
            for (int tries = 0; tries < 40; tries++) {
                int r = powerUpRandom.nextInt(rows);
                int c = powerUpRandom.nextInt(cols);
                if ((r == start.y && c == start.x) || (r == exit.y && c == exit.x)) {
                    continue;
                }
                boolean occupied = false;
                for (PowerUp existing : powerUps) {
                    if (existing.row() == r && existing.col() == c) {
                        occupied = true;
                        break;
                    }
                }
                if (!occupied) {
                    powerUps.add(new PowerUp(r, c, types[i % types.length]));
                    break;
                }
            }
        }
    }

    private boolean tryPhaseWall(Player p, int direction, boolean isP1) {
        int r = p.getRow();
        int c = p.getCol();
        int nr = r + (direction == Maze.BOTTOM ? 1 : direction == Maze.TOP ? -1 : 0);
        int nc = c + (direction == Maze.RIGHT ? 1 : direction == Maze.LEFT ? -1 : 0);
        if (!currentMaze.inBounds(nr, nc)) {
            return false;
        }
        currentMaze.removeWallBetween(r, c, nr, nc);
        if (isP1) {
            p1WallPhase = false;
        } else {
            p2WallPhase = false;
        }
        return p.move(currentMaze, direction);
    }

    private void checkPowerUpPickup(Player p, boolean isP1) {
        for (int i = 0; i < powerUps.size(); i++) {
            PowerUp pu = powerUps.get(i);
            if (pu.row() == p.getRow() && pu.col() == p.getCol()) {
                powerUps.remove(i);
                mazePanel.setPowerUps(powerUps);
                settingsManager.playUnlockSound();
                applyPowerUp(pu.type(), p, isP1);
                break;
            }
        }
    }

    private void applyPowerUp(PowerUp.Type type, Player p, boolean isP1) {
        switch (type) {
            case WALL_PHASE -> {
                if (isP1) p1WallPhase = true;
                else p2WallPhase = true;
                notifyStatus("POWER-UP: WALL PHASE!", false);
            }
            case PATH_PULSE -> {
                List<Point> hint = solver.solveWithStats(currentMaze, p.getPosition(), currentMaze.getExit(), solverAlgorithm).path();
                mazePanel.setSolution(hint, Collections.emptyList());
                if (pathPulseTimer != null) pathPulseTimer.stop();
                pathPulseTimer = new Timer(2500, e -> {
                    if (!autoSolving && !solved) {
                        mazePanel.setSolution(Collections.emptyList(), Collections.emptyList());
                    }
                });
                pathPulseTimer.setRepeats(false);
                pathPulseTimer.start();
                notifyStatus("POWER-UP: PATH PULSE!", false);
            }
            case TIME_FREEZE -> {
                timeFrozen = true;
                gameTimer.stop();
                if (timeFreezeTimer != null) timeFreezeTimer.stop();
                timeFreezeTimer = new Timer(5000, e -> {
                    timeFrozen = false;
                    if (!paused && !solved && (player.getMoves() > 0 || (player2 != null && player2.getMoves() > 0))) {
                        gameTimer.start();
                    }
                });
                timeFreezeTimer.setRepeats(false);
                timeFreezeTimer.start();
                notifyStatus("POWER-UP: TIME FROZEN (5s)!", false);
            }
        }
    }

    private void notifyMoves(int moves) {
        if (viewListener != null) {
            viewListener.onMovesUpdated(moves);
        }
    }

    private void notifyStatus(String status, boolean isSolved) {
        if (viewListener != null) {
            viewListener.onStatusUpdated(status, isSolved);
        }
    }
}
