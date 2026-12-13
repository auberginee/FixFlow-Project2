package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.Repairer;
import edu.cjlu.fixtflow.domain.Skill;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Volunteer directory, skill registration and availability control.
 */
public final class RepairersPanel extends ScreenPanel {

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"ID", "Name", "Contact", "Skills", "Available"},
            0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel summary = Theme.tableFooter();

    public RepairersPanel(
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
                "Volunteer repairers",
                "Skills drive safe matching. Availability controls assignment."
        ), BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton toggle = Theme.secondaryButton("Toggle availability");
        toggle.addActionListener(event -> toggleAvailability());
        JButton add = Theme.primaryButton("Add repairer");
        add.addActionListener(event -> addRepairer());
        actions.add(toggle);
        actions.add(add);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel card = Theme.card();
        Theme.setColumnWidths(table, 80, 170, 260, 220, 100);
        card.add(Theme.scroll(table), BorderLayout.CENTER);
        card.add(summary, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        int selectedRow = table.getSelectedRow();
        model.setRowCount(0);
        for (Repairer repairer : service.getRepairers()) {
            model.addRow(new Object[] {
                repairer.getRepairerId(),
                repairer.getName(),
                repairer.getContact(),
                repairer.describeSkills(),
                repairer.isAvailable() ? "Yes" : "No"
            });
        }
        if (selectedRow >= 0 && selectedRow < model.getRowCount()) {
            table.setRowSelectionInterval(selectedRow, selectedRow);
        }
        long available = service.getRepairers().stream()
                .filter(repairer -> repairer.isAvailable())
                .count();
        summary.setText(
                service.getRepairers().size()
                        + " repairers  ·  "
                        + available
                        + " available"
        );
    }

    private void addRepairer() {
        JTextField repairerId = Theme.textField();
        repairerId.setText(service.nextRepairerId());
        JTextField name = Theme.textField();
        JTextField contact = Theme.textField();
        Map<Skill, JCheckBox> skillBoxes = new EnumMap<>(Skill.class);
        JPanel skillPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        skillPanel.setOpaque(false);
        for (Skill skill : Skill.values()) {
            JCheckBox box = new JCheckBox(skill.name());
            box.setOpaque(false);
            box.setFont(Theme.FONT);
            skillBoxes.put(skill, box);
            skillPanel.add(box);
        }
        JCheckBox available = new JCheckBox("Available for assignment", true);
        available.setOpaque(false);

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        form.add(new JLabel("Repairer ID"));
        form.add(repairerId);
        form.add(new JLabel("Full name"));
        form.add(name);
        form.add(new JLabel("Contact"));
        form.add(contact);
        form.add(new JLabel("Skills"));
        form.add(skillPanel);
        form.add(new JLabel());
        form.add(available);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Add volunteer repairer",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Set<Skill> skills = EnumSet.noneOf(Skill.class);
            skillBoxes.forEach((skill, box) -> {
                if (box.isSelected()) {
                    skills.add(skill);
                }
            });
            service.addRepairer(new Repairer(
                    repairerId.getText(),
                    name.getText(),
                    contact.getText(),
                    skills,
                    available.isSelected()
            ));
            eventBus.publish(ApplicationEventBus.ChangeType.REPAIRER);
            setStatus("Repairer added and saved.");
        } catch (RuntimeException error) {
            showError(error);
        }
    }

    private void toggleAvailability() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Select a repairer first.",
                    "No repairer selected",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        String repairerId = model.getValueAt(row, 0).toString();
        Repairer repairer = service.getRepairers().stream()
                .filter(item -> item.getRepairerId().equals(repairerId))
                .findFirst()
                .orElseThrow();
        try {
            service.setRepairerAvailability(repairerId, !repairer.isAvailable());
            eventBus.publish(ApplicationEventBus.ChangeType.REPAIRER);
            setStatus("Repairer availability updated.");
        } catch (RuntimeException error) {
            showError(error);
        }
    }
}
