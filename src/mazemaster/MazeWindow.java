package mazemaster;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Optional;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

/**
 * Main application window for MAZE MASTER.
 * Implements a restrained dark-charcoal desktop layout with custom Java2D controls.
 */
public class MazeWindow extends JFrame implements GameController.ViewListener {

    private static final Color BG_CHARCOAL = new Color(0x17, 0x1A, 0x1C);
    private static final Color SURFACE_PANEL = new Color(0x1F, 0x23, 0x26);
    private static final Color BORDER_SUBTLE = new Color(0x2D, 0x33, 0x38);
    private static final Color TEXT_IVORY = new Color(0xE8, 0xE5, 0xDC);
    private static final Color TEXT_MUTED = new Color(0x8E, 0x94, 0x99);
    private static final Color ACCENT_OLIVE = new Color(0xA7, 0xC9, 0x57);
    private static final Color ACCENT_TERRACOTTA = new Color(0xD9, 0x82, 0x52);

    private static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 16);
    private static final Font FONT_SUBTITLE = new Font("SansSerif", Font.PLAIN, 11);
    private static final Font FONT_SECTION = new Font("SansSerif", Font.BOLD, 11);
    private static final Font FONT_METRIC_VALUE = new Font("Monospaced", Font.BOLD, 26);
    private static final Font FONT_STATUS = new Font("SansSerif", Font.BOLD, 12);
    private static final Font FONT_BUTTON = new Font("SansSerif", Font.BOLD, 12);
    private static final Font FONT_LEGEND = new Font("SansSerif", Font.PLAIN, 12);

    private final MazePanel mazePanel;
    private final JPanel centerCardPanel;
    private final CardLayout centerCardLayout;
    private final LevelSelectionPanel levelSelectionPanel;
    private final GameController controller;

    private final JLabel timerValueLabel;
    private final JLabel movesValueLabel;
    private final JLabel statusValueLabel;
    private final JLabel levelValueLabel;
    private final JLabel progressCountLabel;
    private final JLabel heroNameLabel;
    private final JLabel heroTitleLabel;
    private final CharacterIconCanvas heroIconCanvas;
    private final JLabel personalBestValueLabel;
    private final JLabel personalBestMetaLabel;
    private final SegmentedDifficultyBar difficultyBar;
    private final TactileButton soundToggleBtn;
    private final TactileButton musicToggleBtn;
    private final TactileButton twoPlayerBtn;
    private final TactileButton namesBtn;
    private final TactileButton pauseBtn;
    private final TactileButton levelsBtn;
    private final JLabel brandTitleLabel;
    private LeaderboardDialog leaderboardDialog;
    private PauseDialog pauseDialog;
    private final StartupIntroOverlay startupIntroOverlay;

    private static final String CARD_GAME = "GAME";
    private static final String CARD_LEVELS = "LEVELS";

    public MazeWindow() {
        super("MAZE MASTER");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(480, 620));
        setPreferredSize(new Dimension(1080, 760));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_CHARCOAL);
        setContentPane(root);

        this.mazePanel = new MazePanel();
        this.timerValueLabel = createMetricValueLabel("00:00");
        this.movesValueLabel = createMetricValueLabel("0");
        this.statusValueLabel = new JLabel("READY");
        this.levelValueLabel = new JLabel("LEVEL 01 · BEGINNER (10x10)");
        this.levelValueLabel.setFont(FONT_STATUS);
        this.levelValueLabel.setForeground(TEXT_IVORY);
        this.levelValueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        this.progressCountLabel = new JLabel("0 / 15 COMPLETED");
        this.progressCountLabel.setFont(FONT_SUBTITLE);
        this.progressCountLabel.setForeground(TEXT_MUTED);
        this.progressCountLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        this.heroNameLabel = new JLabel("Aegis Mk-I");
        this.heroNameLabel.setFont(FONT_STATUS);
        this.heroNameLabel.setForeground(TEXT_IVORY);
        this.heroTitleLabel = new JLabel("Armored Tech Hero");
        this.heroTitleLabel.setFont(FONT_SUBTITLE);
        this.heroTitleLabel.setForeground(TEXT_MUTED);
        this.heroIconCanvas = new CharacterIconCanvas();
        this.soundToggleBtn = new TactileButton("Sound: ON", false);
        this.musicToggleBtn = new TactileButton("Music: ON", false);
        this.twoPlayerBtn = new TactileButton("2P: OFF", false);
        this.namesBtn = new TactileButton("Names", false);
        this.pauseBtn = new TactileButton("Pause", false);
        this.levelsBtn = new TactileButton("Levels (1/" + LevelProgressManager.TOTAL_LEVELS + ")", false);
        this.brandTitleLabel = new JLabel("MAZE MASTER");
        this.personalBestValueLabel = createMetricValueLabel("--");
        this.personalBestValueLabel.setFont(new Font("Monospaced", Font.BOLD, 20));
        this.personalBestValueLabel.setForeground(ACCENT_OLIVE);
        this.personalBestMetaLabel = new JLabel("No completed runs");
        this.personalBestMetaLabel.setFont(FONT_SUBTITLE);
        this.personalBestMetaLabel.setForeground(TEXT_MUTED);
        this.personalBestMetaLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        this.difficultyBar = new SegmentedDifficultyBar();

        this.centerCardLayout = new CardLayout();
        this.centerCardPanel = new JPanel(centerCardLayout);
        this.centerCardPanel.setBackground(BG_CHARCOAL);

        this.controller = new GameController(mazePanel, this);
        updateSoundToggleText();
        updateProgressCountLabel();
        this.levelSelectionPanel = new LevelSelectionPanel(
            controller.getLevelProgressManager(),
            levelNum -> {
                if (controller.selectLevel(levelNum)) {
                    showMazeView();
                }
            },
            this::showMazeView
        );

        centerCardPanel.add(mazePanel, CARD_GAME);
        centerCardPanel.add(levelSelectionPanel, CARD_LEVELS);

        root.add(createHeaderBar(), BorderLayout.NORTH);
        root.add(centerCardPanel, BorderLayout.CENTER);
        root.add(createSidebarPanel(), BorderLayout.EAST);

        difficultyBar.setSelected(controller.getDifficulty());
        difficultyBar.setOnSelect(diff -> {
            controller.setDifficulty(diff);
            showMazeView();
        });

        installKeyBindings(root);

        pack();
        setLocationRelativeTo(null);

        this.startupIntroOverlay = new StartupIntroOverlay(() -> {
            controller.getSettingsManager().setIntroSeen(true);
            root.requestFocusInWindow();
        });
        setGlassPane(startupIntroOverlay);
        if (!controller.getSettingsManager().isIntroSeen()) {
            javax.swing.SwingUtilities.invokeLater(this::startStartupIntro);
        }
    }

    public void startStartupIntro() {
        controller.getSettingsManager().playIntroSound();
        startupIntroOverlay.start();
    }

    private void showMazeView() {
        centerCardLayout.show(centerCardPanel, CARD_GAME);
    }

    private void showLevelsView() {
        levelSelectionPanel.refresh(controller.getCurrentLevel());
        centerCardLayout.show(centerCardPanel, CARD_LEVELS);
    }

    private JPanel createHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SURFACE_PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SUBTLE),
            BorderFactory.createEmptyBorder(14, 24, 14, 24)
        ));

        brandTitleLabel.setText(controller.getSettingsManager().getGameName());
        setTitle(controller.getSettingsManager().getGameName());

        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));

        brandTitleLabel.setFont(FONT_TITLE);
        brandTitleLabel.setForeground(TEXT_IVORY);

        JLabel subtitle = new JLabel("PRECISION LABYRINTH");
        subtitle.setFont(FONT_SUBTITLE);
        subtitle.setForeground(TEXT_MUTED);

        brandBox.add(brandTitleLabel);
        brandBox.add(Box.createVerticalStrut(2));
        brandBox.add(subtitle);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightControls.setOpaque(false);

        JLabel diffLabel = new JLabel("FREE PLAY");
        diffLabel.setFont(FONT_SECTION);
        diffLabel.setForeground(TEXT_MUTED);

        levelsBtn.setPreferredSize(new Dimension(108, 32));
        levelsBtn.addActionListener(e -> showLevelsView());

        soundToggleBtn.setPreferredSize(new Dimension(88, 32));
        soundToggleBtn.addActionListener(e -> {
            SettingsManager sm = controller.getSettingsManager();
            sm.setSoundEnabled(!sm.isSoundEnabled());
            updateSoundToggleText();
        });

        musicToggleBtn.setPreferredSize(new Dimension(88, 32));
        musicToggleBtn.addActionListener(e -> {
            SettingsManager sm = controller.getSettingsManager();
            sm.setMusicEnabled(!sm.isMusicEnabled());
            updateSoundToggleText();
        });

        twoPlayerBtn.setPreferredSize(new Dimension(74, 32));
        twoPlayerBtn.addActionListener(e -> {
            boolean next = !controller.isTwoPlayerMode();
            if (next) {
                openNamesDialog();
            }
            controller.setTwoPlayerMode(next);
            twoPlayerBtn.setText(next ? "2P: ON" : "2P: OFF");
            namesBtn.setVisible(next);
            rightControls.revalidate();
            rightControls.repaint();
        });

        namesBtn.setPreferredSize(new Dimension(68, 32));
        namesBtn.setVisible(controller.isTwoPlayerMode());
        namesBtn.addActionListener(e -> openNamesDialog());

        pauseBtn.setPreferredSize(new Dimension(72, 32));
        pauseBtn.addActionListener(e -> controller.togglePause());

        rightControls.add(pauseBtn);
        rightControls.add(soundToggleBtn);
        rightControls.add(musicToggleBtn);
        rightControls.add(twoPlayerBtn);
        rightControls.add(namesBtn);
        rightControls.add(levelsBtn);
        rightControls.add(Box.createHorizontalStrut(6));
        rightControls.add(diffLabel);
        rightControls.add(difficultyBar);

        header.add(brandBox, BorderLayout.WEST);
        header.add(rightControls, BorderLayout.EAST);
        return header;
    }

    private JPanel createSidebarPanel() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(270, 0));
        sidebar.setBackground(SURFACE_PANEL);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER_SUBTLE),
            BorderFactory.createEmptyBorder(24, 22, 24, 22)
        ));

        // Telemetry grid: Timer & Moves
        JPanel metricsGrid = new JPanel(new GridLayout(1, 2, 12, 0));
        metricsGrid.setOpaque(false);
        metricsGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        metricsGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        metricsGrid.add(createMetricBlock("TIME", timerValueLabel));
        metricsGrid.add(createMetricBlock("MOVES", movesValueLabel));

        sidebar.add(metricsGrid);
        sidebar.add(Box.createVerticalStrut(20));
        sidebar.add(createDivider());
        sidebar.add(Box.createVerticalStrut(18));

        // Active Hero card
        JPanel heroCard = new JPanel(new BorderLayout(10, 0));
        heroCard.setOpaque(false);
        heroCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        heroCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel heroText = new JPanel();
        heroText.setOpaque(false);
        heroText.setLayout(new BoxLayout(heroText, BoxLayout.Y_AXIS));
        heroText.add(heroNameLabel);
        heroText.add(Box.createVerticalStrut(2));
        heroText.add(heroTitleLabel);

        heroCard.add(heroIconCanvas, BorderLayout.WEST);
        heroCard.add(heroText, BorderLayout.CENTER);

        sidebar.add(createSectionLabel("ACTIVE HERO"));
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(heroCard);
        sidebar.add(Box.createVerticalStrut(14));

        // Active Level / Mode + Progress
        sidebar.add(createSectionLabel("ACTIVE MODE"));
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(levelValueLabel);
        sidebar.add(Box.createVerticalStrut(2));
        sidebar.add(progressCountLabel);
        sidebar.add(Box.createVerticalStrut(14));

        JLabel statusCaption = createSectionLabel("SESSION STATUS");
        statusValueLabel.setFont(FONT_STATUS);
        statusValueLabel.setForeground(TEXT_IVORY);
        statusValueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(statusCaption);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(statusValueLabel);
        sidebar.add(Box.createVerticalStrut(18));
        sidebar.add(createDivider());
        sidebar.add(Box.createVerticalStrut(18));

        // Personal Best summary
        sidebar.add(createSectionLabel("PERSONAL BEST"));
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(personalBestValueLabel);
        sidebar.add(Box.createVerticalStrut(2));
        sidebar.add(personalBestMetaLabel);
        sidebar.add(Box.createVerticalStrut(18));
        sidebar.add(createDivider());
        sidebar.add(Box.createVerticalStrut(18));

        // Algorithms
        sidebar.add(createSectionLabel("ALGORITHMS"));
        sidebar.add(Box.createVerticalStrut(8));

        JPanel algoRow = new JPanel(new GridLayout(1, 2, 8, 0));
        algoRow.setOpaque(false);
        algoRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        algoRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        TactileButton genAlgoBtn = new TactileButton("Gen: " + controller.getGenerationAlgorithm().getLabel(), false);
        genAlgoBtn.addActionListener(e -> {
            MazeGenerator.Algorithm[] vals = MazeGenerator.Algorithm.values();
            MazeGenerator.Algorithm next = vals[(controller.getGenerationAlgorithm().ordinal() + 1) % vals.length];
            controller.setGenerationAlgorithm(next);
            genAlgoBtn.setText("Gen: " + next.getLabel());
            controller.startNewMaze();
        });

        TactileButton solveAlgoBtn = new TactileButton("Solve: " + controller.getSolverAlgorithm().getLabel(), false);
        solveAlgoBtn.addActionListener(e -> {
            MazeSolver.Algorithm[] vals = MazeSolver.Algorithm.values();
            MazeSolver.Algorithm next = vals[(controller.getSolverAlgorithm().ordinal() + 1) % vals.length];
            controller.setSolverAlgorithm(next);
            solveAlgoBtn.setText("Solve: " + next.getLabel());
        });

        algoRow.add(genAlgoBtn);
        algoRow.add(solveAlgoBtn);
        sidebar.add(algoRow);
        sidebar.add(Box.createVerticalStrut(14));

        // Actions
        JLabel actionsCaption = createSectionLabel("CONTROLS");
        sidebar.add(actionsCaption);
        sidebar.add(Box.createVerticalStrut(10));

        TactileButton newMazeBtn = new TactileButton("New Maze", true);
        newMazeBtn.addActionListener(e -> controller.startNewMaze());

        TactileButton solveBtn = new TactileButton("Solve Maze", false);
        solveBtn.addActionListener(e -> controller.solveMaze());

        TactileButton resetBtn = new TactileButton("Reset", false);
        resetBtn.addActionListener(e -> controller.resetCurrentMaze());

        TactileButton leaderboardBtn = new TactileButton("Leaderboard", false);
        leaderboardBtn.addActionListener(e -> openLeaderboardDialog());

        sidebar.add(newMazeBtn);
        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(solveBtn);
        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(resetBtn);
        sidebar.add(Box.createVerticalStrut(10));
        sidebar.add(leaderboardBtn);
        sidebar.add(Box.createVerticalStrut(10));

        // On-screen Touch / Mouse D-Pad
        JPanel dpadRow = new JPanel(new GridLayout(1, 4, 6, 0));
        dpadRow.setOpaque(false);
        dpadRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        dpadRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        TactileButton leftBtn = new TactileButton("<", false);
        TactileButton upBtn = new TactileButton("^", false);
        TactileButton downBtn = new TactileButton("v", false);
        TactileButton rightBtn = new TactileButton(">", false);
        leftBtn.addActionListener(e -> controller.movePlayer1(Maze.LEFT));
        upBtn.addActionListener(e -> controller.movePlayer1(Maze.TOP));
        downBtn.addActionListener(e -> controller.movePlayer1(Maze.BOTTOM));
        rightBtn.addActionListener(e -> controller.movePlayer1(Maze.RIGHT));
        dpadRow.add(leftBtn);
        dpadRow.add(upBtn);
        dpadRow.add(downBtn);
        dpadRow.add(rightBtn);
        sidebar.add(dpadRow);

        sidebar.add(Box.createVerticalGlue());
        sidebar.add(createDivider());
        sidebar.add(Box.createVerticalStrut(16));

        // Legend
        sidebar.add(createSectionLabel("KEYBINDINGS"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(createLegendRow("Move", "WASD / Arrows"));
        sidebar.add(Box.createVerticalStrut(5));
        sidebar.add(createLegendRow("Reset", "R"));
        sidebar.add(Box.createVerticalStrut(5));
        sidebar.add(createLegendRow("New Maze", "N"));
        sidebar.add(Box.createVerticalStrut(5));
        sidebar.add(createLegendRow("Pause", "P / Esc"));

        return sidebar;
    }

    private JPanel createMetricBlock(String title, JLabel valueLabel) {
        JPanel block = new JPanel();
        block.setOpaque(false);
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.add(createSectionLabel(title));
        block.add(Box.createVerticalStrut(4));
        block.add(valueLabel);
        return block;
    }

    private JLabel createMetricValueLabel(String initialText) {
        JLabel label = new JLabel(initialText);
        label.setFont(FONT_METRIC_VALUE);
        label.setForeground(TEXT_IVORY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JLabel createSectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SECTION);
        label.setForeground(TEXT_MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JPanel createDivider() {
        JPanel divider = new JPanel();
        divider.setBackground(BORDER_SUBTLE);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        divider.setPreferredSize(new Dimension(1, 1));
        divider.setAlignmentX(Component.LEFT_ALIGNMENT);
        return divider;
    }

    private JPanel createLegendRow(String action, String key) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel actionLabel = new JLabel(action);
        actionLabel.setFont(FONT_LEGEND);
        actionLabel.setForeground(TEXT_MUTED);

        JLabel keyLabel = new JLabel(key, SwingConstants.RIGHT);
        keyLabel.setFont(FONT_LEGEND);
        keyLabel.setForeground(TEXT_IVORY);

        row.add(actionLabel, BorderLayout.WEST);
        row.add(keyLabel, BorderLayout.EAST);
        return row;
    }

    private void installKeyBindings(JComponent root) {
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "p2Up", () -> controller.movePlayer2(Maze.TOP));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_W, 0), "p1Up", () -> controller.movePlayer1(Maze.TOP));

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "p2Right", () -> controller.movePlayer2(Maze.RIGHT));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_D, 0), "p1Right", () -> controller.movePlayer1(Maze.RIGHT));

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "p2Down", () -> controller.movePlayer2(Maze.BOTTOM));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_S, 0), "p1Down", () -> controller.movePlayer1(Maze.BOTTOM));

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "p2Left", () -> controller.movePlayer2(Maze.LEFT));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_A, 0), "p1Left", () -> controller.movePlayer1(Maze.LEFT));

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "resetMaze", controller::resetCurrentMaze);
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_N, 0), "newMaze", controller::startNewMaze);
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_P, 0), "pauseMaze", controller::togglePause);
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "pauseMaze", controller::togglePause);
    }

    private void bindKey(InputMap im, ActionMap am, KeyStroke keyStroke, String name, Runnable action) {
        im.put(keyStroke, name);
        am.put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    @Override
    public void onTimeUpdated(String formattedTime) {
        timerValueLabel.setText(formattedTime);
    }

    @Override
    public void onMovesUpdated(int moves) {
        movesValueLabel.setText(String.valueOf(moves));
    }

    @Override
    public void onStatusUpdated(String status, boolean solved) {
        statusValueLabel.setText(status);
        statusValueLabel.setForeground(solved ? ACCENT_OLIVE : ("SOLVING".equals(status) ? ACCENT_TERRACOTTA : TEXT_IVORY));
    }

    @Override
    public void onDifficultyUpdated(Maze.Difficulty difficulty) {
        difficultyBar.setSelected(difficulty);
    }

    @Override
    public void onLevelChanged(
        int levelNumber,
        String levelLabel,
        MazeThemeManager.MazeTheme theme,
        CharacterRenderer.CharacterProfile hero
    ) {
        levelValueLabel.setText(levelLabel);
        if (theme != null) {
            levelValueLabel.setForeground(theme.uiAccent());
        } else {
            levelValueLabel.setForeground(TEXT_IVORY);
        }
        if (hero != null) {
            heroNameLabel.setText(hero.name());
            heroTitleLabel.setText(hero.title());
            heroIconCanvas.setHeroLevel(hero.levelNumber());
        }
        if (levelSelectionPanel != null) {
            levelSelectionPanel.refresh(levelNumber);
        }
    }

    @Override
    public void onLevelProgressUpdated() {
        updateProgressCountLabel();
        if (levelSelectionPanel != null) {
            levelSelectionPanel.refresh(controller.getCurrentLevel());
        }
    }

    @Override
    public void onPauseStateChanged(boolean paused) {
        if (paused) {
            if (pauseDialog == null) {
                pauseDialog = new PauseDialog(this, controller, () -> {
                updateSoundToggleText();
                mazePanel.applyDeviceOptimization();
            }, this::showLevelsView, this::startStartupIntro);
            }
            pauseDialog.syncSettings();
            pauseDialog.setLocationRelativeTo(this);
            pauseDialog.setVisible(true);
        } else if (pauseDialog != null && pauseDialog.isVisible()) {
            pauseDialog.setVisible(false);
        }
    }

    @Override
    public void onReturnToLevelSelectionRequested() {
        showLevelsView();
    }

    private void updateSoundToggleText() {
        if (controller != null) {
            SettingsManager sm = controller.getSettingsManager();
            soundToggleBtn.setText(sm.isSoundEnabled() ? "Sound: ON" : "Sound: OFF");
            musicToggleBtn.setText(sm.isMusicEnabled() ? "Music: ON" : "Music: OFF");
        }
    }

    private void updateProgressCountLabel() {
        if (controller != null) {
            LevelProgressManager pm = controller.getLevelProgressManager();
            int done = pm.getCompletedCount();
            int unlocked = pm.getHighestUnlockedLevel();
            progressCountLabel.setText(done + "/" + LevelProgressManager.TOTAL_LEVELS + " COMPLETED");
            levelsBtn.setText("Levels (" + unlocked + "/" + LevelProgressManager.TOTAL_LEVELS + ")");
        }
    }

    @Override
    public void onLeaderboardUpdated(
        List<LeaderboardManager.ScoreRecord> playerRecords,
        List<LeaderboardManager.ScoreRecord> aiRecords,
        Optional<LeaderboardManager.ScoreRecord> playerBest
    ) {
        if (playerBest.isPresent()) {
            LeaderboardManager.ScoreRecord pb = playerBest.get();
            personalBestValueLabel.setText(String.valueOf(pb.getScore()));
            personalBestMetaLabel.setText(pb.getFormattedTime() + "  ·  " + pb.getMoves() + " moves");
        } else {
            personalBestValueLabel.setText("--");
            personalBestMetaLabel.setText("No completed runs");
        }
        if (leaderboardDialog != null && leaderboardDialog.isVisible()) {
            leaderboardDialog.refreshActiveCategory();
        }
    }

    private void openNamesDialog() {
        SettingsManager sm = controller.getSettingsManager();
        JDialog dialog = new JDialog(this, "Game, Players & Characters", true);
        dialog.setResizable(false);

        JPanel panel = new JPanel();
        panel.setBackground(SURFACE_PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
            BorderFactory.createEmptyBorder(18, 22, 18, 22)
        ));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        String[] heroChoices = new String[15];
        for (int i = 1; i <= 15; i++) {
            CharacterRenderer.CharacterProfile prof = CharacterRenderer.getProfileForLevel(i);
            heroChoices[i - 1] = String.format("%02d · %s (%s)", i, prof.name(), prof.title());
        }

        javax.swing.JTextField gameField = createStyledField(sm.getGameName());
        javax.swing.JTextField p1Field = createStyledField(sm.getPlayer1Name());
        javax.swing.JComboBox<String> p1HeroBox = createStyledCombo(heroChoices, sm.getPlayer1Hero() - 1);
        javax.swing.JTextField p2Field = createStyledField(sm.getPlayer2Name());
        javax.swing.JComboBox<String> p2HeroBox = createStyledCombo(heroChoices, sm.getPlayer2Hero() - 1);

        panel.add(createSectionLabel("GAME NAME"));
        panel.add(Box.createVerticalStrut(4));
        panel.add(gameField);
        panel.add(Box.createVerticalStrut(12));

        panel.add(createSectionLabel("PLAYER 1 NAME (WASD)"));
        panel.add(Box.createVerticalStrut(4));
        panel.add(p1Field);
        panel.add(Box.createVerticalStrut(6));
        panel.add(createSectionLabel("PLAYER 1 CHARACTER"));
        panel.add(Box.createVerticalStrut(4));
        panel.add(p1HeroBox);
        panel.add(Box.createVerticalStrut(12));

        panel.add(createSectionLabel("PLAYER 2 NAME (ARROW KEYS)"));
        panel.add(Box.createVerticalStrut(4));
        panel.add(p2Field);
        panel.add(Box.createVerticalStrut(6));
        panel.add(createSectionLabel("PLAYER 2 CHARACTER"));
        panel.add(Box.createVerticalStrut(4));
        panel.add(p2HeroBox);
        panel.add(Box.createVerticalStrut(16));

        TactileButton saveBtn = new TactileButton("Save & Apply", true);
        saveBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        saveBtn.addActionListener(e -> {
            sm.setGameName(gameField.getText());
            sm.setPlayer1Name(p1Field.getText());
            sm.setPlayer2Name(p2Field.getText());
            sm.setPlayer1Hero(p1HeroBox.getSelectedIndex() + 1);
            sm.setPlayer2Hero(p2HeroBox.getSelectedIndex() + 1);
            brandTitleLabel.setText(sm.getGameName());
            setTitle(sm.getGameName());
            mazePanel.repaint();
            dialog.dispose();
        });
        panel.add(saveBtn);

        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private javax.swing.JComboBox<String> createStyledCombo(String[] items, int selectedIndex) {
        javax.swing.JComboBox<String> box = new javax.swing.JComboBox<>(items);
        if (selectedIndex >= 0 && selectedIndex < items.length) {
            box.setSelectedIndex(selectedIndex);
        }
        box.setBackground(BG_CHARCOAL);
        box.setForeground(TEXT_IVORY);
        box.setFont(FONT_STATUS);
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        return box;
    }

    private javax.swing.JTextField createStyledField(String initial) {
        javax.swing.JTextField field = new javax.swing.JTextField(initial, 20);
        field.setBackground(BG_CHARCOAL);
        field.setForeground(TEXT_IVORY);
        field.setCaretColor(ACCENT_OLIVE);
        field.setFont(FONT_STATUS);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }

    private void openLeaderboardDialog() {
        if (leaderboardDialog == null) {
            leaderboardDialog = new LeaderboardDialog(this, controller);
        }
        leaderboardDialog.refreshActiveCategory();
        leaderboardDialog.setLocationRelativeTo(this);
        leaderboardDialog.setVisible(true);
    }

    /**
     * Restrained charcoal modal displaying independent Top 5 Player and AI leaderboards.
     */
    private static class LeaderboardDialog extends JDialog {

        private final GameController controller;
        private final JPanel tableContainer;
        private final CategoryTabBar categoryTabBar;
        private LeaderboardManager.Category activeCategory = LeaderboardManager.Category.PLAYER;

        LeaderboardDialog(JFrame owner, GameController controller) {
            super(owner, "MAZE MASTER — LEADERBOARD", true);
            this.controller = controller;

            setSize(540, 460);
            setResizable(false);

            JPanel root = new JPanel(new BorderLayout());
            root.setBackground(BG_CHARCOAL);
            root.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
            setContentPane(root);

            // Header + Category Tabs
            JPanel topArea = new JPanel();
            topArea.setOpaque(false);
            topArea.setLayout(new BoxLayout(topArea, BoxLayout.Y_AXIS));
            topArea.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));

            JLabel kicker = new JLabel("HALL OF RECORDS");
            kicker.setFont(FONT_SECTION);
            kicker.setForeground(ACCENT_OLIVE);
            kicker.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel title = new JLabel("TOP 5 LEADERBOARD");
            title.setFont(new Font("SansSerif", Font.BOLD, 20));
            title.setForeground(TEXT_IVORY);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);

            categoryTabBar = new CategoryTabBar();
            categoryTabBar.setAlignmentX(Component.LEFT_ALIGNMENT);
            categoryTabBar.setOnSelect(category -> {
                activeCategory = category;
                refreshActiveCategory();
            });

            topArea.add(kicker);
            topArea.add(Box.createVerticalStrut(2));
            topArea.add(title);
            topArea.add(Box.createVerticalStrut(14));
            topArea.add(categoryTabBar);

            root.add(topArea, BorderLayout.NORTH);

            // Table surface
            tableContainer = new JPanel();
            tableContainer.setLayout(new BoxLayout(tableContainer, BoxLayout.Y_AXIS));
            tableContainer.setBackground(SURFACE_PANEL);
            tableContainer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
            ));
            root.add(tableContainer, BorderLayout.CENTER);

            // Footer buttons
            JPanel footer = new JPanel(new BorderLayout());
            footer.setOpaque(false);
            footer.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

            TactileButton resetBtn = new TactileButton("Reset Records", false);
            resetBtn.setPreferredSize(new Dimension(150, 36));
            resetBtn.addActionListener(e -> confirmAndReset());

            TactileButton closeBtn = new TactileButton("Close", true);
            closeBtn.setPreferredSize(new Dimension(110, 36));
            closeBtn.addActionListener(e -> setVisible(false));

            footer.add(resetBtn, BorderLayout.WEST);
            footer.add(closeBtn, BorderLayout.EAST);
            root.add(footer, BorderLayout.SOUTH);
        }

        void refreshActiveCategory() {
            List<LeaderboardManager.ScoreRecord> records = controller.getLeaderboardRecords(activeCategory);
            boolean isAI = activeCategory == LeaderboardManager.Category.AI;

            tableContainer.removeAll();
            tableContainer.add(createRow("RANK", "TIME", isAI ? "PATH LENGTH" : "MOVES", "SCORE", true, false, isAI));
            tableContainer.add(Box.createVerticalStrut(6));

            if (records.isEmpty()) {
                JPanel emptyPanel = new JPanel(new BorderLayout());
                emptyPanel.setOpaque(false);
                emptyPanel.setBorder(BorderFactory.createEmptyBorder(48, 0, 48, 0));
                String msg = isAI
                    ? "Run Solve Maze to record the first AI solver benchmark."
                    : "Complete a maze manually to record your first personal best.";
                JLabel emptyLabel = new JLabel(msg, SwingConstants.CENTER);
                emptyLabel.setFont(FONT_LEGEND);
                emptyLabel.setForeground(TEXT_MUTED);
                emptyPanel.add(emptyLabel, BorderLayout.CENTER);
                tableContainer.add(emptyPanel);
            } else {
                for (int i = 0; i < records.size(); i++) {
                    LeaderboardManager.ScoreRecord r = records.get(i);
                    boolean isBest = (i == 0);
                    String rankText = isBest ? "#1  BEST" : "#" + (i + 1);
                    tableContainer.add(createRow(
                        rankText,
                        r.getFormattedTime(),
                        String.valueOf(r.getMoves()),
                        String.valueOf(r.getScore()),
                        false,
                        isBest,
                        isAI
                    ));
                    if (i < records.size() - 1) {
                        tableContainer.add(Box.createVerticalStrut(4));
                    }
                }
            }
            tableContainer.revalidate();
            tableContainer.repaint();
        }

        private JPanel createRow(
            String rank,
            String time,
            String moves,
            String score,
            boolean isHeader,
            boolean isBest,
            boolean isAI
        ) {
            JPanel row = new JPanel(new GridLayout(1, 4, 8, 0));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, isHeader ? 26 : 38));
            row.setPreferredSize(new Dimension(460, isHeader ? 26 : 38));

            Color bestAccent = isAI ? ACCENT_TERRACOTTA : ACCENT_OLIVE;

            if (isBest) {
                row.setBackground(isAI ? new Color(0x2B, 0x24, 0x20) : new Color(0x25, 0x2B, 0x22));
                row.setOpaque(true);
                row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 3, 0, 0, bestAccent),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
                ));
            } else {
                row.setOpaque(false);
                row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, isHeader ? 1 : 0, 0, BORDER_SUBTLE),
                    BorderFactory.createEmptyBorder(0, 13, 0, 10)
                ));
            }

            Font font = isHeader ? FONT_SECTION : (isBest ? new Font("Monospaced", Font.BOLD, 13) : new Font("Monospaced", Font.PLAIN, 13));
            Color fg = isHeader ? TEXT_MUTED : (isBest ? bestAccent : TEXT_IVORY);

            row.add(makeCellLabel(rank, font, fg, SwingConstants.LEFT));
            row.add(makeCellLabel(time, font, fg, SwingConstants.CENTER));
            row.add(makeCellLabel(moves, font, fg, SwingConstants.CENTER));
            row.add(makeCellLabel(score, font, isHeader ? TEXT_MUTED : fg, SwingConstants.RIGHT));
            return row;
        }

        private JLabel makeCellLabel(String text, Font font, Color color, int align) {
            JLabel lbl = new JLabel(text, align);
            lbl.setFont(font);
            lbl.setForeground(color);
            return lbl;
        }

        private void confirmAndReset() {
            if (controller.getLeaderboardRecords(activeCategory).isEmpty()) {
                return;
            }
            UIManager.put("OptionPane.background", SURFACE_PANEL);
            UIManager.put("Panel.background", SURFACE_PANEL);
            UIManager.put("OptionPane.messageForeground", TEXT_IVORY);
            int choice = JOptionPane.showConfirmDialog(
                this,
                "Clear all saved " + activeCategory.getDisplayName() + "?",
                "Reset " + activeCategory.getDisplayName(),
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            );
            if (choice == JOptionPane.YES_OPTION) {
                controller.resetLeaderboardCategory(activeCategory);
                refreshActiveCategory();
            }
        }

        /**
         * Custom Java2D segmented tab bar switching between PLAYER RECORDS and AI RECORDS.
         */
        private static class CategoryTabBar extends JPanel {

            private LeaderboardManager.Category selected = LeaderboardManager.Category.PLAYER;
            private LeaderboardManager.Category hovered = null;
            private java.util.function.Consumer<LeaderboardManager.Category> onSelect;

            CategoryTabBar() {
                setOpaque(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
                setPreferredSize(new Dimension(492, 36));

                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        LeaderboardManager.Category hit = hitTest(e.getX());
                        if (hit != null && hit != selected) {
                            selected = hit;
                            repaint();
                            if (onSelect != null) {
                                onSelect.accept(hit);
                            }
                        }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = null;
                        repaint();
                    }
                });

                addMouseMotionListener(new MouseAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        LeaderboardManager.Category hit = hitTest(e.getX());
                        if (hit != hovered) {
                            hovered = hit;
                            repaint();
                        }
                    }
                });
            }

            void setOnSelect(java.util.function.Consumer<LeaderboardManager.Category> onSelect) {
                this.onSelect = onSelect;
            }

            private LeaderboardManager.Category hitTest(int x) {
                LeaderboardManager.Category[] values = LeaderboardManager.Category.values();
                int segW = getWidth() / values.length;
                int idx = Math.max(0, Math.min(values.length - 1, x / Math.max(1, segW)));
                return values[idx];
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                    int w = getWidth();
                    int h = getHeight();
                    LeaderboardManager.Category[] values = LeaderboardManager.Category.values();
                    int segW = w / values.length;

                    g2.setColor(SURFACE_PANEL);
                    g2.fillRoundRect(0, 0, w - 1, h - 1, 6, 6);

                    g2.setFont(FONT_BUTTON);
                    FontMetrics fm = g2.getFontMetrics();

                    for (int i = 0; i < values.length; i++) {
                        LeaderboardManager.Category c = values[i];
                        int sx = i * segW;
                        int sw = (i == values.length - 1) ? (w - sx - 1) : segW;

                        if (c == selected) {
                            Color accent = c == LeaderboardManager.Category.AI ? ACCENT_TERRACOTTA : ACCENT_OLIVE;
                            g2.setColor(accent);
                            g2.fillRoundRect(sx + 2, 2, sw - 4, h - 5, 4, 4);
                            g2.setColor(BG_CHARCOAL);
                        } else {
                            if (c == hovered) {
                                g2.setColor(new Color(0x27, 0x2C, 0x30));
                                g2.fillRoundRect(sx + 2, 2, sw - 4, h - 5, 4, 4);
                            }
                            g2.setColor(TEXT_MUTED);
                        }

                        String label = c.getDisplayName();
                        int tx = sx + (sw - fm.stringWidth(label)) / 2;
                        int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
                        g2.drawString(label, tx, ty);
                    }

                    g2.setColor(BORDER_SUBTLE);
                    g2.drawRoundRect(0, 0, w - 1, h - 1, 6, 6);
                } finally {
                    g2.dispose();
                }
            }
        }
    }

    /**
     * Custom Java2D-rendered flat tactile button with subtle hover and press states.
     */
    private static class TactileButton extends JButton {

        private final boolean primary;
        private boolean hovered;
        private boolean pressed;

        TactileButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setFont(FONT_BUTTON);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setPreferredSize(new Dimension(220, 38));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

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
                        : new Color(0x1B, 0x1E, 0x21);
                    border = hovered ? new Color(0x45, 0x4D, 0x54) : BORDER_SUBTLE;
                    fg = TEXT_IVORY;
                }

                g2.setColor(fill);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 6, 6);

                g2.setColor(border);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 6, 6);

                g2.setFont(getFont());
                g2.setColor(fg);
                FontMetrics fm = g2.getFontMetrics();
                int textX = (w - fm.stringWidth(getText())) / 2;
                int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), textX, textY);
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Custom Java2D segmented difficulty selector for Easy / Medium / Hard.
     */
    private static class SegmentedDifficultyBar extends JPanel {

        private Maze.Difficulty selected = Maze.Difficulty.MEDIUM;
        private Maze.Difficulty hovered = null;
        private java.util.function.Consumer<Maze.Difficulty> onSelect;

        SegmentedDifficultyBar() {
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(228, 32));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    Maze.Difficulty hit = hitTest(e.getX());
                    if (hit != null && hit != selected) {
                        selected = hit;
                        repaint();
                        if (onSelect != null) {
                            onSelect.accept(hit);
                        }
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = null;
                    repaint();
                }
            });

            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    Maze.Difficulty hit = hitTest(e.getX());
                    if (hit != hovered) {
                        hovered = hit;
                        repaint();
                    }
                }
            });
        }

        void setSelected(Maze.Difficulty difficulty) {
            this.selected = difficulty;
            repaint();
        }

        void setOnSelect(java.util.function.Consumer<Maze.Difficulty> onSelect) {
            this.onSelect = onSelect;
        }

        private Maze.Difficulty hitTest(int x) {
            Maze.Difficulty[] values = Maze.Difficulty.values();
            int segW = getWidth() / values.length;
            int idx = Math.max(0, Math.min(values.length - 1, x / Math.max(1, segW)));
            return values[idx];
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                Maze.Difficulty[] values = Maze.Difficulty.values();
                int segW = w / values.length;

                g2.setColor(BG_CHARCOAL);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 6, 6);

                g2.setFont(FONT_BUTTON);
                FontMetrics fm = g2.getFontMetrics();

                for (int i = 0; i < values.length; i++) {
                    Maze.Difficulty d = values[i];
                    int sx = i * segW;
                    int sw = (i == values.length - 1) ? (w - sx - 1) : segW;

                    if (d == selected) {
                        g2.setColor(ACCENT_OLIVE);
                        g2.fillRoundRect(sx + 2, 2, sw - 4, h - 5, 4, 4);
                        g2.setColor(BG_CHARCOAL);
                    } else {
                        if (d == hovered) {
                            g2.setColor(new Color(0x25, 0x2A, 0x2E));
                            g2.fillRoundRect(sx + 2, 2, sw - 4, h - 5, 4, 4);
                        }
                        g2.setColor(TEXT_MUTED);
                    }

                    String label = d.getLabel();
                    int tx = sx + (sw - fm.stringWidth(label)) / 2;
                    int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(label, tx, ty);
                }

                g2.setColor(BORDER_SUBTLE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 6, 6);
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Compact Java2D character portrait icon rendered in the HUD sidebar.
     */
    private static class CharacterIconCanvas extends JPanel {

        private int heroLevel = 1;

        CharacterIconCanvas() {
            setOpaque(false);
            setPreferredSize(new Dimension(40, 40));
            setMaximumSize(new Dimension(40, 40));
        }

        void setHeroLevel(int heroLevel) {
            this.heroLevel = heroLevel;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CHARCOAL);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.setColor(BORDER_SUBTLE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                CharacterRenderer.drawPortrait(g2, heroLevel, getWidth() / 2.0, getHeight() / 2.0 + 1, 34);
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Charcoal Pause & Settings modal with Resume, Restart Level, Settings toggles, and Level Select.
     */
    private static class PauseDialog extends JDialog {

        private final GameController controller;
        private final TactileButton soundBtn;
        private final TactileButton musicBtn;
        private final TactileButton animBtn;
        private final TactileButton ecoBtn;

        PauseDialog(
            JFrame owner,
            GameController controller,
            Runnable onSettingsChanged,
            Runnable onReturnToLevels,
            Runnable onReplayIntro
        ) {
            super(owner, "MAZE MASTER — PAUSED", true);
            this.controller = controller;

            setSize(420, 535);
            setResizable(false);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent e) {
                    controller.setPaused(false);
                }
            });

            JPanel root = new JPanel();
            root.setBackground(BG_CHARCOAL);
            root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
            root.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
            setContentPane(root);

            JLabel kicker = new JLabel("GAME PAUSED");
            kicker.setFont(FONT_SECTION);
            kicker.setForeground(ACCENT_OLIVE);
            kicker.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel title = new JLabel("PAUSE & SETTINGS");
            title.setFont(new Font("SansSerif", Font.BOLD, 20));
            title.setForeground(TEXT_IVORY);
            title.setAlignmentX(Component.LEFT_ALIGNMENT);

            root.add(kicker);
            root.add(Box.createVerticalStrut(2));
            root.add(title);
            root.add(Box.createVerticalStrut(18));

            TactileButton resumeBtn = new TactileButton("Resume", true);
            resumeBtn.addActionListener(e -> controller.setPaused(false));

            TactileButton restartBtn = new TactileButton("Restart Level", false);
            restartBtn.addActionListener(e -> {
                setVisible(false);
                controller.resetCurrentMaze();
            });

            TactileButton levelsBtn = new TactileButton("Return to Level Selection", false);
            levelsBtn.addActionListener(e -> {
                controller.setPaused(false);
                onReturnToLevels.run();
            });

            root.add(resumeBtn);
            root.add(Box.createVerticalStrut(8));
            root.add(restartBtn);
            root.add(Box.createVerticalStrut(8));
            root.add(levelsBtn);
            root.add(Box.createVerticalStrut(18));

            JPanel divider = new JPanel();
            divider.setBackground(BORDER_SUBTLE);
            divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            divider.setAlignmentX(Component.LEFT_ALIGNMENT);
            root.add(divider);
            root.add(Box.createVerticalStrut(14));

            JLabel settingsLbl = new JLabel("SETTINGS");
            settingsLbl.setFont(FONT_SECTION);
            settingsLbl.setForeground(TEXT_MUTED);
            settingsLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            root.add(settingsLbl);
            root.add(Box.createVerticalStrut(10));

            soundBtn = new TactileButton("Sound Effects: ON", false);
            soundBtn.addActionListener(e -> {
                SettingsManager sm = controller.getSettingsManager();
                sm.setSoundEnabled(!sm.isSoundEnabled());
                syncSettings();
                onSettingsChanged.run();
            });

            musicBtn = new TactileButton("Music: OFF", false);
            musicBtn.addActionListener(e -> {
                SettingsManager sm = controller.getSettingsManager();
                sm.setMusicEnabled(!sm.isMusicEnabled());
                syncSettings();
            });

            animBtn = new TactileButton("Animation Effects: ON", false);
            animBtn.addActionListener(e -> {
                SettingsManager sm = controller.getSettingsManager();
                sm.setAnimationsEnabled(!sm.isAnimationsEnabled());
                syncSettings();
            });

            ecoBtn = new TactileButton("Device Mode: High", false);
            ecoBtn.addActionListener(e -> {
                SettingsManager sm = controller.getSettingsManager();
                sm.setEcoMode(!sm.isEcoMode());
                syncSettings();
                onSettingsChanged.run();
            });

            TactileButton replayIntroBtn = new TactileButton("Replay Intro", false);
            replayIntroBtn.addActionListener(e -> {
                controller.setPaused(false);
                if (onReplayIntro != null) {
                    onReplayIntro.run();
                }
            });

            root.add(soundBtn);
            root.add(Box.createVerticalStrut(8));
            root.add(musicBtn);
            root.add(Box.createVerticalStrut(8));
            root.add(animBtn);
            root.add(Box.createVerticalStrut(8));
            root.add(ecoBtn);
            root.add(Box.createVerticalStrut(8));
            root.add(replayIntroBtn);
            root.add(Box.createVerticalStrut(14));

            JLabel controlsInfo = new JLabel("Controls: WASD / Arrows Move  ·  R Reset  ·  N New  ·  P Pause");
            controlsInfo.setFont(FONT_SUBTITLE);
            controlsInfo.setForeground(TEXT_MUTED);
            controlsInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
            root.add(controlsInfo);

            syncSettings();
        }

        void syncSettings() {
            SettingsManager sm = controller.getSettingsManager();
            soundBtn.setText("Sound Effects: " + (sm.isSoundEnabled() ? "ON" : "OFF"));
            musicBtn.setText("Music: " + (sm.isMusicEnabled() ? "ON" : "OFF"));
            animBtn.setText("Animation Effects: " + (sm.isAnimationsEnabled() ? "ON" : "OFF"));
            ecoBtn.setText("Device Mode: " + (sm.isEcoMode() ? "Eco (Battery)" : "High"));
        }
    }
}
