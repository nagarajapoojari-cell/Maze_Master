package mazemaster;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Custom Java2D level-selection screen displaying 15 levels across
 * Beginner, Intermediate, and Advanced categories with unlock & best-run states.
 */
public class LevelSelectionPanel extends JPanel {

    private static final Color BG_CHARCOAL = new Color(0x17, 0x1A, 0x1C);
    private static final Color SURFACE_PANEL = new Color(0x1F, 0x23, 0x26);
    private static final Color SURFACE_LOCKED = new Color(0x1A, 0x1D, 0x1F);
    private static final Color BORDER_SUBTLE = new Color(0x2D, 0x33, 0x38);
    private static final Color TEXT_IVORY = new Color(0xE8, 0xE5, 0xDC);
    private static final Color TEXT_MUTED = new Color(0x8E, 0x94, 0x99);
    private static final Color TEXT_DIM = new Color(0x56, 0x5C, 0x62);
    private static final Color ACCENT_OLIVE = new Color(0xA7, 0xC9, 0x57);
    private static final Color ACCENT_ORANGE = new Color(0xE0, 0x7A, 0x38);

    private static final Font FONT_KICKER = new Font("SansSerif", Font.BOLD, 11);
    private static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 20);
    private static final Font FONT_CAT = new Font("SansSerif", Font.BOLD, 12);
    private static final Font FONT_SUB = new Font("SansSerif", Font.PLAIN, 11);
    private static final Font FONT_LEVEL_NUM = new Font("Monospaced", Font.BOLD, 22);
    private static final Font FONT_BADGE = new Font("SansSerif", Font.BOLD, 10);
    private static final Font FONT_META = new Font("Monospaced", Font.PLAIN, 11);

    private final LevelProgressManager progressManager;
    private final IntConsumer onLevelSelected;
    private final Runnable onBackToMaze;

    private final List<LevelTile> tiles = new ArrayList<>();
    private final JLabel progressSummaryLabel;
    private final ProgressBarCanvas progressBarCanvas;
    private int activeLevel = 1;

    public LevelSelectionPanel(
        LevelProgressManager progressManager,
        IntConsumer onLevelSelected,
        Runnable onBackToMaze
    ) {
        this.progressManager = progressManager;
        this.onLevelSelected = onLevelSelected;
        this.onBackToMaze = onBackToMaze;

        setLayout(new BorderLayout());
        setBackground(BG_CHARCOAL);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        // Top Header
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));

        JPanel leftTitle = new JPanel();
        leftTitle.setOpaque(false);
        leftTitle.setLayout(new BoxLayout(leftTitle, BoxLayout.Y_AXIS));

        JLabel kicker = new JLabel("CAMPAIGN PROGRESSION");
        kicker.setFont(FONT_KICKER);
        kicker.setForeground(ACCENT_OLIVE);

        JLabel title = new JLabel("SELECT LEVEL");
        title.setFont(FONT_TITLE);
        title.setForeground(TEXT_IVORY);

        leftTitle.add(kicker);
        leftTitle.add(Box.createVerticalStrut(2));
        leftTitle.add(title);

        JPanel rightGroup = new JPanel();
        rightGroup.setOpaque(false);
        rightGroup.setLayout(new BoxLayout(rightGroup, BoxLayout.X_AXIS));

        JPanel progressBox = new JPanel();
        progressBox.setOpaque(false);
        progressBox.setLayout(new BoxLayout(progressBox, BoxLayout.Y_AXIS));

        progressSummaryLabel = new JLabel("0 / 15 COMPLETED");
        progressSummaryLabel.setFont(FONT_KICKER);
        progressSummaryLabel.setForeground(TEXT_MUTED);
        progressSummaryLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);

        progressBarCanvas = new ProgressBarCanvas();
        progressBarCanvas.setAlignmentX(Component.RIGHT_ALIGNMENT);

        progressBox.add(progressSummaryLabel);
        progressBox.add(Box.createVerticalStrut(5));
        progressBox.add(progressBarCanvas);

        BackButton backBtn = new BackButton("Back to Maze");
        backBtn.addActionListener(e -> {
            if (this.onBackToMaze != null) {
                this.onBackToMaze.run();
            }
        });

        rightGroup.add(progressBox);
        rightGroup.add(Box.createHorizontalStrut(18));
        rightGroup.add(backBtn);

        topBar.add(leftTitle, BorderLayout.WEST);
        topBar.add(rightGroup, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Categories Container
        JPanel categoriesPanel = new JPanel();
        categoriesPanel.setOpaque(false);
        categoriesPanel.setLayout(new BoxLayout(categoriesPanel, BoxLayout.Y_AXIS));

        categoriesPanel.add(createCategorySection(LevelProgressManager.Category.BEGINNER, 1, 5, ACCENT_OLIVE));
        categoriesPanel.add(Box.createVerticalStrut(18));
        categoriesPanel.add(createCategorySection(LevelProgressManager.Category.INTERMEDIATE, 6, 10, TEXT_IVORY));
        categoriesPanel.add(Box.createVerticalStrut(18));
        categoriesPanel.add(createCategorySection(LevelProgressManager.Category.ADVANCED, 11, 15, ACCENT_ORANGE));
        categoriesPanel.add(Box.createVerticalGlue());

        JScrollPane scrollPane = new JScrollPane(categoriesPanel);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        refresh(1);
    }

    private JPanel createCategorySection(
        LevelProgressManager.Category category,
        int startLevel,
        int endLevel,
        Color accentColor
    ) {
        JPanel section = new JPanel();
        section.setOpaque(false);
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        headerRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));

        JPanel bar = new JPanel();
        bar.setBackground(accentColor);
        bar.setPreferredSize(new Dimension(4, 14));
        bar.setMaximumSize(new Dimension(4, 14));

        JLabel catTitle = new JLabel(category.getTitle());
        catTitle.setFont(FONT_CAT);
        catTitle.setForeground(accentColor);

        JLabel rangeLabel = new JLabel("  ·  " + category.getRangeLabel());
        rangeLabel.setFont(FONT_SUB);
        rangeLabel.setForeground(TEXT_MUTED);

        left.add(bar);
        left.add(Box.createHorizontalStrut(8));
        left.add(catTitle);
        left.add(rangeLabel);

        headerRow.add(left, BorderLayout.WEST);

        JPanel grid = new JPanel(new GridLayout(1, 5, 10, 0));
        grid.setOpaque(false);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));
        grid.setPreferredSize(new Dimension(600, 116));
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);

        for (int lvl = startLevel; lvl <= endLevel; lvl++) {
            LevelProgressManager.LevelDefinition def = LevelProgressManager.getLevelDefinition(lvl);
            LevelTile tile = new LevelTile(def, accentColor);
            tiles.add(tile);
            grid.add(tile);
        }

        section.add(headerRow);
        section.add(Box.createVerticalStrut(10));
        section.add(grid);
        return section;
    }

    public void refresh(int currentLevel) {
        this.activeLevel = currentLevel;
        int completed = progressManager.getCompletedCount();
        progressSummaryLabel.setText(completed + "/" + LevelProgressManager.TOTAL_LEVELS + " COMPLETED");
        progressBarCanvas.setProgress((double) completed / LevelProgressManager.TOTAL_LEVELS);

        for (LevelTile tile : tiles) {
            int num = tile.definition.number();
            boolean unlocked = progressManager.isUnlocked(num);
            LevelProgressManager.LevelStats stats = progressManager.getStats(num);
            tile.updateState(unlocked, stats, num == activeLevel);
        }
        repaint();
    }

    private final class LevelTile extends JPanel {

        private final LevelProgressManager.LevelDefinition definition;
        private final Color categoryAccent;
        private boolean unlocked;
        private LevelProgressManager.LevelStats stats = new LevelProgressManager.LevelStats();
        private boolean active;
        private boolean hovered;
        private boolean pressed;

        LevelTile(LevelProgressManager.LevelDefinition definition, Color categoryAccent) {
            this.definition = definition;
            this.categoryAccent = categoryAccent;
            setOpaque(false);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (unlocked) {
                        hovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (unlocked) {
                        pressed = true;
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    boolean trigger = unlocked && pressed && contains(e.getPoint());
                    pressed = false;
                    repaint();
                    if (trigger && onLevelSelected != null) {
                        onLevelSelected.accept(definition.number());
                    }
                }
            });
        }

        void updateState(boolean unlocked, LevelProgressManager.LevelStats stats, boolean active) {
            this.unlocked = unlocked;
            this.stats = stats;
            this.active = active;
            setCursor(unlocked ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                boolean completed = stats.isCompleted();

                Color bg;
                Color border;
                if (!unlocked) {
                    bg = SURFACE_LOCKED;
                    border = new Color(0x24, 0x28, 0x2C);
                } else if (pressed) {
                    bg = new Color(0x2B, 0x31, 0x36);
                    border = categoryAccent;
                } else if (hovered) {
                    bg = new Color(0x26, 0x2B, 0x30);
                    border = categoryAccent;
                } else {
                    bg = SURFACE_PANEL;
                    border = active ? categoryAccent : (completed ? new Color(categoryAccent.getRed(), categoryAccent.getGreen(), categoryAccent.getBlue(), 120) : BORDER_SUBTLE);
                }

                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 6, 6));

                g2.setColor(border);
                g2.setStroke(new BasicStroke(active ? 1.8f : 1.1f));
                g2.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 6, 6));

                // Top-left level number
                g2.setFont(FONT_LEVEL_NUM);
                g2.setColor(unlocked ? TEXT_IVORY : TEXT_DIM);
                String numStr = String.format("%02d", definition.number());
                g2.drawString(numStr, 12, 30);

                // Top-right state badge
                String badge;
                Color badgeColor;
                if (!unlocked) {
                    badge = "LOCKED";
                    badgeColor = TEXT_DIM;
                } else if (completed) {
                    badge = "DONE";
                    badgeColor = categoryAccent;
                } else {
                    badge = "OPEN";
                    badgeColor = TEXT_MUTED;
                }
                g2.setFont(FONT_BADGE);
                FontMetrics bfm = g2.getFontMetrics();
                g2.setColor(badgeColor);
                g2.drawString(badge, w - 12 - bfm.stringWidth(badge), 22);

                // Size label
                g2.setFont(FONT_META);
                g2.setColor(unlocked ? TEXT_MUTED : TEXT_DIM);
                g2.drawString(definition.getSizeLabel(), 12, 52);

                // Bottom best stats or status
                g2.setFont(FONT_META);
                if (!unlocked) {
                    g2.setColor(TEXT_DIM);
                    g2.drawString("Complete #" + (definition.number() - 1), 12, h - 14);
                } else if (completed) {
                    g2.setColor(categoryAccent);
                    g2.drawString(stats.getFormattedBestTime() + "  " + stats.getBestMoves() + "m", 12, h - 14);
                } else {
                    g2.setColor(TEXT_IVORY);
                    g2.drawString("Play Level", 12, h - 14);
                }
            } finally {
                g2.dispose();
            }
        }
    }

    private static final class ProgressBarCanvas extends JPanel {
        private double progress;

        ProgressBarCanvas() {
            setOpaque(false);
            setPreferredSize(new Dimension(160, 6));
            setMaximumSize(new Dimension(160, 6));
        }

        void setProgress(double progress) {
            this.progress = Math.max(0.0, Math.min(1.0, progress));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(SURFACE_PANEL);
                g2.fillRoundRect(0, 0, w, h, 4, 4);
                int fillW = (int) Math.round(w * progress);
                if (fillW > 0) {
                    g2.setColor(ACCENT_OLIVE);
                    g2.fillRoundRect(0, 0, fillW, h, 4, 4);
                }
            } finally {
                g2.dispose();
            }
        }
    }

    private static final class BackButton extends JButton {
        private boolean hovered;
        private boolean pressed;

        BackButton(String text) {
            super(text);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(128, 34));
            setMaximumSize(new Dimension(128, 34));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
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
                Color fill = pressed ? new Color(0x2B, 0x31, 0x36)
                    : hovered ? new Color(0x27, 0x2C, 0x30)
                    : SURFACE_PANEL;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 6, 6);
                g2.setColor(hovered ? new Color(0x45, 0x4D, 0x54) : BORDER_SUBTLE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 6, 6);

                g2.setFont(getFont());
                g2.setColor(TEXT_IVORY);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            } finally {
                g2.dispose();
            }
        }
    }
}
