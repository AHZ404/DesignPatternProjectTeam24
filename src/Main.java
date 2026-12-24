import app.App;
import ui.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Starts the program. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            try {
                new App().showLogin();
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(null, "The database could not be opened: " + ex.getMessage(),
                        "Cannot start", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
