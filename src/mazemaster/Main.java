package mazemaster;

import javax.swing.SwingUtilities;

/**
 * Application entry point for MAZE MASTER.
 */
public class Main {

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            MazeWindow window = new MazeWindow();
            window.setVisible(true);
        });
    }
}
