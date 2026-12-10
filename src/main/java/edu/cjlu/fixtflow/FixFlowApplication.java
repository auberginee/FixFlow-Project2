package edu.cjlu.fixtflow;

import edu.cjlu.fixtflow.database.DatabaseManager;
import edu.cjlu.fixtflow.repository.DerbyRepairRepository;
import edu.cjlu.fixtflow.service.RepairService;
import edu.cjlu.fixtflow.service.SkillBasedRepairerMatcher;
import edu.cjlu.fixtflow.ui.ApplicationEventBus;
import edu.cjlu.fixtflow.ui.MainFrame;
import javax.swing.SwingUtilities;

/**
 * Project 2 application entry point.
 */
public final class FixFlowApplication {

    private FixFlowApplication() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseManager database = DatabaseManager.INSTANCE;
                RepairService service = new RepairService(
                        new DerbyRepairRepository(database),
                        new SkillBasedRepairerMatcher()
                );
                ApplicationEventBus eventBus = new ApplicationEventBus();
                MainFrame frame = new MainFrame(service, eventBus);
                frame.setVisible(true);
                Runtime.getRuntime().addShutdownHook(
                        new Thread(database::shutdown, "fixflow-db-shutdown")
                );
            } catch (RuntimeException error) {
                error.printStackTrace();
                javax.swing.JOptionPane.showMessageDialog(
                        null,
                        "FixFlow could not start.\n\n" + error.getMessage(),
                        "Startup error",
                        javax.swing.JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
