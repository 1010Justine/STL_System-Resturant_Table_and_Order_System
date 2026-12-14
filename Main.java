import javax.swing.SwingUtilities;

import gui.MainFrame;

/** Launches the Pamana restaurant desktop application. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}