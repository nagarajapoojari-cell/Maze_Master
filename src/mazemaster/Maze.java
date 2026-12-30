package mazemaster;

import java.awt.Point;

/**
 * Core domain model representing a rectangular grid maze.
 * Each cell stores wall presence for its four cardinal sides.
 */
public class Maze {

    public enum Difficulty {
        EASY("Easy", 11, 11),
        MEDIUM("Medium", 17, 17),
        HARD("Hard", 25, 25);

        private final String label;
        private final int rows;
        private final int cols;

        Difficulty(String label, int rows, int cols) {
            this.label = label;
            this.rows = rows;
            this.cols = cols;
        }

        public String getLabel() {
            return label;
        }

        public int getRows() {
            return rows;
        }

        public int getCols() {
            return cols;
        }
    }

    public static final int TOP = 0;
    public static final int RIGHT = 1;
    public static final int BOTTOM = 2;
    public static final int LEFT = 3;

    private final int rows;
    private final int cols;
    private final boolean[][][] walls;
    private final Point start;
    private final Point exit;

    public Maze(int rows, int cols) {
        if (rows < 2 || cols < 2) {
            throw new IllegalArgumentException("Maze dimensions must be at least 2x2.");
        }
        this.rows = rows;
        this.cols = cols;
        this.walls = new boolean[rows][cols][4];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                walls[r][c][TOP] = true;
                walls[r][c][RIGHT] = true;
                walls[r][c][BOTTOM] = true;
                walls[r][c][LEFT] = true;
            }
        }
        this.start = new Point(0, 0);
        this.exit = new Point(cols - 1, rows - 1);
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public Point getStart() {
        return new Point(start);
    }

    public Point getExit() {
        return new Point(exit);
    }

    public boolean hasWall(int row, int col, int direction) {
        validateBounds(row, col);
        return walls[row][col][direction];
    }

    public void setWall(int row, int col, int direction, boolean present) {
        validateBounds(row, col);
        walls[row][col][direction] = present;
    }

    /**
     * Removes the shared wall between two adjacent cells.
     */
    public void removeWallBetween(int r1, int c1, int r2, int c2) {
        validateBounds(r1, c1);
        validateBounds(r2, c2);
        int dr = r2 - r1;
        int dc = c2 - c1;

        if (dr == -1 && dc == 0) {
            walls[r1][c1][TOP] = false;
            walls[r2][c2][BOTTOM] = false;
        } else if (dr == 1 && dc == 0) {
            walls[r1][c1][BOTTOM] = false;
            walls[r2][c2][TOP] = false;
        } else if (dr == 0 && dc == 1) {
            walls[r1][c1][RIGHT] = false;
            walls[r2][c2][LEFT] = false;
        } else if (dr == 0 && dc == -1) {
            walls[r1][c1][LEFT] = false;
            walls[r2][c2][RIGHT] = false;
        } else {
            throw new IllegalArgumentException("Cells are not orthogonally adjacent.");
        }
    }

    public boolean canMove(int row, int col, int direction) {
        if (!inBounds(row, col) || hasWall(row, col, direction)) {
            return false;
        }
        int nextRow = row + (direction == BOTTOM ? 1 : direction == TOP ? -1 : 0);
        int nextCol = col + (direction == RIGHT ? 1 : direction == LEFT ? -1 : 0);
        return inBounds(nextRow, nextCol);
    }

    public boolean inBounds(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }

    private void validateBounds(int row, int col) {
        if (!inBounds(row, col)) {
            throw new IndexOutOfBoundsException("Cell out of bounds: (" + row + ", " + col + ")");
        }
    }
}
