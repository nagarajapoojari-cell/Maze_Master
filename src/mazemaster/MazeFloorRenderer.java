package mazemaster;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Renders and caches level-specific procedural maze floors and themed walls
 * across Space/Galaxy (1-5), Jungle/Temple (6-10), Volcanic/Lava (11-13),
 * and Futuristic Cyberpunk (14-15).
 */
public class MazeFloorRenderer {

    private BufferedImage cachedFloor;
    private int cachedLevel = -1;
    private int cachedRows = -1;
    private int cachedCols = -1;
    private int cachedWidth = -1;
    private int cachedHeight = -1;

    public void invalidate() {
        cachedFloor = null;
    }

    public void drawFloor(
        Graphics2D g2,
        MazeThemeManager.MazeTheme theme,
        int rows,
        int cols,
        double originX,
        double originY,
        double boardW,
        double boardH,
        double cellSize
    ) {
        int w = Math.max(1, (int) Math.round(boardW));
        int h = Math.max(1, (int) Math.round(boardH));
        int lvl = theme.levelNumber();

        if (cachedFloor == null
            || cachedLevel != lvl
            || cachedRows != rows
            || cachedCols != cols
            || cachedWidth != w
            || cachedHeight != h) {
            cachedFloor = buildFloorImage(theme, rows, cols, w, h, cellSize);
            cachedLevel = lvl;
            cachedRows = rows;
            cachedCols = cols;
            cachedWidth = w;
            cachedHeight = h;
        }

        g2.drawImage(cachedFloor, (int) Math.round(originX), (int) Math.round(originY), null);
    }

    public void drawThemedWalls(
        Graphics2D g2,
        Maze maze,
        MazeThemeManager.MazeTheme theme,
        double originX,
        double originY,
        double cellSize
    ) {
        drawWallShadows(g2, maze, originX, originY, cellSize);
        int rows = maze.getRows();
        for (int r = 0; r < rows; r++) {
            drawHorizontalTopWallRow(g2, maze, theme, originX, originY, cellSize, r);
            drawVerticalWallsRow(g2, maze, theme, originX, originY, cellSize, r);
        }
        drawHorizontalBottomWallRow(g2, maze, theme, originX, originY, cellSize);
    }

