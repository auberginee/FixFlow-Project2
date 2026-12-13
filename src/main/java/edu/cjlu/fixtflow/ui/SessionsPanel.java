package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Repair session creation and capacity screen.
 */
public final class SessionsPanel extends ScreenPanel {

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {
                "ID", "Date", "Hours", "Location", "Capacity", "Queued",
                "Waitlist", "Open"
            },
            0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel summary = Theme.tableFooter();

    public SessionsPanel(
            RepairService service,
            ApplicationEventBus eventBus,
            Consumer<String> statusSink
    ) {
        super(service, eventBus, statusSink);
        setBackground(Theme.CARD);
        build();
        refreshData();
        eventBus.subscribe(change -> refreshData());
    }

    private void build() {
        setBackground(Theme.CARD);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)
        ));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.screenHeader(
                "Clinic sessions",
                "Set capacity, hours and location. Full sessions use a waitlist."
        ), BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton close = Theme.dangerButton("Close selected");
        close.addActionListener(event -> closeSession());
        JButton add = Theme.primaryButton("Create session");
        add.addActionListener(event -> addSession());
        actions.add(close);
        actions.add(add);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel card = Theme.card();
        Theme.setColumnWidths(table, 80, 110, 130, 250, 90, 80, 80, 80);
        card.add(Theme.scroll(table), BorderLayout.CENTER);
        card.add(summary, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        int selectedRow = table.getSelectedRow();
        model.setRowCount(0);
        for (RepairSession session : service.getSessions()) {
            model.addRow(new Object[] {
                session.getSessionId(),
                session.getDate(),
                session.getStartTime() + " - " + session.getEndTime(),
                session.getLocation(),
                session.getCapacity(),
                session.getQueuedJobIds().size(),
                session.getWaitlistedJobIds().size(),
                session.isOpen() ? "Yes" : "No"
            });
        }
        if (selectedRow >= 0 && selectedRow < model.getRowCount()) {
            table.setRowSelectionInterval(selectedRow, selectedRow);
        }
        long open = service.getSessions().stream()
                .filter(RepairSession::isOpen)
                .count();
        summary.setText(
                service.getSessions().size()
                        + " clinic sessions  ·  "
                        + open
                        + " open"
        );
    }

    private void addSession() {
        JTextField sessionId = Theme.textField();
        sessionId.setText(service.nextSessionId());
        JTextField date = Theme.textField();
        date.setText(LocalDate.now().plusDays(1).toString());
        JTextField start = Theme.textField();
        start.setText("13:00");
        JTextField end = Theme.textField();
        end.setText("17:00");
        JTextField location = Theme.textField();
        location.setText("Student Centre");
        JTextField capacity = Theme.textField();
        capacity.setText("8");

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        form.add(new JLabel("Session ID"));
        form.add(sessionId);
        form.add(new JLabel("Date (YYYY-MM-DD)"));
        form.add(date);
        form.add(new JLabel("Start (HH:MM)"));
        form.add(start);
        form.add(new JLabel("End (HH:MM)"));
        form.add(end);
        form.add(new JLabel("Location"));
        form.add(location);
        form.add(new JLabel("Queue capacity"));
        form.add(capacity);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Create repair session",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            LocalDate parsedDate = LocalDate.parse(date.getText().trim());
            LocalTime parsedStart = LocalTime.parse(start.getText().trim());
            LocalTime parsedEnd = LocalTime.parse(end.getText().trim());
            int parsedCapacity = Integer.parseInt(capacity.getText().trim());
            service.createSession(new RepairSession(
                    sessionId.getText(),
                    parsedDate,
                    parsedStart,
                    parsedEnd,
                    location.getText(),
                    parsedCapacity
            ));
            eventBus.publish(ApplicationEventBus.ChangeType.SESSION);
            setStatus("Repair session created and saved.");
        } catch (DateTimeParseException error) {
            showError(new IllegalArgumentException("Use YYYY-MM-DD for dates and HH:MM for times."));
        } catch (NumberFormatException error) {
            showError(new IllegalArgumentException("Capacity must be a whole number."));
        } catch (RuntimeException error) {
            showError(error);
        }
    }

    private void closeSession() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Select a session first.",
                    "No session selected",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        String sessionId = model.getValueAt(row, 0).toString();
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Close session " + sessionId + "? Existing jobs remain available.",
                "Close session",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.closeSession(sessionId);
            eventBus.publish(ApplicationEventBus.ChangeType.SESSION);
            setStatus("Session closed. New job registrations are blocked.");
        } catch (RuntimeException error) {
            showError(error);
        }
    }
}
