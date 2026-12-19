import database.DBConnection;
import gui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for ExpenseMate.
 * Launches the Swing GUI safely on the Event Dispatch Thread (EDT)
 * and checks MySQL availability without crashing when the database is offline.
 */
public class Main {

    public static void main(String[] args) {
        // Use cross-platform Look & Feel so custom Swing colors render consistently
        // on Windows, macOS, and Linux.
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fallback to default Swing Look & Feel if unavailable.
        }

        SwingUtilities.invokeLater(() -> {
            String dbError = DBConnection.testConnection();
            MainFrame frame = new MainFrame();
            frame.setVisible(true);

            if (dbError != null) {
                int choice = JOptionPane.showConfirmDialog(
                        frame,
                        "ExpenseMate started, but could not connect to MySQL:\n\n"
                                + dbError + "\n\n"
                                + "Would you like to open Database Settings now?",
                        "MySQL Connection Notice",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );
                if (choice == JOptionPane.YES_OPTION) {
                    frame.openDatabaseSettings();
                }
            }
        });
    }
}