    public void drawWallShadows(
        Graphics2D g2,
        Maze maze,
        double originX,
        double originY,
        double cellSize
    ) {
        int rows = maze.getRows();
        int cols = maze.getCols();
        double wallH = Math.max(3.5, cellSize * 0.16);
        double thickness = Math.max(2.4, Math.min(5.0, cellSize * 0.14));
        double halfT = thickness * 0.5;
        double shX = wallH * 0.35;
        double shY = wallH * 0.30;

        g2.setColor(new Color(0, 0, 0, 110));
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double x = originX + c * cellSize;
                double y = originY + r * cellSize;
                if (maze.hasWall(r, c, Maze.TOP)) {
                    g2.fill(new Rectangle2D.Double(x - halfT + shX, y - halfT + shY, cellSize + thickness, thickness));
                }
                if (maze.hasWall(r, c, Maze.LEFT)) {
                    g2.fill(new Rectangle2D.Double(x - halfT + shX, y - halfT + shY, thickness, cellSize + thickness));
                }
                if (r == rows - 1 && maze.hasWall(r, c, Maze.BOTTOM)) {
                    g2.fill(new Rectangle2D.Double(x - halfT + shX, y + cellSize - halfT + shY, cellSize + thickness, thickness));
                }
                if (c == cols - 1 && maze.hasWall(r, c, Maze.RIGHT)) {
                    g2.fill(new Rectangle2D.Double(x + cellSize - halfT + shX, y - halfT + shY, thickness, cellSize + thickness));
                }
            }
        }
    }

    public void drawHorizontalTopWallRow(
        Graphics2D g2,
        Maze maze,
        MazeThemeManager.MazeTheme theme,
        double originX,
        double originY,
        double cellSize,
        int r
    ) {
        int cols = maze.getCols();
        double wallH = Math.max(3.5, cellSize * 0.16);
        double thickness = Math.max(2.4, Math.min(5.0, cellSize * 0.14));
        double halfT = thickness * 0.5;
        Color topColor = theme.wallColor();
        Color frontFaceColor = darken(topColor, 0.48);
        Color hl = theme.wallHighlight();
        Color rimColor = new Color(hl.getRed(), hl.getGreen(), hl.getBlue(), 190);

        for (int c = 0; c < cols; c++) {
            if (maze.hasWall(r, c, Maze.TOP)) {
                double x = originX + c * cellSize;
                double y = originY + r * cellSize;
                draw3DHorizontalWall(g2, x - halfT, y - halfT, cellSize + thickness, thickness, wallH, frontFaceColor, topColor, rimColor);
            }
        }
    }

    public void drawVerticalWallsRow(
        Graphics2D g2,
        Maze maze,
        MazeThemeManager.MazeTheme theme,
        double originX,
        double originY,
        double cellSize,
        int r
    ) {
        int cols = maze.getCols();
        double wallH = Math.max(3.5, cellSize * 0.16);
        double thickness = Math.max(2.4, Math.min(5.0, cellSize * 0.14));
        double halfT = thickness * 0.5;
        Color topColor = theme.wallColor();
        Color frontFaceColor = darken(topColor, 0.48);
        Color sideFaceColor = darken(topColor, 0.65);
        Color hl = theme.wallHighlight();
        Color rimColor = new Color(hl.getRed(), hl.getGreen(), hl.getBlue(), 190);

        for (int c = 0; c < cols; c++) {
            double x = originX + c * cellSize;
            double y = originY + r * cellSize;
            if (maze.hasWall(r, c, Maze.LEFT)) {
                draw3DVerticalWall(g2, x - halfT, y - halfT, thickness, cellSize + thickness, wallH, sideFaceColor, frontFaceColor, topColor, rimColor);
            }
            if (c == cols - 1 && maze.hasWall(r, c, Maze.RIGHT)) {
                draw3DVerticalWall(g2, x + cellSize - halfT, y - halfT, thickness, cellSize + thickness, wallH, sideFaceColor, frontFaceColor, topColor, rimColor);
            }
        }
    }

    public void drawHorizontalBottomWallRow(
        Graphics2D g2,
        Maze maze,
        MazeThemeManager.MazeTheme theme,
        double originX,
        double originY,
        double cellSize
    ) {
        int rows = maze.getRows();
        int cols = maze.getCols();
        int r = rows - 1;
        double wallH = Math.max(3.5, cellSize * 0.16);
        double thickness = Math.max(2.4, Math.min(5.0, cellSize * 0.14));
        double halfT = thickness * 0.5;
        Color topColor = theme.wallColor();
        Color frontFaceColor = darken(topColor, 0.48);
        Color hl = theme.wallHighlight();
        Color rimColor = new Color(hl.getRed(), hl.getGreen(), hl.getBlue(), 190);

        for (int c = 0; c < cols; c++) {
            if (maze.hasWall(r, c, Maze.BOTTOM)) {
                double x = originX + c * cellSize;
                double y = originY + r * cellSize;
                draw3DHorizontalWall(g2, x - halfT, y + cellSize - halfT, cellSize + thickness, thickness, wallH, frontFaceColor, topColor, rimColor);
            }
        }
    }

    private void draw3DHorizontalWall(
        Graphics2D g2,
        double x,
        double y,
        double w,
        double t,
        double h,
        Color frontFace,
        Color topFace,
        Color rim
    ) {
        // Front vertical extruded face
        g2.setColor(frontFace);
        g2.fill(new Rectangle2D.Double(x, y + t - h, w, h));

        // Top horizontal cap
        g2.setColor(topFace);
        g2.fill(new Rectangle2D.Double(x, y - h, w, t));

        // Highlight rim on top edge
        g2.setColor(rim);
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(new Line2D.Double(x, y - h, x + w, y - h));
    }

    private void draw3DVerticalWall(
        Graphics2D g2,
        double x,
        double y,
        double t,
        double len,
        double h,
        Color sideFace,
        Color frontFace,
        Color topFace,
        Color rim
    ) {
        // Vertical wall side body
        g2.setColor(sideFace);
        g2.fill(new Rectangle2D.Double(x, y - h, t, len));

        // Front bottom cap face
        g2.setColor(frontFace);
        g2.fill(new Rectangle2D.Double(x, y + len - h, t, h));

        // Raised top cap
        g2.setColor(topFace);
        g2.fill(new Rectangle2D.Double(x, y - h, t, len));

        // Highlight rim on left edge
        g2.setColor(rim);
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(new Line2D.Double(x, y - h, x, y + len - h));
    }

    private static Color darken(Color c, double factor) {
        return new Color(
            Math.max(0, (int) Math.round(c.getRed() * factor)),
            Math.max(0, (int) Math.round(c.getGreen() * factor)),
            Math.max(0, (int) Math.round(c.getBlue() * factor))
        );
    }

    private BufferedImage buildFloorImage(
        MazeThemeManager.MazeTheme theme,
        int rows,
        int cols,
        int w,
        int h,
        double cellSize
    ) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g2.setPaint(new GradientPaint(0, 0, theme.floorColor(), w, h, theme.floorSecondary()));
            g2.fillRect(0, 0, w, h);

            Random rng = new Random(theme.levelNumber() * 9173L + rows * 31L + cols);
            paintBiomePattern(g2, theme, rows, cols, w, h, cellSize, rng);

            g2.setColor(new Color(
                theme.gridLineColor().getRed(),
                theme.gridLineColor().getGreen(),
                theme.gridLineColor().getBlue(),
                120
            ));
            g2.setStroke(new BasicStroke(1.0f));
            for (int r = 1; r < rows; r++) {
                double y = r * cellSize;
                g2.draw(new Line2D.Double(0, y, w, y));
            }
            for (int c = 1; c < cols; c++) {
                double x = c * cellSize;
                g2.draw(new Line2D.Double(x, 0, x, h));
            }
        } finally {
            g2.dispose();
        }
        return img;
    }

    private void paintBiomePattern(
        Graphics2D g2,
        MazeThemeManager.MazeTheme theme,
        int rows,
        int cols,
        int w,
        int h,
        double cellSize,
        Random rng
    ) {
        int lvl = theme.levelNumber();
        Color primary = theme.portalPrimary();
        Color secondary = theme.portalSecondary();

        if (lvl <= 5) {
            // Space / Galaxy (Levels 1-5): starfield + subtle orbital deck tiles
            paintCheckerTileTint(g2, rows, cols, cellSize, new Color(255, 255, 255, 7 + lvl));
            paintStarfield(g2, w, h, rng, 45 + lvl * 8, primary, secondary);
            if (lvl == 1 || lvl == 4) {
                g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 30));
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new Ellipse2D.Double(w * 0.2, h * 0.2, w * 0.6, h * 0.6));
            }
        } else if (lvl <= 10) {
            // Jungle / Ancient Temple (Levels 6-10): weathered stone tiles + carved temple runes
            paintCheckerTileTint(g2, rows, cols, cellSize, new Color(0, 0, 0, 18));
            g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 38));
            g2.setStroke(new BasicStroke(1.0f));
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if ((r + c + lvl) % 3 == 0) {
                        drawDiamond(g2, (c + 0.5) * cellSize, (r + 0.5) * cellSize, cellSize * 0.22);
                    }
                }
            }
        } else if (lvl <= 13) {
            // Volcanic / Lava (Levels 11-13): dark obsidian tiles + glowing magma cracks
            paintCheckerTileTint(g2, rows, cols, cellSize, new Color(0, 0, 0, 22));
            g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 55));
            g2.setStroke(new BasicStroke(1.2f));
            for (int i = 0; i < 18 + lvl; i++) {
                double x1 = rng.nextDouble() * w;
                double y1 = rng.nextDouble() * h;
                double x2 = x1 + (rng.nextDouble() - 0.5) * cellSize * 2.2;
                double y2 = y1 + (rng.nextDouble() - 0.5) * cellSize * 2.2;
                double x3 = x2 + (rng.nextDouble() - 0.5) * cellSize * 1.6;
                double y3 = y2 + (rng.nextDouble() - 0.5) * cellSize * 1.6;
                g2.draw(new Line2D.Double(x1, y1, x2, y2));
                g2.draw(new Line2D.Double(x2, y2, x3, y3));
            }
        } else {
            // Futuristic Cyberpunk (Levels 14-15): sleek cyber circuits + dual-accent nodes
            paintCheckerTileTint(g2, rows, cols, cellSize, new Color(255, 255, 255, 8));
            g2.setStroke(new BasicStroke(1.1f));
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    Color accent = (r + c) % 2 == 0 ? primary : secondary;
                    g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 38));
                    if ((r * 2 + c) % 3 == 0) {
                        double x = c * cellSize;
                        double y = r * cellSize;
                        g2.draw(new Line2D.Double(x + cellSize * 0.2, y + cellSize * 0.5, x + cellSize * 0.5, y + cellSize * 0.5));
                        g2.draw(new Line2D.Double(x + cellSize * 0.5, y + cellSize * 0.5, x + cellSize * 0.8, y + cellSize * 0.2));
                    } else {
                        drawDiamond(g2, (c + 0.5) * cellSize, (r + 0.5) * cellSize, cellSize * 0.18);
                    }
                }
            }
        }
    }

    private void paintCheckerTileTint(Graphics2D g2, int rows, int cols, double cellSize, Color tint) {
        g2.setColor(tint);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if ((r + c) % 2 == 0) {
                    g2.fill(new Rectangle2D.Double(c * cellSize, r * cellSize, cellSize, cellSize));
                }
            }
        }
    }

    private void paintStarfield(Graphics2D g2, int w, int h, Random rng, int count, Color c1, Color c2) {
        for (int i = 0; i < count; i++) {
            double sx = rng.nextDouble() * w;
            double sy = rng.nextDouble() * h;
            double size = 1.2 + rng.nextDouble() * 2.0;
            Color c = (i % 3 == 0) ? c1 : (i % 3 == 1 ? c2 : Color.WHITE);
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 80));
            g2.fill(new Ellipse2D.Double(sx, sy, size, size));
        }
    }

    private void drawDiamond(Graphics2D g2, double cx, double cy, double r) {
        GeneralPath p = new GeneralPath();
        p.moveTo(cx, cy - r);
        p.lineTo(cx + r, cy);
        p.lineTo(cx, cy + r);
        p.lineTo(cx - r, cy);
        p.closePath();
        g2.draw(p);
    }
}
