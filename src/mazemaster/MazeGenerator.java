package mazemaster;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Generates perfect mazes using selectable algorithms:
 * Randomized DFS, Randomized Prim's, or Randomized Kruskal's.
 */
public class MazeGenerator {

    public enum Algorithm {
        DFS("DFS"),
        PRIMS("Prim's"),
        KRUSKALS("Kruskal's"),
        BRAIDED("Multi-Path");

        private final String label;

        Algorithm(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private static final int[][] DIRECTIONS = {
        {-1, 0}, // TOP
        {0, 1},  // RIGHT
        {1, 0},  // BOTTOM
        {0, -1}  // LEFT
    };

    private final Random random;

    public MazeGenerator() {
        this(new Random());
    }

    public MazeGenerator(Random random) {
        this.random = random;
    }

    public Maze generate(Maze.Difficulty difficulty) {
        return generate(difficulty.getRows(), difficulty.getCols(), Algorithm.DFS);
    }

    public Maze generate(Maze.Difficulty difficulty, Algorithm algorithm) {
        return generate(difficulty.getRows(), difficulty.getCols(), algorithm);
    }

    public Maze generate(int rows, int cols) {
        return generate(rows, cols, Algorithm.DFS);
    }

    public Maze generate(int rows, int cols, Algorithm algorithm) {
        Algorithm algo = algorithm != null ? algorithm : Algorithm.DFS;
        return switch (algo) {
            case DFS -> generateDfs(rows, cols);
            case PRIMS -> generatePrims(rows, cols);
            case KRUSKALS -> generateKruskals(rows, cols);
            case BRAIDED -> generateBraided(rows, cols);
        };
    }

    private Maze generateBraided(int rows, int cols) {
        Maze maze = generateDfs(rows, cols);
        // Remove ~14% of remaining internal walls to create loops and multiple competing routes
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (r + 1 < rows && maze.hasWall(r, c, Maze.BOTTOM) && random.nextDouble() < 0.14) {
                    maze.removeWallBetween(r, c, r + 1, c);
                }
                if (c + 1 < cols && maze.hasWall(r, c, Maze.RIGHT) && random.nextDouble() < 0.14) {
                    maze.removeWallBetween(r, c, r, c + 1);
                }
            }
        }
        return maze;
    }

    private Maze generateDfs(int rows, int cols) {
        Maze maze = new Maze(rows, cols);
        boolean[][] visited = new boolean[rows][cols];
        Deque<Point> stack = new ArrayDeque<>();

        Point start = maze.getStart();
        visited[start.y][start.x] = true;
        stack.push(start);

        while (!stack.isEmpty()) {
            Point current = stack.peek();
            List<Point> unvisitedNeighbors = getNeighborsWithState(maze, visited, current.y, current.x, false);

            if (unvisitedNeighbors.isEmpty()) {
                stack.pop();
            } else {
                Point next = unvisitedNeighbors.get(random.nextInt(unvisitedNeighbors.size()));
                maze.removeWallBetween(current.y, current.x, next.y, next.x);
                visited[next.y][next.x] = true;
                stack.push(next);
            }
        }
        return maze;
    }

    private Maze generatePrims(int rows, int cols) {
        Maze maze = new Maze(rows, cols);
        boolean[][] visited = new boolean[rows][cols];
        boolean[][] inFrontier = new boolean[rows][cols];
        List<Point> frontier = new ArrayList<>();

        Point start = maze.getStart();
        visited[start.y][start.x] = true;
        addFrontierNeighbors(maze, visited, inFrontier, frontier, start.y, start.x);

        while (!frontier.isEmpty()) {
            int idx = random.nextInt(frontier.size());
            Point cell = frontier.remove(idx);
            inFrontier[cell.y][cell.x] = false;

            List<Point> visitedNeighbors = getNeighborsWithState(maze, visited, cell.y, cell.x, true);
            if (!visitedNeighbors.isEmpty()) {
                Point parent = visitedNeighbors.get(random.nextInt(visitedNeighbors.size()));
                maze.removeWallBetween(parent.y, parent.x, cell.y, cell.x);
            }
            visited[cell.y][cell.x] = true;
            addFrontierNeighbors(maze, visited, inFrontier, frontier, cell.y, cell.x);
        }
        return maze;
    }

    private void addFrontierNeighbors(
        Maze maze,
        boolean[][] visited,
        boolean[][] inFrontier,
        List<Point> frontier,
        int row,
        int col
    ) {
        for (int[] dir : DIRECTIONS) {
            int nr = row + dir[0];
            int nc = col + dir[1];
            if (maze.inBounds(nr, nc) && !visited[nr][nc] && !inFrontier[nr][nc]) {
                inFrontier[nr][nc] = true;
                frontier.add(new Point(nc, nr));
            }
        }
    }

    private Maze generateKruskals(int rows, int cols) {
        Maze maze = new Maze(rows, cols);
        int total = rows * cols;
        int[] parent = new int[total];
        int[] rank = new int[total];
        for (int i = 0; i < total; i++) {
            parent[i] = i;
        }

        List<int[]> edges = new ArrayList<>(total * 2);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (r + 1 < rows) {
                    edges.add(new int[] {r, c, r + 1, c});
                }
                if (c + 1 < cols) {
                    edges.add(new int[] {r, c, r, c + 1});
                }
            }
        }
        Collections.shuffle(edges, random);

        for (int[] e : edges) {
            int u = e[0] * cols + e[1];
            int v = e[2] * cols + e[3];
            int ru = findRoot(parent, u);
            int rv = findRoot(parent, v);
            if (ru != rv) {
                if (rank[ru] < rank[rv]) {
                    parent[ru] = rv;
                } else if (rank[ru] > rank[rv]) {
                    parent[rv] = ru;
                } else {
                    parent[rv] = ru;
                    rank[ru]++;
                }
                maze.removeWallBetween(e[0], e[1], e[2], e[3]);
            }
        }
        return maze;
    }

    private int findRoot(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private List<Point> getNeighborsWithState(Maze maze, boolean[][] visited, int row, int col, boolean wantVisited) {
        List<Point> neighbors = new ArrayList<>(4);
        for (int[] dir : DIRECTIONS) {
            int nr = row + dir[0];
            int nc = col + dir[1];
            if (maze.inBounds(nr, nc) && visited[nr][nc] == wantVisited) {
                neighbors.add(new Point(nc, nr));
            }
        }
        return neighbors;
    }
}
