package mazemaster;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Collections;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Custom Java2D canvas rendering themed mazes, animated superhero characters,
 * exit portals, ambient particles, level intro banner, and the victory overlay.
 */
public class MazePanel extends JPanel {

    private static final Color BG_CHARCOAL = new Color(0x17, 0x1A, 0x1C);
    private static final Color SURFACE_PANEL = new Color(0x1F, 0x23, 0x26);
    private static final Color BORDER_SUBTLE = new Color(0x2D, 0x33, 0x38);
    private static final Color TEXT_IVORY = new Color(0xE8, 0xE5, 0xDC);
    private static final Color TEXT_MUTED = new Color(0x8E, 0x94, 0x99);
    private static final Color ACCENT_OLIVE = new Color(0xA7, 0xC9, 0x57);
    private static final Color ACCENT_TERRACOTTA = new Color(0xD9, 0x82, 0x52);
    private static final Color STAR_GOLD = new Color(0xE2, 0xB8, 0x42);

    private static final Font FONT_VICTORY_KICKER = new Font("SansSerif", Font.BOLD, 11);
    private static final Font FONT_VICTORY_TITLE = new Font("SansSerif", Font.BOLD, 24);
    private static final Font FONT_STAT_LABEL = new Font("SansSerif", Font.BOLD, 10);
    private static final Font FONT_STAT_VALUE = new Font("Monospaced", Font.BOLD, 19);
    private static final Font FONT_OVERLAY_BTN = new Font("SansSerif", Font.BOLD, 11);
    private static final Font FONT_INTRO_DESC = new Font("SansSerif", Font.PLAIN, 12);

    private static final double VICTORY_DURATION_SEC = 1.05;
    private static final double INTRO_DURATION_SEC = 1.65;

    private final GameEffects effects = new GameEffects();
    private final MazeFloorRenderer floorRenderer = new MazeFloorRenderer();
    private SettingsManager settingsManager;

    private Maze maze;
    private Player player;
    private Player player2;
    private boolean twoPlayerMode;
    private String winnerBannerText;
    private List<Point> solutionPath = Collections.emptyList();
    private List<Point> exploredCells = Collections.emptyList();
    private List<PowerUp> powerUps = Collections.emptyList();
    private MazeThemeManager.MazeTheme theme = MazeThemeManager.getThemeForLevel(1);
    private int heroLevel = 1;
    private int facingDir = Maze.BOTTOM;
    private int facingDir2 = Maze.BOTTOM;

    // Smooth character interpolation & walk state
    private double renderCol;
    private double renderRow;
    private double walkPhase;
    private double renderCol2;
    private double renderRow2;
    private double walkPhase2;
    private long lastFrameNanos = System.nanoTime();
    private double ambientTimeSec;
    private final Timer frameTimer;

    // Level intro overlay state
    private boolean introActive;
    private double introElapsedSec;
    private int introLevel;
    private String introDifficultyLabel = "Easy";
    private CharacterRenderer.CharacterProfile introHero;

    // Victory animation state
    private boolean victoryActive;
    private double victoryElapsedSec;
    private boolean victorySolvedByAI;
    private int completedLevelNumber;
    private boolean hasNextLevel;
    private boolean campaignComplete;
    private int starsEarned = 3;
    private int previousBestScore;
    private boolean isNewPersonalBest;
    private String completionTime = "00:00";
    private int completionMoves;
    private int completionScore;
    private Runnable onPlayAgainAction;
    private Runnable onNewMazeAction;
    private Runnable onNextLevelAction;
    private Runnable onLevelSelectAction;

    // Interactive overlay button bounds & states
    private final Rectangle2D.Double playAgainBounds = new Rectangle2D.Double();
    private final Rectangle2D.Double newMazeBounds = new Rectangle2D.Double();
    private final Rectangle2D.Double nextLevelBounds = new Rectangle2D.Double();
    private final Rectangle2D.Double levelSelectBounds = new Rectangle2D.Double();
    private boolean playAgainHovered;
    private boolean newMazeHovered;
    private boolean nextLevelHovered;
    private boolean levelSelectHovered;
    private boolean playAgainPressed;
    private boolean newMazePressed;
    private boolean nextLevelPressed;
    private boolean levelSelectPressed;

    public MazePanel() {
        setBackground(BG_CHARCOAL);
        setOpaque(true);
        setPreferredSize(new Dimension(640, 640));
        installOverlayMouseListeners();

        this.frameTimer = new Timer(33, e -> onAnimationTick());
        this.frameTimer.start();
    }

    public void setSettingsManager(SettingsManager settingsManager) {
        this.settingsManager = settingsManager;
        applyDeviceOptimization();
    }

    public void applyDeviceOptimization() {
        boolean eco = settingsManager != null && settingsManager.isEcoMode();
        frameTimer.setDelay(eco ? 80 : 33);
    }

    public void setGameState(
        Maze maze,
        Player player,
        List<Point> solutionPath,
        MazeThemeManager.MazeTheme theme,
        int heroLevel,
        boolean resetEffects
    ) {
        setGameState(maze, player, null, false, solutionPath, theme, heroLevel, resetEffects);
    }

