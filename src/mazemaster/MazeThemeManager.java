package mazemaster;

import java.awt.Color;
import java.util.List;

/**
 * Provides distinct visual environment themes for all 15 MAZE MASTER levels
 * grouped across Space/Galaxy (1-5), Jungle/Temple (6-10), Volcanic/Lava (11-13),
 * and Futuristic Cyberpunk (14-15), while preserving high maze readability.
 */
public class MazeThemeManager {

    public enum AmbientType {
        STARS,
        SPORES,
        EMBERS,
        CYBER_GRID
    }

    public record MazeTheme(
        int levelNumber,
        String environmentName,
        String description,
        AmbientType ambientType,
        Color canvasBg,
        Color floorColor,
        Color floorSecondary,
        Color gridLineColor,
        Color wallColor,
        Color wallHighlight,
        Color playerGlow,
        Color portalPrimary,
        Color portalSecondary,
        Color uiAccent
    ) {
        public Color[] particlePalette() {
            return new Color[] {portalPrimary, portalSecondary, new Color(0xE8, 0xE5, 0xDC)};
        }
    }

    private static final List<MazeTheme> THEMES = List.of(
        // LEVELS 1–5: SPACE / GALAXY THEME
        new MazeTheme(
            1, "Orbital Docking Bay",
            "Space station entry deck with starlight viewports.",
            AmbientType.STARS,
            new Color(0x0E, 0x12, 0x1C),
            new Color(0x1C, 0x24, 0x36),
            new Color(0x14, 0x1A, 0x28),
            new Color(0x2B, 0x38, 0x52),
            new Color(0x9C, 0xB6, 0xDE),
            new Color(0x52, 0xC4, 0xF0),
            new Color(0x52, 0xC4, 0xF0),
            new Color(0x52, 0xC4, 0xF0),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE2, 0xB8, 0x42)
        ),
        new MazeTheme(
            2, "Nebula Relay Sector",
            "Deep-space metallic corridor bathed in cosmic dust.",
            AmbientType.STARS,
            new Color(0x10, 0x11, 0x1F),
            new Color(0x21, 0x1F, 0x3B),
            new Color(0x16, 0x15, 0x2B),
            new Color(0x32, 0x30, 0x56),
            new Color(0xA6, 0xB8, 0xE6),
            new Color(0x7C, 0x9C, 0xF0),
            new Color(0x7C, 0x9C, 0xF0),
            new Color(0x7C, 0x9C, 0xF0),
            new Color(0xA7, 0xC9, 0x57),
            new Color(0xE2, 0xB8, 0x42)
        ),
        new MazeTheme(
            3, "Thunder Starfield",
            "Storm-charged galaxy sector crackling with golden arcs.",
            AmbientType.STARS,
            new Color(0x12, 0x11, 0x1E),
            new Color(0x23, 0x1E, 0x3D),
            new Color(0x17, 0x13, 0x2C),
            new Color(0x37, 0x2F, 0x5E),
            new Color(0xB4, 0xC0, 0xEA),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0x6D, 0x9D, 0xE6),
            new Color(0xE2, 0xB8, 0x42)
        ),
        new MazeTheme(
            4, "Astral Observatory",
            "High-orbit research array overlooking emerald nebulae.",
            AmbientType.STARS,
            new Color(0x0D, 0x15, 0x1A),
            new Color(0x17, 0x26, 0x2E),
            new Color(0x10, 0x1B, 0x22),
            new Color(0x25, 0x3D, 0x48),
            new Color(0x8E, 0xCC, 0xC4),
            new Color(0x6C, 0xE0, 0x8A),
            new Color(0x6C, 0xE0, 0x8A),
            new Color(0x6C, 0xE0, 0x8A),
            new Color(0x52, 0xC4, 0xF0),
            new Color(0xE2, 0xB8, 0x42)
        ),
        new MazeTheme(
            5, "Galactic Core",
            "Heart of the star cluster with radiant violet-gold rings.",
            AmbientType.STARS,
            new Color(0x13, 0x0F, 0x1C),
            new Color(0x24, 0x19, 0x36),
            new Color(0x18, 0x10, 0x24),
            new Color(0x3A, 0x29, 0x54),
            new Color(0xC6, 0xB0, 0xE8),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xA8, 0x82, 0xDD),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xA8, 0x82, 0xDD),
            new Color(0xE2, 0xB8, 0x42)
        ),

        // LEVELS 6–10: JUNGLE / ANCIENT TEMPLE THEME
        new MazeTheme(
            6, "Mossy Jungle Courtyard",
            "Overgrown stone flagstones framed by emerald moss.",
            AmbientType.SPORES,
            new Color(0x11, 0x16, 0x11),
            new Color(0x22, 0x2C, 0x20),
            new Color(0x18, 0x20, 0x17),
            new Color(0x32, 0x40, 0x2E),
            new Color(0xA2, 0xB8, 0x8C),
            new Color(0xA7, 0xC9, 0x57),
            new Color(0xA7, 0xC9, 0x57),
            new Color(0xA7, 0xC9, 0x57),
            new Color(0xD9, 0xA4, 0x41),
            new Color(0xA7, 0xC9, 0x57)
        ),
        new MazeTheme(
            7, "Vine Sanctuary",
            "Ancient canopy ruins with carved jade floor tiles.",
            AmbientType.SPORES,
            new Color(0x0F, 0x16, 0x14),
            new Color(0x1B, 0x2B, 0x25),
            new Color(0x13, 0x1F, 0x1B),
            new Color(0x2A, 0x42, 0x39),
            new Color(0x98, 0xC4, 0xB0),
            new Color(0x47, 0xC4, 0x96),
            new Color(0x47, 0xC4, 0x96),
            new Color(0x47, 0xC4, 0x96),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xA7, 0xC9, 0x57)
        ),
        new MazeTheme(
            8, "Mystic Sandstone Temple",
            "Warm carved sandstone blocks etched with arcane runes.",
            AmbientType.SPORES,
            new Color(0x17, 0x13, 0x0E),
            new Color(0x2E, 0x25, 0x1B),
            new Color(0x22, 0x1B, 0x13),
            new Color(0x44, 0x37, 0x28),
            new Color(0xD2, 0xBE, 0x96),
            new Color(0x47, 0xA8, 0x96),
            new Color(0xD9, 0xA4, 0x41),
            new Color(0x47, 0xA8, 0x96),
            new Color(0xD9, 0xA4, 0x41),
            new Color(0xE2, 0xB8, 0x42)
        ),
        new MazeTheme(
            9, "Sunlit Jungle Altar",
            "Sacred temple steps glowing with golden relic inlays.",
            AmbientType.SPORES,
            new Color(0x15, 0x15, 0x10),
            new Color(0x29, 0x28, 0x1C),
            new Color(0x1E, 0x1D, 0x14),
            new Color(0x3E, 0x3C, 0x2A),
            new Color(0xCE, 0xC6, 0x92),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xA7, 0xC9, 0x57),
            new Color(0xE2, 0xB8, 0x42)
        ),
        new MazeTheme(
            10, "Lost Temple Vault",
            "Deep subterranean ruin guarded by jade spirit seals.",
            AmbientType.SPORES,
            new Color(0x0E, 0x14, 0x13),
            new Color(0x1A, 0x26, 0x24),
            new Color(0x12, 0x1B, 0x19),
            new Color(0x29, 0x3B, 0x38),
            new Color(0x94, 0xC8, 0xBC),
            new Color(0x88, 0xC4, 0x4D),
            new Color(0x88, 0xC4, 0x4D),
            new Color(0x88, 0xC4, 0x4D),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xA7, 0xC9, 0x57)
        ),

        // LEVELS 11–13: VOLCANIC / LAVA THEME
        new MazeTheme(
            11, "Basalt Ridge",
            "Volcanic obsidian slabs veined with glowing ember cracks.",
            AmbientType.EMBERS,
            new Color(0x15, 0x0F, 0x0D),
            new Color(0x23, 0x18, 0x16),
            new Color(0x17, 0x10, 0x0E),
            new Color(0x3A, 0x27, 0x22),
            new Color(0xC8, 0x8A, 0x6E),
            new Color(0xE0, 0x7A, 0x38),
            new Color(0xE0, 0x7A, 0x38),
            new Color(0xE0, 0x7A, 0x38),
            new Color(0xD6, 0x49, 0x33),
            new Color(0xE0, 0x7A, 0x38)
        ),
        new MazeTheme(
            12, "Magma Forge",
            "Molten foundry floor with searing orange-red fissures.",
            AmbientType.EMBERS,
            new Color(0x17, 0x0E, 0x0C),
            new Color(0x26, 0x16, 0x13),
            new Color(0x19, 0x0E, 0x0C),
            new Color(0x40, 0x24, 0x1E),
            new Color(0xD4, 0x8C, 0x6A),
            new Color(0xE0, 0x52, 0x38),
            new Color(0xE0, 0x52, 0x38),
            new Color(0xE0, 0x52, 0x38),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE0, 0x7A, 0x38)
        ),
        new MazeTheme(
            13, "Caldera Core",
            "Volcanic chamber pulsing with golden-crimson magma.",
            AmbientType.EMBERS,
            new Color(0x16, 0x0D, 0x0E),
            new Color(0x24, 0x14, 0x16),
            new Color(0x18, 0x0C, 0x0E),
            new Color(0x3D, 0x21, 0x24),
            new Color(0xDC, 0xA0, 0x76),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE0, 0x52, 0x38),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE0, 0x7A, 0x38)
        ),

        // LEVELS 14–15: FUTURISTIC CYBERPUNK THEME
        new MazeTheme(
            14, "Cyber Grid Sector",
            "Futuristic cyberpunk deck with cyan and magenta traces.",
            AmbientType.CYBER_GRID,
            new Color(0x0D, 0x13, 0x19),
            new Color(0x15, 0x20, 0x2B),
            new Color(0x0E, 0x15, 0x1E),
            new Color(0x24, 0x38, 0x4A),
            new Color(0x88, 0xD6, 0xE8),
            new Color(0xD9, 0x5B, 0x96),
            new Color(0x3D, 0xD6, 0xD0),
            new Color(0x3D, 0xD6, 0xD0),
            new Color(0xD9, 0x5B, 0x96),
            new Color(0xE2, 0xB8, 0x42)
        ),
        new MazeTheme(
            15, "Apex Cyber Arena",
            "Grand futuristic cyberpunk arena with gold-cyan circuits.",
            AmbientType.CYBER_GRID,
            new Color(0x11, 0x11, 0x18),
            new Color(0x1B, 0x1A, 0x28),
            new Color(0x12, 0x11, 0x1C),
            new Color(0x2E, 0x2C, 0x44),
            new Color(0xE2, 0xC6, 0x7A),
            new Color(0x4E, 0xC8, 0xF0),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0xE2, 0xB8, 0x42),
            new Color(0x4E, 0xC8, 0xF0),
            new Color(0xE2, 0xB8, 0x42)
        )
    );

    public static MazeTheme getThemeForLevel(int levelNumber) {
        if (levelNumber >= 1 && levelNumber <= THEMES.size()) {
            return THEMES.get(levelNumber - 1);
        }
        return THEMES.get(0);
    }

    public static MazeTheme getThemeForDifficulty(Maze.Difficulty difficulty) {
        if (difficulty == null) {
            return THEMES.get(0);
        }
        return switch (difficulty) {
            case EASY -> THEMES.get(0);
            case MEDIUM -> THEMES.get(5);
            case HARD -> THEMES.get(13);
        };
    }
}
