package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.AppointmentType;
import edu.cjlu.fixtflow.domain.BicycleItem;
import edu.cjlu.fixtflow.domain.ElectronicItem;
import edu.cjlu.fixtflow.domain.RepairItem;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.TextileItem;
import edu.cjlu.fixtflow.domain.Visitor;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Searchable repair job board with registration, assignment and status flows.
 */
public final class JobsPanel extends ScreenPanel {

    private static final DateTimeFormatter SESSION_DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {
                "Job", "Visitor", "Item", "Category", "Session", "Status",
                "Repairer", "Fault", "Outcome"
            },
            0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField searchField = Theme.textField();
    private final JLabel summary = Theme.tableFooter();

    public JobsPanel(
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
                "Repair jobs",
                "Register demand, match skills and move each item through its lifecycle."
        ), BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton create = Theme.primaryButton("New repair job");
        create.addActionListener(event -> registerJob());
        JButton assign = Theme.secondaryButton("Assign repairer");
        assign.addActionListener(event -> assignSelectedJob());
        JButton update = Theme.secondaryButton("Update status");
        update.addActionListener(event -> updateSelectedStatus());
        actions.add(create);
        actions.add(assign);
        actions.add(update);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel card = Theme.card();
        JPanel searchBar = new JPanel(new BorderLayout(10, 0));
        searchBar.setOpaque(false);
        searchField.setToolTipText("Search job ID, visitor, status, item or fault");
        searchField.setPreferredSize(new Dimension(360, 36));
        searchField.addActionListener(event -> refreshData());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshData();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshData();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshData();
            }
        });
        JPanel searchLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchLeft.setOpaque(false);
        searchLeft.add(new JLabel("Find jobs"));
        searchLeft.add(searchField);
        searchBar.add(searchLeft, BorderLayout.WEST);

        JPanel searchRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchRight.setOpaque(false);
        JButton clear = Theme.secondaryButton("Clear");
        clear.addActionListener(event -> searchField.setText(""));
        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.addActionListener(event -> refreshData());
        searchRight.add(clear);
        searchRight.add(refresh);
        searchBar.add(searchRight, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(searchBar, BorderLayout.NORTH);
        card.add(top, BorderLayout.NORTH);
        Theme.setColumnWidths(table, 65, 105, 145, 95, 75, 110, 105, 150, 150);
        card.add(Theme.scroll(table), BorderLayout.CENTER);
        card.add(summary, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        String selectedJobId = selectedJobId();
        model.setRowCount(0);
        List<RepairJob> jobs = service.searchJobs(searchField.getText());
        for (RepairJob job : jobs) {
            model.addRow(new Object[] {
                job.getJobId(),
                job.getVisitor().getName(),
                job.getItem().getDescription(),
                job.getItem().getItemType(),
                job.getSession().getSessionId(),
                job.getStatus(),
                job.getAssignedRepairer().map(Repairer::getName).orElse("-"),
                job.getItem().getFaultDescription(),
                job.getOutcomeNote().isBlank() ? "-" : job.getOutcomeNote()
            });
        }
        if (selectedJobId != null) {
            for (int row = 0; row < model.getRowCount(); row++) {
                if (selectedJobId.equals(model.getValueAt(row, 0))) {
                    table.setRowSelectionInterval(row, row);
                    break;
                }
            }
        }
        long queued = jobs.stream()
                .filter(job -> job.getStatus() == RepairStatus.QUEUED)
                .count();
        summary.setText(
                jobs.size()
                        + " repair jobs  ·  "
                        + queued
                        + " queued"
        );
    }

    private void registerJob() {
        if (service.getVisitors().isEmpty()) {
            showInformation("Register a visitor before creating a repair job.");
            return;
        }
        List<RepairSession> openSessions = service.getSessions().stream()
                .filter(RepairSession::isOpen)
                .toList();
        if (openSessions.isEmpty()) {
            showInformation("Create an open repair session before creating a repair job.");
            return;
        }

        JTextField jobId = Theme.textField();
        jobId.setText(service.nextJobId());
        jobId.setEditable(false);
        JTextField itemId = Theme.textField();
        itemId.setText(service.nextItemId());
        itemId.setEditable(false);

        JComboBox<Choice<Visitor>> visitorChoice = new JComboBox<>();
        for (Visitor visitor : service.getVisitors()) {
            visitorChoice.addItem(new Choice<>(visitor, visitor.getDisplayName()));
        }
        JComboBox<Choice<RepairSession>> sessionChoice = new JComboBox<>();
        for (RepairSession session : openSessions) {
            String label = session.getSessionId() + "  |  "
                    + session.getDate().format(SESSION_DATE) + "  |  "
                    + session.getLocation() + "  |  "
                    + session.getRemainingPlaces() + " places";
            sessionChoice.addItem(new Choice<>(session, label));
        }
        JComboBox<AppointmentType> appointmentChoice =
                new JComboBox<>(AppointmentType.values());
        JComboBox<String> categoryChoice =
                new JComboBox<>(new String[] {"Electronic", "Textile", "Bicycle"});
        JTextField description = Theme.textField();
        JTextField fault = Theme.textField();
        JLabel detailLabel = new JLabel("Voltage class");
        JTextField detail = Theme.textField();
        JCheckBox flag = new JCheckBox("Battery present");
        flag.setOpaque(false);

        categoryChoice.addActionListener(event -> {
            switch (categoryChoice.getSelectedIndex()) {
                case 0 -> {
                    detailLabel.setText("Voltage class");
                    flag.setText("Battery present");
                }
                case 1 -> {
                    detailLabel.setText("Material");
                    flag.setText("Washable");
                }
                default -> {
                    detailLabel.setText("Bicycle type");
                    flag.setText("Brake issue");
                }
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 9));
        form.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        form.add(new JLabel("Job ID"));
        form.add(jobId);
        form.add(new JLabel("Visitor"));
        form.add(visitorChoice);
        form.add(new JLabel("Open session"));
        form.add(sessionChoice);
        form.add(new JLabel("Appointment"));
        form.add(appointmentChoice);
        form.add(new JLabel("Item ID"));
        form.add(itemId);
        form.add(new JLabel("Item category"));
        form.add(categoryChoice);
        form.add(new JLabel("Item description"));
        form.add(description);
        form.add(new JLabel("Fault description"));
        form.add(fault);
        form.add(detailLabel);
        form.add(detail);
        form.add(new JLabel());
        form.add(flag);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Register repair job",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            Choice<Visitor> visitor = selectedChoice(visitorChoice);
            Choice<RepairSession> session = selectedChoice(sessionChoice);
            RepairItem item = createItem(
                    categoryChoice.getSelectedIndex(),
                    itemId.getText(),
                    description.getText(),
                    fault.getText(),
                    detail.getText(),
                    flag.isSelected()
            );
            RepairJob job = new RepairJob(
                    jobId.getText(),
                    visitor.value(),
                    session.value(),
                    item,
                    (AppointmentType) appointmentChoice.getSelectedItem()
            );
            service.registerRepairJob(job);
            eventBus.publish(ApplicationEventBus.ChangeType.JOB);
            setStatus("Job " + job.getJobId() + " registered as " + job.getStatus() + ".");
        } catch (RuntimeException error) {
            showError(error);
        }
    }

    private void assignSelectedJob() {
        RepairJob job = selectedJob();
        if (job == null) {
            showInformation("Select a repair job first.");
            return;
        }
        if (job.getStatus() == RepairStatus.WAITLISTED) {
            int promote = JOptionPane.showConfirmDialog(
                    this,
                    "This job is waitlisted. Promote it to the queue now?",
                    "Promote waitlisted job",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );
            if (promote != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                if (!service.promoteFromWaitlist(job.getJobId())) {
                    showInformation("The session is still full. No queue place is available.");
                    return;
                }
                job = service.findJob(job.getJobId()).orElseThrow();
                eventBus.publish(ApplicationEventBus.ChangeType.JOB);
            } catch (RuntimeException error) {
                showError(error);
                return;
            }
        }
        if (job.getStatus() != RepairStatus.QUEUED) {
            showInformation("Only queued jobs can be assigned.");
            return;
        }

        List<Repairer> eligible = service.findEligibleRepairers(job.getJobId());
        if (eligible.isEmpty()) {
            showInformation("No repairer currently satisfies the matching rules for this job.");
            return;
        }
        JComboBox<Choice<Repairer>> repairerChoice = new JComboBox<>();
        for (Repairer repairer : eligible) {
            String label = repairer.getName() + "  |  "
                    + repairer.getRepairerId() + "  |  "
                    + repairer.describeSkills();
            repairerChoice.addItem(new Choice<>(repairer, label));
        }
        int result = JOptionPane.showConfirmDialog(
                this,
                repairerChoice,
                "Assign repairer to " + job.getJobId(),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Choice<Repairer> choice = selectedChoice(repairerChoice);
            service.assignRepairer(job.getJobId(), choice.value().getRepairerId());
            eventBus.publish(ApplicationEventBus.ChangeType.JOB);
            setStatus("Repairer assigned. Job is ready to start repair.");
        } catch (RuntimeException error) {
            showError(error);
        }
    }

    private void updateSelectedStatus() {
        RepairJob job = selectedJob();
        if (job == null) {
            showInformation("Select a repair job first.");
            return;
        }
        if (job.getStatus() == RepairStatus.WAITLISTED) {
            try {
                if (service.promoteFromWaitlist(job.getJobId())) {
                    eventBus.publish(ApplicationEventBus.ChangeType.JOB);
                    setStatus("Waitlisted job promoted to the queue.");
                } else {
                    showInformation("The session is still full. The job remains waitlisted.");
                }
            } catch (RuntimeException error) {
                showError(error);
            }
            return;
        }

        List<RepairStatus> nextStatuses = new ArrayList<>(job.getAllowedNextStatuses());
        nextStatuses.sort(Enum::compareTo);
        if (nextStatuses.isEmpty()) {
            showInformation("This job has reached its final status.");
            return;
        }
        JComboBox<RepairStatus> statusChoice =
                new JComboBox<>(new DefaultComboBoxModel<>(nextStatuses.toArray(RepairStatus[]::new)));
        int result = JOptionPane.showConfirmDialog(
                this,
                statusChoice,
                "Update job " + job.getJobId() + " from " + job.getStatus(),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        RepairStatus nextStatus = (RepairStatus) statusChoice.getSelectedItem();
        try {
            if (nextStatus.requiresOutcomeNote() && job.getOutcomeNote().isBlank()) {
                String note = JOptionPane.showInputDialog(
                        this,
                        "Enter the repair outcome for " + job.getJobId() + ":",
                        "Outcome note",
                        JOptionPane.PLAIN_MESSAGE
                );
                if (note == null) {
                    return;
                }
                service.recordOutcome(job.getJobId(), note);
            }
            service.changeJobStatus(job.getJobId(), nextStatus);
            eventBus.publish(ApplicationEventBus.ChangeType.JOB);
            setStatus("Job " + job.getJobId() + " moved to " + nextStatus + ".");
        } catch (RuntimeException error) {
            showError(error);
        }
    }

    private RepairJob selectedJob() {
        String jobId = selectedJobId();
        if (jobId == null) {
            return null;
        }
        return service.findJob(jobId).orElse(null);
    }

    private String selectedJobId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return model.getValueAt(row, 0).toString();
    }

    private static RepairItem createItem(
            int category,
            String itemId,
            String description,
            String fault,
            String detail,
            boolean flag
    ) {
        return switch (category) {
            case 0 -> new ElectronicItem(itemId, description, fault, detail, flag);
            case 1 -> new TextileItem(itemId, description, fault, detail, flag);
            case 2 -> new BicycleItem(itemId, description, fault, detail, flag);
            default -> throw new IllegalArgumentException("Unknown item category");
        };
    }

    private static <T> Choice<T> selectedChoice(JComboBox<Choice<T>> comboBox) {
        Object selected = comboBox.getSelectedItem();
        if (!(selected instanceof Choice<?> choice)) {
            throw new IllegalStateException("Select an item from the list");
        }
        @SuppressWarnings("unchecked")
        Choice<T> typed = (Choice<T>) choice;
        return typed;
    }

    private void showInformation(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "FixFlow",
                JOptionPane.INFORMATION_MESSAGE
        );
        setStatus(message);
    }

    private record Choice<T>(T value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