    public void setGameState(
        Maze maze,
        Player player,
        Player player2,
        boolean twoPlayerMode,
        List<Point> solutionPath,
        MazeThemeManager.MazeTheme theme,
        int heroLevel,
        boolean resetEffects
    ) {
        this.maze = maze;
        this.player = player;
        this.player2 = player2;
        this.twoPlayerMode = twoPlayerMode;
        this.winnerBannerText = null;
        this.solutionPath = solutionPath != null ? solutionPath : Collections.emptyList();
        this.exploredCells = Collections.emptyList();
        this.theme = theme != null ? theme : MazeThemeManager.getThemeForLevel(1);
        this.heroLevel = heroLevel;
        this.facingDir = Maze.BOTTOM;
        this.facingDir2 = Maze.BOTTOM;
        if (player != null) {
            this.renderCol = player.getCol();
            this.renderRow = player.getRow();
        }
        if (player2 != null) {
            this.renderCol2 = player2.getCol();
            this.renderRow2 = player2.getRow();
        }
        this.walkPhase = 0.0;
        this.walkPhase2 = 0.0;
        if (resetEffects) {
            effects.clearAll();
            floorRenderer.invalidate();
        }
        setBackground(this.theme.canvasBg());
        repaint();
    }

    public void setSolutionPath(List<Point> solutionPath) {
        setSolution(solutionPath, Collections.emptyList());
    }

    public void setSolution(List<Point> solutionPath, List<Point> exploredCells) {
        this.solutionPath = solutionPath != null ? solutionPath : Collections.emptyList();
        this.exploredCells = exploredCells != null ? exploredCells : Collections.emptyList();
        repaint();
    }

    public void setPowerUps(List<PowerUp> powerUps) {
        this.powerUps = powerUps != null ? new java.util.ArrayList<>(powerUps) : Collections.emptyList();
        repaint();
    }

    public void showLevelIntro(
        int levelNumber,
        String difficultyLabel,
        MazeThemeManager.MazeTheme theme,
        CharacterRenderer.CharacterProfile hero
    ) {
        this.introActive = true;
        this.introElapsedSec = 0.0;
        this.introLevel = levelNumber;
        this.introDifficultyLabel = difficultyLabel;
        this.theme = theme;
        this.introHero = hero;
        repaint();
    }

    public void dismissLevelIntro() {
        if (introActive) {
            introActive = false;
            repaint();
        }
    }

    public void onPlayerMoved(int direction) {
        this.facingDir = direction;
        this.walkPhase = 1.0;
        if (maze != null && player != null && isAnimationsEnabled()) {
            BoardMetrics m = computeBoardMetrics();
            double tx = m.originX + (renderCol + 0.5) * m.cellSize;
            double ty = m.originY + (renderRow + 0.5) * m.cellSize;
            effects.spawnMoveTrail(tx, ty, theme.playerGlow());
        }
    }

    public void onPlayer2Moved(int direction) {
        this.facingDir2 = direction;
        this.walkPhase2 = 1.0;
        if (maze != null && player2 != null && isAnimationsEnabled()) {
            BoardMetrics m = computeBoardMetrics();
            double tx = m.originX + (renderCol2 + 0.5) * m.cellSize;
            double ty = m.originY + (renderRow2 + 0.5) * m.cellSize;
            effects.spawnMoveTrail(tx, ty, theme.portalSecondary());
        }
    }

    public void setWinnerBannerText(String winnerBannerText) {
        this.winnerBannerText = winnerBannerText;
    }

    public void startVictoryAnimation(
        boolean solvedByAI,
        int levelNumber,
        boolean hasNextLevel,
        boolean campaignComplete,
        int stars,
        int previousBestScore,
        boolean isNewPersonalBest,
        String formattedTime,
        int moves,
        int score,
        Runnable onPlayAgain,
        Runnable onNewMaze,
        Runnable onNextLevel,
        Runnable onLevelSelect
    ) {
        stopVictoryAnimation();

        this.introActive = false;
        this.victoryActive = true;
        this.victorySolvedByAI = solvedByAI;
        this.completedLevelNumber = levelNumber;
        this.hasNextLevel = hasNextLevel;
        this.campaignComplete = campaignComplete;
        this.starsEarned = stars;
        this.previousBestScore = previousBestScore;
        this.isNewPersonalBest = isNewPersonalBest;
        this.completionTime = formattedTime;
        this.completionMoves = moves;
        this.completionScore = score;
        this.onPlayAgainAction = onPlayAgain;
        this.onNewMazeAction = onNewMaze;
        this.onNextLevelAction = onNextLevel;
        this.onLevelSelectAction = onLevelSelect;
        this.victoryElapsedSec = 0.0;

        if (maze != null && isAnimationsEnabled()) {
            BoardMetrics m = computeBoardMetrics();
            Point exit = maze.getExit();
            double cx = m.originX + (exit.x + 0.5) * m.cellSize;
            double cy = m.originY + (exit.y + 0.5) * m.cellSize;
            effects.spawnVictoryBurst(cx, cy, theme.particlePalette());
        }
        repaint();
    }

