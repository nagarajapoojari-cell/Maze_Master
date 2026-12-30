package mazemaster;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Finds the shortest path through a Maze using selectable algorithms:
 * Breadth-First Search (BFS), A* Search, or Dijkstra's Algorithm.
 */
public class MazeSolver {

    public enum Algorithm {
        BFS("BFS"),
        ASTAR("A*"),
        DIJKSTRA("Dijkstra");

        private final String label;

        Algorithm(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public record SolveResult(List<Point> path, List<Point> exploredCells) {}

    private record SearchNode(int row, int col, int gCost, int fCost) {}

    private static final int[] D_ROW = {-1, 0, 1, 0};
    private static final int[] D_COL = {0, 1, 0, -1};
    private static final int[] DIR_CODES = {Maze.TOP, Maze.RIGHT, Maze.BOTTOM, Maze.LEFT};

    public List<Point> solve(Maze maze, Point origin, Point target) {
        return solveWithStats(maze, origin, target, Algorithm.BFS).path();
    }

    public SolveResult solveWithStats(Maze maze, Point origin, Point target, Algorithm algorithm) {
        Algorithm algo = algorithm != null ? algorithm : Algorithm.BFS;
        return switch (algo) {
            case BFS -> solveBfs(maze, origin, target);
            case ASTAR -> solveWeighted(maze, origin, target, true);
            case DIJKSTRA -> solveWeighted(maze, origin, target, false);
        };
    }

    private SolveResult solveBfs(Maze maze, Point origin, Point target) {
        int rows = maze.getRows();
        int cols = maze.getCols();
        boolean[][] visited = new boolean[rows][cols];
        Point[][] parent = new Point[rows][cols];
        List<Point> explored = new ArrayList<>();

        Deque<Point> queue = new ArrayDeque<>();
        visited[origin.y][origin.x] = true;
        queue.offer(new Point(origin));

        boolean found = false;
        while (!queue.isEmpty()) {
            Point current = queue.poll();
            explored.add(current);
            if (current.equals(target)) {
                found = true;
                break;
            }
            for (int i = 0; i < 4; i++) {
                int dir = DIR_CODES[i];
                if (maze.canMove(current.y, current.x, dir)) {
                    int nr = current.y + D_ROW[i];
                    int nc = current.x + D_COL[i];
                    if (!visited[nr][nc]) {
                        visited[nr][nc] = true;
                        parent[nr][nc] = current;
                        queue.offer(new Point(nc, nr));
                    }
                }
            }
        }

        List<Point> path = found ? reconstructPath(parent, origin, target) : Collections.emptyList();
        return new SolveResult(path, explored);
    }

    private SolveResult solveWeighted(Maze maze, Point origin, Point target, boolean useHeuristic) {
        int rows = maze.getRows();
        int cols = maze.getCols();
        boolean[][] closed = new boolean[rows][cols];
        int[][] bestG = new int[rows][cols];
        for (int[] row : bestG) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }
        Point[][] parent = new Point[rows][cols];
        List<Point> explored = new ArrayList<>();

        PriorityQueue<SearchNode> open = new PriorityQueue<>(Comparator.comparingInt(SearchNode::fCost).thenComparingInt(SearchNode::gCost));
        bestG[origin.y][origin.x] = 0;
        int startH = useHeuristic ? manhattan(origin.y, origin.x, target.y, target.x) : 0;
        open.offer(new SearchNode(origin.y, origin.x, 0, startH));

        boolean found = false;
        while (!open.isEmpty()) {
            SearchNode current = open.poll();
            if (closed[current.row()][current.col()]) {
                continue;
            }
            closed[current.row()][current.col()] = true;
            Point currentPt = new Point(current.col(), current.row());
            explored.add(currentPt);

            if (current.row() == target.y && current.col() == target.x) {
                found = true;
                break;
            }

            for (int i = 0; i < 4; i++) {
                int dir = DIR_CODES[i];
                if (maze.canMove(current.row(), current.col(), dir)) {
                    int nr = current.row() + D_ROW[i];
                    int nc = current.col() + D_COL[i];
                    if (closed[nr][nc]) {
                        continue;
                    }
                    int tentativeG = current.gCost() + 1;
                    if (tentativeG < bestG[nr][nc]) {
                        bestG[nr][nc] = tentativeG;
                        parent[nr][nc] = currentPt;
                        int h = useHeuristic ? manhattan(nr, nc, target.y, target.x) : 0;
                        open.offer(new SearchNode(nr, nc, tentativeG, tentativeG + h));
                    }
                }
            }
        }

        List<Point> path = found ? reconstructPath(parent, origin, target) : Collections.emptyList();
        return new SolveResult(path, explored);
    }

    private int manhattan(int r1, int c1, int r2, int c2) {
        return Math.abs(r1 - r2) + Math.abs(c1 - c2);
    }

    private List<Point> reconstructPath(Point[][] parent, Point origin, Point target) {
        List<Point> path = new ArrayList<>();
        Point step = target;
        while (step != null) {
            path.add(step);
            if (step.equals(origin)) {
                break;
            }
            step = parent[step.y][step.x];
        }
        Collections.reverse(path);
        return path;
    }
}
