package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.Visitor;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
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
 * Visitor directory and registration screen.
 */
public final class VisitorsPanel extends ScreenPanel {

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"ID", "Name", "Email", "Phone", "Jobs"},
            0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public VisitorsPanel(
            RepairService service,
            ApplicationEventBus eventBus,
            Consumer<String> statusSink
    ) {
        super(service, eventBus, statusSink);
        setBackground(Theme.CANVAS);
        build();
        refreshData();
        eventBus.subscribe(change -> refreshData());
    }

    private void build() {
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.screenHeader(
                "Visitors",
                "Register people and see every repair request linked to them."
        ), BorderLayout.WEST);
        JButton add = Theme.primaryButton("Register visitor");
        add.addActionListener(event -> addVisitor());
        header.add(add, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel card = Theme.card();
        card.add(table.getTableHeader(), BorderLayout.NORTH);
        card.add(Theme.scroll(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        int selectedRow = table.getSelectedRow();
        model.setRowCount(0);
        for (Visitor visitor : service.getVisitors()) {
            model.addRow(new Object[] {
                visitor.getVisitorId(),
                visitor.getName(),
                visitor.getEmail(),
                visitor.getPhone(),
                visitor.getJobIds().size()
            });
        }
        if (selectedRow >= 0 && selectedRow < model.getRowCount()) {
            table.setRowSelectionInterval(selectedRow, selectedRow);
        }
    }

    private void addVisitor() {
        JTextField visitorId = Theme.textField();
        visitorId.setText(service.nextVisitorId());
        JTextField name = Theme.textField();
        JTextField email = Theme.textField();
        JTextField phone = Theme.textField();

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));
        form.add(new JLabel("Visitor ID"));
        form.add(visitorId);
        form.add(new JLabel("Full name"));
        form.add(name);
        form.add(new JLabel("Email"));
        form.add(email);
        form.add(new JLabel("Phone"));
        form.add(phone);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Register visitor",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            service.addVisitor(new Visitor(
                    visitorId.getText(),
                    name.getText(),
                    email.getText(),
                    phone.getText()
            ));
            eventBus.publish(ApplicationEventBus.ChangeType.VISITOR);
            setStatus("Visitor registered and saved.");
        } catch (RuntimeException error) {
            showError(error);
        }
    }
}