    public void stopVictoryAnimation() {
        victoryActive = false;
        victoryElapsedSec = 0.0;
        playAgainHovered = false;
        newMazeHovered = false;
        nextLevelHovered = false;
        levelSelectHovered = false;
        playAgainPressed = false;
        newMazePressed = false;
        nextLevelPressed = false;
        levelSelectPressed = false;
        setCursor(Cursor.getDefaultCursor());
        repaint();
    }

    private boolean isAnimationsEnabled() {
        return settingsManager == null || (settingsManager.isAnimationsEnabled() && !settingsManager.isEcoMode());
    }

    private void onAnimationTick() {
        long now = System.nanoTime();
        double dt = Math.min(0.08, Math.max(0.0, (now - lastFrameNanos) / 1_000_000_000.0));
        lastFrameNanos = now;

        if (!isShowing()) {
            return;
        }

        boolean anim = isAnimationsEnabled();
        if (anim) {
            ambientTimeSec += dt;
        }

        boolean needsRepaint = anim;

        if (player != null) {
            double targetCol = player.getCol();
            double targetRow = player.getRow();
            if (anim) {
                double lerp = Math.min(1.0, dt * 18.0);
                renderCol += (targetCol - renderCol) * lerp;
                renderRow += (targetRow - renderRow) * lerp;
                if (Math.abs(targetCol - renderCol) < 0.01) renderCol = targetCol;
                if (Math.abs(targetRow - renderRow) < 0.01) renderRow = targetRow;
            } else {
                renderCol = targetCol;
                renderRow = targetRow;
            }
        }

        if (player2 != null) {
            double targetCol2 = player2.getCol();
            double targetRow2 = player2.getRow();
            if (anim) {
                double lerp = Math.min(1.0, dt * 18.0);
                renderCol2 += (targetCol2 - renderCol2) * lerp;
                renderRow2 += (targetRow2 - renderRow2) * lerp;
                if (Math.abs(targetCol2 - renderCol2) < 0.01) renderCol2 = targetCol2;
                if (Math.abs(targetRow2 - renderRow2) < 0.01) renderRow2 = targetRow2;
            } else {
                renderCol2 = targetCol2;
                renderRow2 = targetRow2;
            }
        }

        if (walkPhase > 0.0) {
            walkPhase = Math.max(0.0, walkPhase - dt * 5.0);
            needsRepaint = true;
        }
        if (walkPhase2 > 0.0) {
            walkPhase2 = Math.max(0.0, walkPhase2 - dt * 5.0);
            needsRepaint = true;
        }

        if (introActive) {
            introElapsedSec += dt;
            if (introElapsedSec >= INTRO_DURATION_SEC) {
                introActive = false;
            }
            needsRepaint = true;
        }

        if (victoryActive && victoryElapsedSec < VICTORY_DURATION_SEC) {
            victoryElapsedSec = Math.min(VICTORY_DURATION_SEC, victoryElapsedSec + dt);
            needsRepaint = true;
        }

        effects.update(dt, getWidth(), getHeight(), theme, anim);
        if (effects.hasActiveVictoryParticles()) {
            needsRepaint = true;
        }

        if (needsRepaint) {
            repaint();
        }
    }

