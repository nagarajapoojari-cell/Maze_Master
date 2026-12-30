package mazemaster;

import java.awt.Color;

/**
 * Represents an in-maze collectible power-up orb.
 */
public record PowerUp(int row, int col, Type type) {

    public enum Type {
        WALL_PHASE("WALL PHASE", "Next blocked move phases through a wall!", new Color(0x52, 0xC4, 0xF0)),
        PATH_PULSE("PATH PULSE", "Shortest path revealed for 2.5s!", new Color(0xA7, 0xC9, 0x57)),
        TIME_FREEZE("TIME FREEZE", "Timer frozen for 5s!", new Color(0xE2, 0xB8, 0x42));

        private final String label;
        private final String description;
        private final Color color;

        Type(String label, String description, Color color) {
            this.label = label;
            this.description = description;
            this.color = color;
        }

        public String getLabel() {
            return label;
        }

        public String getDescription() {
            return description;
        }

        public Color getColor() {
            return color;
        }
    }
}
