package mazemaster;

import java.awt.Point;

/**
 * Represents the player's position and movement state within the maze.
 */
public class Player {

    private int row;
    private int col;
    private int moves;

    public Player(Point start) {
        reset(start);
    }

    public void reset(Point start) {
        this.row = start.y;
        this.col = start.x;
        this.moves = 0;
    }

    public boolean move(Maze maze, int direction) {
        if (!maze.canMove(row, col, direction)) {
            return false;
        }
        switch (direction) {
            case Maze.TOP -> row--;
            case Maze.RIGHT -> col++;
            case Maze.BOTTOM -> row++;
            case Maze.LEFT -> col--;
            default -> throw new IllegalArgumentException("Invalid direction: " + direction);
        }
        moves++;
        return true;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public Point getPosition() {
        return new Point(col, row);
    }

    public int getMoves() {
        return moves;
    }
}
