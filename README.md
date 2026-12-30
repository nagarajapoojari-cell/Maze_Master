# MAZE MASTER — Precision Labyrinth

A Java Swing & Java2D desktop labyrinth game featuring 3D extruded walls, 3D shaded heroes, procedural maze generation, shortest-path solving, in-maze power-ups, 2-player competitive mode, and a mobile HTML5 touch edition.

## Features
- **Maze Generation Algorithms:** Randomized DFS, Randomized Prim's, Randomized Kruskal's, and Multi-Path (Braided)
- **Pathfinding Solvers:** Breadth-First Search (BFS), A\* Search, and Dijkstra's Algorithm with explored-cell visualization
- **Game Modes:** 15-level progressive campaign (Beginner, Intermediate, Advanced), Free Play (`Easy`, `Medium`, `Hard`), and **2-Player Competitive Mode** (`WASD` vs `Arrow Keys`) with custom game/player names & character selection
- **Power-Ups:** Wall Phase (`W`), Path Pulse (`P`), and Time Freeze (`T`)
- **Audio & Intro:** Low-latency pre-rendered Java Sound SFX, ambient background music loop, and a skippable PlayStation-inspired startup intro
- **Device Optimization:** `High` / `Eco (Battery)` mode and on-screen D-Pad
- **Mobile Edition:** Self-contained touch/swipe HTML5 version in `mobile/index.html`

## Build & Run (Desktop)
```bat
javac -d out src\mazemaster\*.java
java -cp out mazemaster.Main
```

## Team (SMVITM — AI & ML, 2025–2026)
- K Aneesh Upadhya (`4MW25AI012`)
- Nagaraja (`4MW25AI017`)
- Vishwaroop (`4MW25AI051`)
- Vishwesh P Rao (`4MW25AI052`)
