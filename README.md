# MAZE MASTER — Precision Labyrinth

A **Java Swing & Java2D** desktop labyrinth game featuring **3D extruded walls**, **3D shaded heroes**, procedural maze generation, shortest-path solving, **2-player competitive racing**, **in-maze power-ups**, a **PlayStation-inspired startup intro**, and a **mobile-ready HTML5 touch edition**.

- **Download Desktop App (`MazeMaster.jar`):** https://github.com/nagarajapoojari-cell/Maze_Master/releases/latest/download/MazeMaster.jar
- **Live Web / Mobile Demo (GitHub Pages):** https://nagarajapoojari-cell.github.io/Maze_Master/
- **Instant Mirror Link (HTMLPreview):** https://htmlpreview.github.io/?https://github.com/nagarajapoojari-cell/Maze_Master/blob/main/index.html
- **Repository:** https://github.com/nagarajapoojari-cell/Maze_Master

---

## Key Features

### 1. 3D Visuals & Themes
- **3D Extruded Maze Walls:** Row-by-row painter's order extrusion with floor cast shadows, shaded front/side faces, raised top caps, and specular rim highlights (`MazeFloorRenderer`).
- **3D Volumetric Characters:** 15 distinct superhero figurines with spherical helmet shading, glossy visors, capes, shields, crowns, and ground shadows (`CharacterRenderer`).
- **4 Environment Themes:** Space / Galaxy (Levels 1–5), Jungle / Ancient Temple (Levels 6–10), Volcanic / Lava (Levels 11–13), and Futuristic Cyberpunk (Levels 14–15) with ambient particles (`MazeThemeManager`, `GameEffects`, `PortalRenderer`).

### 2. Maze Generation & Pathfinding Algorithms
- **4 Maze Generators (`MazeGenerator`):**
  - **DFS** (Iterative Randomized Depth-First Search)
  - **Prim's** (Randomized Prim's Frontier Algorithm)
  - **Kruskal's** (Randomized Kruskal's with Disjoint-Set / Union-Find)
  - **Multi-Path** (Braided maze with loops for competing shortest routes)
- **3 Pathfinding Solvers (`MazeSolver`):**
  - **BFS** (Breadth-First Search)
  - **A\*** (Manhattan-distance heuristic search)
  - **Dijkstra** (Uniform-cost priority-queue search)
- Displays **explored cells** alongside the reconstructed **shortest path** and reports visited cell count in `SESSION STATUS`.

### 3. Game Modes & Power-Ups
- **15-Level Campaign:** Beginner (`10×10`–`15×15`), Intermediate (`18×18`–`25×25`), and Advanced (`28×28`–`35×35`) with sequential unlocking.
- **Free Play Mode:** Instant Easy (`11×11`), Medium (`17×17`), and Hard (`25×25`) mazes.
- **2-Player Competitive Mode (`2P: ON`):** Real-time same-keyboard race from `(0, 0)` to the exit portal with customizable **Game Name**, **Player 1 / Player 2 Names**, and **15-Hero Character Selection**.
- **In-Maze Power-Ups (`PowerUp`):**
  - **`W` — Wall Phase (Cyan):** Next blocked move breaks/phases through an internal wall.
  - **`P` — Path Pulse (Lime):** Reveals the shortest path for `2.5s`.
  - **`T` — Time Freeze (Gold):** Freezes the game timer for `5s`.

### 4. Audio, Intro & Device Optimization
- **Pre-Rendered Low-Latency Audio (`SettingsManager`):** 16-bit 44.1 kHz PCM `Clip` pool for instant step, unlock, and victory SFX plus a seamless 12.8s ambient background music loop.
- **PlayStation-Style Startup Intro (`StartupIntroOverlay`):** Skippable (`Space` / `Enter` / `Esc` or `Skip Intro`) 60 FPS animated sequence on first launch, replayable from **Pause → Replay Intro**.
- **Device Optimization:** `High` / `Eco (Battery)` mode in Pause settings, on-screen touch/mouse D-Pad, and a standalone touch/swipe HTML5 version in `mobile/index.html` (`index.html`).

---

## Controls

| Mode | Action | Keys / Input |
| :--- | :--- | :--- |
| **1-Player** | Move | `WASD` or `Arrow Keys` or on-screen D-Pad |
| **2-Player** | Player 1 Move | `W` `A` `S` `D` |
| **2-Player** | Player 2 Move | `Arrow Keys` (`↑` `←` `↓` `→`) |
| **Global** | Reset Maze | `R` |
| **Global** | New Maze | `N` |
| **Global** | Pause / Settings | `P` or `Esc` |
| **Startup Intro** | Skip Intro | `Space`, `Enter`, `Esc`, or click `Skip Intro` |

---

## Project Structure

```text
Maze_Master/
├── index.html                          # Deployed web/mobile entry point
├── mobile/index.html                   # Standalone HTML5 touch/swipe edition
├── src/mazemaster/
│   ├── Main.java                       # Application entry point
│   ├── Maze.java                       # Grid model, Difficulty presets, collision checks
│   ├── MazeGenerator.java              # DFS, Prim's, Kruskal's, and Multi-Path generators
│   ├── MazeSolver.java                 # BFS, A*, and Dijkstra shortest-path solvers
│   ├── Player.java                     # Player coordinates and move counter
│   ├── PowerUp.java                    # Wall Phase, Path Pulse, Time Freeze definitions
│   ├── GameController.java             # Game loop, 1P/2P logic, scoring, power-ups
│   ├── GameTimer.java                  # Swing 1-second session timer
│   ├── MazeWindow.java                 # Main JFrame, HUD, dialogs, keybindings
│   ├── MazePanel.java                  # 3D-layered Java2D game canvas & overlays
│   ├── LevelSelectionPanel.java        # 15-level campaign grid UI
│   ├── MazeFloorRenderer.java          # 3D extruded walls & cached procedural floors
│   ├── CharacterRenderer.java          # 15 3D-shaded superhero sprites
│   ├── PortalRenderer.java             # Animated radial exit portal
│   ├── MazeThemeManager.java           # 15 level themes across 4 environments
│   ├── GameEffects.java                # Trail, ambient, and victory particle systems
│   ├── StartupIntroOverlay.java        # PlayStation-inspired startup intro
│   ├── LevelProgressManager.java       # Local persistence (level_progress.dat)
│   ├── LeaderboardManager.java         # Top-5 Player & AI records (leaderboard.dat)
│   └── SettingsManager.java            # Audio clips, music loop, preferences (settings.dat)
└── MAZE_MASTER_Report/                 # Academic project report (DOCX & PDF)
```

---

## Build & Run (Desktop)

**Prerequisites:** Java Development Kit (JDK 17 or higher; built & verified on JDK 26).

```bat
javac -d out src\mazemaster\*.java
java -cp out mazemaster.Main
```

Local progress, leaderboards, and settings are stored automatically in `%LOCALAPPDATA%\MazeMaster\` (or `~/.local/share/MazeMaster/` on Linux/macOS).

---

## Team — SMVITM (Dept. of AI & ML, 2025–2026)

1. **K Aneesh Upadhya** — `4MW25AI012`
2. **Nagaraja** — `4MW25AI017`
3. **Vishwaroop** — `4MW25AI051`
4. **Vishwesh P Rao** — `4MW25AI052`
