package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BorderLayout;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.JPanel;

/**
 * Base class for navigable application screens.
 */
public abstract class ScreenPanel extends JPanel {

    protected final RepairService service;
    protected final ApplicationEventBus eventBus;
    private final Consumer<String> statusSink;

    protected ScreenPanel(
            RepairService service,
            ApplicationEventBus eventBus,
            Consumer<String> statusSink
    ) {
        super(new BorderLayout());
        this.service = Objects.requireNonNull(service, "service must not be null");
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus must not be null");
        this.statusSink = Objects.requireNonNull(statusSink, "statusSink must not be null");
    }

    public abstract void refreshData();

    protected void setStatus(String message) {
        statusSink.accept(message);
    }

    protected void showError(Throwable error) {
        String message = error.getMessage() == null
                ? error.getClass().getSimpleName()
                : error.getMessage();
        javax.swing.JOptionPane.showMessageDialog(
                this,
                message,
                "Action could not be completed",
                javax.swing.JOptionPane.ERROR_MESSAGE
        );
        setStatus("Error: " + message);
    }
}