    private void installOverlayMouseListeners() {
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (!isOverlayInteractive()) {
                    return;
                }
                boolean overPlay = playAgainBounds.contains(e.getPoint());
                boolean overNew = newMazeBounds.contains(e.getPoint());
                boolean overNext = hasNextLevel && nextLevelBounds.contains(e.getPoint());
                boolean overLevels = levelSelectBounds.contains(e.getPoint());
                if (overPlay != playAgainHovered || overNew != newMazeHovered
                    || overNext != nextLevelHovered || overLevels != levelSelectHovered) {
                    playAgainHovered = overPlay;
                    newMazeHovered = overNew;
                    nextLevelHovered = overNext;
                    levelSelectHovered = overLevels;
                    setCursor((overPlay || overNew || overNext || overLevels)
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (playAgainHovered || newMazeHovered || nextLevelHovered || levelSelectHovered
                    || playAgainPressed || newMazePressed || nextLevelPressed || levelSelectPressed) {
                    playAgainHovered = false;
                    newMazeHovered = false;
                    nextLevelHovered = false;
                    levelSelectHovered = false;
                    playAgainPressed = false;
                    newMazePressed = false;
                    nextLevelPressed = false;
                    levelSelectPressed = false;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (introActive) {
                    dismissLevelIntro();
                    return;
                }
                if (!isOverlayInteractive()) {
                    return;
                }
                playAgainPressed = playAgainBounds.contains(e.getPoint());
                newMazePressed = newMazeBounds.contains(e.getPoint());
                nextLevelPressed = hasNextLevel && nextLevelBounds.contains(e.getPoint());
                levelSelectPressed = levelSelectBounds.contains(e.getPoint());
                if (playAgainPressed || newMazePressed || nextLevelPressed || levelSelectPressed) {
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!isOverlayInteractive()) {
                    return;
                }
                boolean clickPlay = playAgainPressed && playAgainBounds.contains(e.getPoint());
                boolean clickNew = newMazePressed && newMazeBounds.contains(e.getPoint());
                boolean clickNext = hasNextLevel && nextLevelPressed && nextLevelBounds.contains(e.getPoint());
                boolean clickLevels = levelSelectPressed && levelSelectBounds.contains(e.getPoint());
                playAgainPressed = false;
                newMazePressed = false;
                nextLevelPressed = false;
                levelSelectPressed = false;

                if (clickNext && onNextLevelAction != null) {
                    onNextLevelAction.run();
                } else if (clickPlay && onPlayAgainAction != null) {
                    onPlayAgainAction.run();
                } else if (clickLevels && onLevelSelectAction != null) {
                    onLevelSelectAction.run();
                } else if (clickNew && onNewMazeAction != null) {
                    onNewMazeAction.run();
                } else {
                    repaint();
                }
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    private boolean isOverlayInteractive() {
        return victoryActive && victoryElapsedSec >= 0.45;
    }

    private BoardMetrics computeBoardMetrics() {
        int padding = 28;
        int availW = Math.max(100, getWidth() - padding * 2);
        int availH = Math.max(100, getHeight() - padding * 2);
        int rows = maze.getRows();
        int cols = maze.getCols();

        double cellSize = Math.floor(Math.min((double) availW / cols, (double) availH / rows));
        cellSize = Math.max(10, cellSize);

        double boardW = cellSize * cols;
        double boardH = cellSize * rows;
        double originX = Math.floor((getWidth() - boardW) / 2.0);
        double originY = Math.floor((getHeight() - boardH) / 2.0);
        return new BoardMetrics(originX, originY, boardW, boardH, cellSize);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (maze == null) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            effects.paintAmbient(g2);

            BoardMetrics m = computeBoardMetrics();
            paintMazeBoard(g2, m);

            if (introActive) {
                paintLevelIntroOverlay(g2);
            }

            if (victoryActive) {
                paintDestinationGlow(g2, m);
                effects.paintVictoryBurst(g2);
                paintVictoryOverlay(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    private void paintMazeBoard(Graphics2D g2, BoardMetrics m) {
        int rows = maze.getRows();
        int cols = maze.getCols();
        double cellSize = m.cellSize;
        double originX = m.originX;
        double originY = m.originY;

        // Outer subtle theme frame
        g2.setColor(theme.wallHighlight());
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(new Rectangle2D.Double(originX - 2, originY - 2, m.boardW + 4, m.boardH + 4));

        // Cached level-specific procedural floor
        floorRenderer.drawFloor(g2, theme, rows, cols, originX, originY, m.boardW, m.boardH, cellSize);

        // Animated Entrance Beacon at Start cell
        Point start = maze.getStart();
        double startCx = originX + (start.x + 0.5) * cellSize;
        double startCy = originY + (start.y + 0.5) * cellSize;
        double startPulse = 0.78 + 0.22 * Math.sin(ambientTimeSec * 2.8);
        double startR = Math.max(4.0, cellSize * 0.30 * startPulse);
        Color startCol = theme.portalSecondary();
        g2.setColor(new Color(startCol.getRed(), startCol.getGreen(), startCol.getBlue(), 45));
        g2.fill(new Ellipse2D.Double(startCx - startR, startCy - startR, startR * 2.0, startR * 2.0));
        g2.setColor(new Color(startCol.getRed(), startCol.getGreen(), startCol.getBlue(), 150));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new Ellipse2D.Double(startCx - startR, startCy - startR, startR * 2.0, startR * 2.0));

        // Exit Portal with proximity brightness
        Point exit = maze.getExit();
        double exitCx = originX + (exit.x + 0.5) * cellSize;
        double exitCy = originY + (exit.y + 0.5) * cellSize - Math.max(2.0, cellSize * 0.08);
        double proximityBoost = 0.0;
        if (player != null) {
            double dist = Math.hypot(player.getCol() - exit.x, player.getRow() - exit.y);
            proximityBoost = Math.max(0.0, Math.min(1.0, (4.0 - dist) / 4.0));
        }
        PortalRenderer.drawPortal(g2, exitCx, exitCy, cellSize, ambientTimeSec, proximityBoost, theme);

        // Explored cells (if requested by solver)
        if (!exploredCells.isEmpty()) {
            Color exploredColor = new Color(
                theme.portalSecondary().getRed(),
                theme.portalSecondary().getGreen(),
                theme.portalSecondary().getBlue(),
                36
            );
            g2.setColor(exploredColor);
            double inset = Math.max(1.0, cellSize * 0.14);
            double boxSize = Math.max(2.0, cellSize - inset * 2.0);
            for (Point pt : exploredCells) {
                g2.fill(new Rectangle2D.Double(
                    originX + pt.x * cellSize + inset,
                    originY + pt.y * cellSize + inset,
                    boxSize,
                    boxSize
                ));
            }
        }

        // Solution path (if requested)
        if (solutionPath.size() >= 2) {
            Path2D path = new Path2D.Double();
            Point first = solutionPath.get(0);
            path.moveTo(
                originX + (first.x + 0.5) * cellSize,
                originY + (first.y + 0.5) * cellSize
            );
            for (int i = 1; i < solutionPath.size(); i++) {
                Point p = solutionPath.get(i);
                path.lineTo(
                    originX + (p.x + 0.5) * cellSize,
                    originY + (p.y + 0.5) * cellSize
                );
            }
            float pathStroke = Math.max(2.0f, (float) (cellSize * 0.14));
            g2.setColor(new Color(theme.portalPrimary().getRed(), theme.portalPrimary().getGreen(), theme.portalPrimary().getBlue(), 190));
            g2.setStroke(new BasicStroke(pathStroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);
        }

        // Power-up orbs on the floor
        if (!powerUps.isEmpty()) {
            drawPowerUps(g2, originX, originY, cellSize);
        }

        // 3D Wall shadows on floor, then row-by-row walls + characters for true 3D occlusion
        floorRenderer.drawWallShadows(g2, maze, originX, originY, cellSize);
        effects.paintTrails(g2);

        int p1Row = player != null ? (int) Math.round(renderRow) : -1;
        int p2Row = (twoPlayerMode && player2 != null) ? (int) Math.round(renderRow2) : -1;
        int p1Hero = (twoPlayerMode && settingsManager != null) ? settingsManager.getPlayer1Hero() : heroLevel;
        int p2Hero = (twoPlayerMode && settingsManager != null) ? settingsManager.getPlayer2Hero() : (heroLevel % 15) + 1;

        for (int r = 0; r < maze.getRows(); r++) {
            floorRenderer.drawHorizontalTopWallRow(g2, maze, theme, originX, originY, cellSize, r);

            if (player != null && p1Row == r) {
                boolean sameCell = twoPlayerMode && player2 != null
                    && Math.abs(renderCol - renderCol2) < 0.35
                    && Math.abs(renderRow - renderRow2) < 0.35;
                double offset1 = sameCell ? -cellSize * 0.14 : 0.0;
                double px = originX + (renderCol + 0.5) * cellSize + offset1;
                double py = originY + (renderRow + 0.5) * cellSize - Math.max(2.0, cellSize * 0.08);
                CharacterRenderer.drawCharacter(
                    g2,
                    p1Hero,
                    px,
                    py,
                    cellSize,
                    facingDir,
                    ambientTimeSec,
                    walkPhase,
                    victoryActive,
                    theme.playerGlow()
                );
                if (twoPlayerMode) {
                    drawPlayerTag(g2, "P1", px, py - cellSize * 0.38, ACCENT_OLIVE);
                }
            }

            if (twoPlayerMode && player2 != null && p2Row == r) {
                boolean sameCell = player != null
                    && Math.abs(renderCol - renderCol2) < 0.35
                    && Math.abs(renderRow - renderRow2) < 0.35;
                double offset2 = sameCell ? cellSize * 0.14 : 0.0;
                double px2 = originX + (renderCol2 + 0.5) * cellSize + offset2;
                double py2 = originY + (renderRow2 + 0.5) * cellSize - Math.max(2.0, cellSize * 0.08);
                CharacterRenderer.drawCharacter(
                    g2,
                    p2Hero,
                    px2,
                    py2,
                    cellSize,
                    facingDir2,
                    ambientTimeSec,
                    walkPhase2,
                    victoryActive,
                    theme.portalSecondary()
                );
                drawPlayerTag(g2, "P2", px2, py2 - cellSize * 0.38, ACCENT_TERRACOTTA);
            }

            floorRenderer.drawVerticalWallsRow(g2, maze, theme, originX, originY, cellSize, r);
        }
        floorRenderer.drawHorizontalBottomWallRow(g2, maze, theme, originX, originY, cellSize);
    }

    private void drawPowerUps(Graphics2D g2, double originX, double originY, double cellSize) {
        double bob = Math.sin(ambientTimeSec * 4.0) * Math.max(1.5, cellSize * 0.06);
        double orbR = Math.max(4.5, cellSize * 0.21);
        Composite origComp = g2.getComposite();

        for (PowerUp pu : powerUps) {
            double cx = originX + (pu.col() + 0.5) * cellSize;
            double cy = originY + (pu.row() + 0.5) * cellSize - Math.max(2.0, cellSize * 0.08) + bob;
            Color c = pu.type().getColor();

            // Floor shadow
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
            g2.setColor(Color.BLACK);
            g2.fill(new Ellipse2D.Double(cx - orbR * 0.8, cy - bob + orbR * 0.85, orbR * 1.6, orbR * 0.55));

            // Glow aura
            float auraR = (float) (orbR * 1.75);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
            g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(cx, cy),
                auraR,
                new float[] {0.0f, 1.0f},
                new Color[] {c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}
            ));
            g2.fill(new Ellipse2D.Double(cx - auraR, cy - auraR, auraR * 2.0, auraR * 2.0));

            // 3D Sphere
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.98f));
            g2.setPaint(new RadialGradientPaint(
                new Point2D.Double(cx - orbR * 0.3, cy - orbR * 0.3),
                (float) (orbR * 1.3),
                new float[] {0.0f, 0.65f, 1.0f},
                new Color[] {Color.WHITE, c, c.darker().darker()}
            ));
            g2.fill(new Ellipse2D.Double(cx - orbR, cy - orbR, orbR * 2.0, orbR * 2.0));

            // Crisp icon letter inside orb
            g2.setColor(new Color(0x0F, 0x11, 0x13));
            g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(8, (int) (orbR * 1.15))));
            String sym = switch (pu.type()) {
                case WALL_PHASE -> "W";
                case PATH_PULSE -> "P";
                case TIME_FREEZE -> "T";
            };
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(sym, (float) (cx - fm.stringWidth(sym) / 2.0), (float) (cy + fm.getAscent() * 0.38));
        }
        g2.setComposite(origComp);
    }

    private void drawPlayerTag(Graphics2D g2, String tag, double cx, double y, Color color) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(tag) + 6;
        int x = (int) Math.round(cx - w / 2.0);
        int ty = (int) Math.round(y);
        g2.setColor(new Color(0x0F, 0x11, 0x13, 210));
        g2.fillRoundRect(x, ty - 11, w, 13, 4, 4);
        g2.setColor(color);
        g2.drawString(tag, x + 3, ty - 1);
    }

    private void paintLevelIntroOverlay(Graphics2D g2) {
        double alpha;
        if (introElapsedSec < 0.20) {
            alpha = introElapsedSec / 0.20;
        } else if (introElapsedSec > INTRO_DURATION_SEC - 0.35) {
            alpha = (INTRO_DURATION_SEC - introElapsedSec) / 0.35;
        } else {
            alpha = 1.0;
        }
        alpha = clamp01(alpha);
        if (alpha <= 0.0) {
            return;
        }

        Composite orig = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));

        double cardW = Math.min(430, Math.max(320, getWidth() - 80));
        double cardH = 112;
        double cardX = (getWidth() - cardW) / 2.0;
        double cardY = 38;

        g2.setColor(SURFACE_PANEL);
        g2.fill(new RoundRectangle2D.Double(cardX, cardY, cardW, cardH, 8, 8));
        g2.setColor(theme.uiAccent());
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(new RoundRectangle2D.Double(cardX, cardY, cardW, cardH, 8, 8));

        // Character portrait on left
        if (introHero != null) {
            CharacterRenderer.drawPortrait(g2, introLevel, cardX + 46, cardY + cardH / 2.0, 52);
        }

        double textX = cardX + 86;
        g2.setFont(FONT_VICTORY_KICKER);
        g2.setColor(theme.uiAccent());
        g2.drawString(
            "LEVEL " + String.format("%02d", introLevel) + "  ·  " + introDifficultyLabel.toUpperCase(),
            (float) textX,
            (float) (cardY + 32)
        );

        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        g2.setColor(TEXT_IVORY);
        g2.drawString(theme.environmentName(), (float) textX, (float) (cardY + 56));

        g2.setFont(FONT_INTRO_DESC);
        g2.setColor(TEXT_MUTED);
        g2.drawString(theme.description(), (float) textX, (float) (cardY + 78));

        if (introHero != null) {
            g2.setFont(FONT_STAT_LABEL);
            g2.setColor(theme.uiAccent());
            g2.drawString("HERO: " + introHero.name().toUpperCase() + " (" + introHero.title() + ")", (float) textX, (float) (cardY + 96));
        }

        g2.setComposite(orig);
    }

    private void paintDestinationGlow(Graphics2D g2, BoardMetrics m) {
        double progress = clamp01(victoryElapsedSec / 0.70);
        if (progress >= 1.0) {
            return;
        }
        double eased = easeOutCubic(progress);
        float alpha = (float) (1.0 - progress) * 0.78f;

        Point exit = maze.getExit();
        double cx = m.originX + (exit.x + 0.5) * m.cellSize;
        double cy = m.originY + (exit.y + 0.5) * m.cellSize;
        float radius = (float) Math.max(8.0, m.cellSize * (0.65 + eased * 2.5));

        Composite original = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        Color glowColor = theme.portalPrimary();
        RadialGradientPaint glow = new RadialGradientPaint(
            new Point2D.Double(cx, cy),
            radius,
            new float[] {0.0f, 0.55f, 1.0f},
            new Color[] {
                new Color(glowColor.getRed(), glowColor.getGreen(), glowColor.getBlue(), 200),
                new Color(glowColor.getRed(), glowColor.getGreen(), glowColor.getBlue(), 80),
                new Color(glowColor.getRed(), glowColor.getGreen(), glowColor.getBlue(), 0)
            }
        );
        g2.setPaint(glow);
        g2.fill(new Ellipse2D.Double(cx - radius, cy - radius, radius * 2.0, radius * 2.0));

        g2.setColor(glowColor);
        g2.setStroke(new BasicStroke(1.8f));
        double ringRadius = m.cellSize * (0.45 + eased * 1.9);
        g2.draw(new Ellipse2D.Double(cx - ringRadius, cy - ringRadius, ringRadius * 2.0, ringRadius * 2.0));

        g2.setComposite(original);
    }

    private void paintVictoryOverlay(Graphics2D g2) {
        double overlayProgress = clamp01((victoryElapsedSec - 0.22) / 0.45);
        if (overlayProgress <= 0.0) {
            return;
        }
        float easedOverlay = (float) easeOutCubic(overlayProgress);

        Composite originalComp = g2.getComposite();
        AffineTransform originalTx = g2.getTransform();

        // Translucent charcoal backdrop
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.84f * easedOverlay));
        g2.setColor(BG_CHARCOAL);
        g2.fillRect(0, 0, getWidth(), getHeight());

        double contentProgress = clamp01((victoryElapsedSec - 0.34) / 0.48);
        if (contentProgress > 0.0) {
            float contentAlpha = (float) easeOutCubic(contentProgress);
            double scale = 0.92 + 0.08 * contentAlpha;

            double centerX = getWidth() / 2.0;
            double centerY = getHeight() / 2.0;

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, contentAlpha));
            g2.translate(centerX, centerY);
            g2.scale(scale, scale);
            g2.translate(-centerX, -centerY);

            double panelW = Math.min(470, Math.max(360, getWidth() - 56));
            double panelH = 336;
            double panelX = centerX - panelW / 2.0;
            double panelY = centerY - panelH / 2.0;

            g2.setColor(SURFACE_PANEL);
            g2.fill(new RoundRectangle2D.Double(panelX, panelY, panelW, panelH, 8, 8));
            g2.setColor(BORDER_SUBTLE);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new RoundRectangle2D.Double(panelX, panelY, panelW, panelH, 8, 8));

            Color modeAccent = victorySolvedByAI ? ACCENT_TERRACOTTA : theme.uiAccent();
            g2.setColor(modeAccent);
            g2.fill(new Rectangle2D.Double(panelX + 26, panelY + 22, 36, 3));

            // Character Victory Pose on top-right
            CharacterRenderer.drawCharacter(
                g2,
                heroLevel,
                panelX + panelW - 56,
                panelY + 58,
                56,
                Maze.BOTTOM,
                ambientTimeSec,
                0.0,
                true,
                theme.playerGlow()
            );

            // Mode + Level Kicker
            g2.setFont(FONT_VICTORY_KICKER);
            g2.setColor(modeAccent);
            String levelPrefix = completedLevelNumber >= 1
                ? "LEVEL " + String.format("%02d", completedLevelNumber) + "  ·  "
                : "";
            String modeKicker = levelPrefix + (victorySolvedByAI
                ? "AI SOLVER COMPLETED"
                : (twoPlayerMode ? "2-PLAYER RACE VICTORY" : "PLAYER VICTORY"));
            g2.drawString(modeKicker, (float) (panelX + 26), (float) (panelY + 42));

            // Title
            g2.setFont(campaignComplete ? new Font("SansSerif", Font.BOLD, 20) : FONT_VICTORY_TITLE);
            g2.setColor(TEXT_IVORY);
            String titleText = winnerBannerText != null && !winnerBannerText.isBlank()
                ? winnerBannerText
                : (campaignComplete ? "ALL 15 LEVELS COMPLETED" : "MAZE COMPLETED");
            g2.drawString(titleText, (float) (panelX + 26), (float) (panelY + 72));

            // Three-star award row
            paintStarsRow(g2, panelX + 26, panelY + 94, starsEarned);

            // Personal Best comparison badge
            g2.setFont(FONT_STAT_LABEL);
            String pbText;
            Color pbColor;
            if (isNewPersonalBest) {
                pbText = "NEW PERSONAL BEST!";
                pbColor = ACCENT_OLIVE;
            } else if (previousBestScore > 0) {
                pbText = "PERSONAL BEST: " + previousBestScore;
                pbColor = TEXT_MUTED;
            } else {
                pbText = "FIRST RECORD";
                pbColor = TEXT_MUTED;
            }
            g2.setColor(pbColor);
            g2.drawString(pbText, (float) (panelX + 122), (float) (panelY + 104));

            // Hairline divider
            g2.setColor(BORDER_SUBTLE);
            g2.draw(new Line2D.Double(panelX + 26, panelY + 122, panelX + panelW - 26, panelY + 122));

            // Three completion statistics
            double statAreaW = panelW - 52;
            double colW = statAreaW / 3.0;
            double statTopY = panelY + 144;
            String movesLabel = victorySolvedByAI ? "PATH LENGTH" : "MOVES";
            paintStatColumn(g2, panelX + 26, statTopY, "TIME", completionTime, TEXT_IVORY);
            paintStatColumn(g2, panelX + 26 + colW, statTopY, movesLabel, String.valueOf(completionMoves), TEXT_IVORY);
            paintStatColumn(g2, panelX + 26 + colW * 2.0, statTopY, "FINAL SCORE", String.valueOf(completionScore), modeAccent);

            // Action buttons (2 rows if Next Level is available, or clean row + Levels)
            double btnGap = 10;
            double btnH = 36;
            double row1Y = panelY + panelH - 26 - btnH * 2 - 8;
            double row2Y = panelY + panelH - 26 - btnH;

            if (hasNextLevel) {
                double halfW = (statAreaW - btnGap) / 2.0;
                playAgainBounds.setRect(panelX + 26, row1Y, halfW, btnH);
                newMazeBounds.setRect(panelX + 26 + halfW + btnGap, row1Y, halfW, btnH);
                levelSelectBounds.setRect(panelX + 26, row2Y, halfW, btnH);
                nextLevelBounds.setRect(panelX + 26 + halfW + btnGap, row2Y, halfW, btnH);

                paintOverlayButton(g2, playAgainBounds, "REPLAY LEVEL", false, playAgainHovered, playAgainPressed);
                paintOverlayButton(g2, newMazeBounds, "NEW MAZE", false, newMazeHovered, newMazePressed);
                paintOverlayButton(g2, levelSelectBounds, "LEVELS", false, levelSelectHovered, levelSelectPressed);
                paintOverlayButton(g2, nextLevelBounds, "NEXT LEVEL", true, nextLevelHovered, nextLevelPressed);
            } else {
                nextLevelBounds.setRect(0, 0, 0, 0);
                double thirdW = (statAreaW - btnGap * 2) / 3.0;
                playAgainBounds.setRect(panelX + 26, row2Y, thirdW, btnH);
                levelSelectBounds.setRect(panelX + 26 + thirdW + btnGap, row2Y, thirdW, btnH);
                newMazeBounds.setRect(panelX + 26 + (thirdW + btnGap) * 2.0, row2Y, thirdW, btnH);

                paintOverlayButton(g2, playAgainBounds, "REPLAY", false, playAgainHovered, playAgainPressed);
                paintOverlayButton(g2, levelSelectBounds, "LEVELS", false, levelSelectHovered, levelSelectPressed);
                paintOverlayButton(g2, newMazeBounds, "NEW MAZE", true, newMazeHovered, newMazePressed);
            }
        }

        g2.setTransform(originalTx);
        g2.setComposite(originalComp);
    }

    private void paintStarsRow(Graphics2D g2, double x, double y, int earned) {
        for (int i = 0; i < 3; i++) {
            boolean filled = i < earned;
            drawStar(g2, x + 10 + i * 26, y + 4, 9.5, filled ? STAR_GOLD : BORDER_SUBTLE, filled);
        }
    }

    private void drawStar(Graphics2D g2, double cx, double cy, double outerR, Color color, boolean filled) {
        double innerR = outerR * 0.45;
        GeneralPath star = new GeneralPath();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2.0 + i * (Math.PI / 5.0);
            double r = (i % 2 == 0) ? outerR : innerR;
            double sx = cx + Math.cos(angle) * r;
            double sy = cy + Math.sin(angle) * r;
            if (i == 0) {
                star.moveTo(sx, sy);
            } else {
                star.lineTo(sx, sy);
            }
        }
        star.closePath();
        g2.setColor(color);
        if (filled) {
            g2.fill(star);
        } else {
            g2.setStroke(new BasicStroke(1.3f));
            g2.draw(star);
        }
    }

    private void paintStatColumn(Graphics2D g2, double x, double y, String label, String value, Color valueColor) {
        g2.setFont(FONT_STAT_LABEL);
        g2.setColor(TEXT_MUTED);
        g2.drawString(label, (float) x, (float) y);

        g2.setFont(FONT_STAT_VALUE);
        g2.setColor(valueColor);
        g2.drawString(value, (float) x, (float) (y + 24));
    }

    private void paintOverlayButton(
        Graphics2D g2,
        Rectangle2D.Double bounds,
        String text,
        boolean primary,
        boolean hovered,
        boolean pressed
    ) {
        Color fill;
        Color border;
        Color fg;

        if (primary) {
            fill = pressed ? new Color(0x8B, 0xAA, 0x43)
                : hovered ? new Color(0xB4, 0xD3, 0x6B)
                : ACCENT_OLIVE;
            border = fill;
            fg = BG_CHARCOAL;
        } else {
            fill = pressed ? new Color(0x2B, 0x31, 0x36)
                : hovered ? new Color(0x27, 0x2C, 0x30)
                : BG_CHARCOAL;
            border = hovered ? new Color(0x45, 0x4D, 0x54) : BORDER_SUBTLE;
            fg = TEXT_IVORY;
        }

        g2.setColor(fill);
        g2.fill(new RoundRectangle2D.Double(bounds.x, bounds.y, bounds.width, bounds.height, 6, 6));
        g2.setColor(border);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Double(bounds.x, bounds.y, bounds.width, bounds.height, 6, 6));

        g2.setFont(FONT_OVERLAY_BTN);
        g2.setColor(fg);
        FontMetrics fm = g2.getFontMetrics();
        double textX = bounds.x + (bounds.width - fm.stringWidth(text)) / 2.0;
        double textY = bounds.y + (bounds.height - fm.getHeight()) / 2.0 + fm.getAscent();
        g2.drawString(text, (float) textX, (float) textY);
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static double easeOutCubic(double t) {
        double inv = 1.0 - t;
        return 1.0 - inv * inv * inv;
    }

    private record BoardMetrics(double originX, double originY, double boardW, double boardH, double cellSize) {}
}
