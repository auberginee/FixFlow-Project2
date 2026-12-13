package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Event-driven operational overview for statistics, recent jobs and pipeline status.
 */
public final class DashboardPanel extends ScreenPanel {

    private final JLabel totalJobsValue = metricValue();
    private final JLabel activeJobsValue = metricValue();
    private final JLabel waitingPartsValue = metricValue();
    private final JLabel collectedValue = metricValue();
    private final JPanel statusGrid = new JPanel(new GridLayout(0, 2, 12, 8));
    private final DefaultTableModel recentJobsModel = new DefaultTableModel(
            new Object[] {"Job", "Visitor", "Item", "Status"},
            0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable recentJobsTable = new JTable(recentJobsModel);
    private final CardLayout recentContentCards = new CardLayout();
    private final JPanel recentContent = new JPanel(recentContentCards);

    public DashboardPanel(
            RepairService service,
            ApplicationEventBus eventBus,
            Consumer<String> statusSink
    ) {
        super(service, eventBus, statusSink);
        setBackground(Theme.CANVAS);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        build();
        refreshData();
        eventBus.subscribe(change -> refreshData());
    }

    private void build() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.screenHeader(
                "Overview",
                "Operational statistics, recent repair activity and lifecycle distribution."
        ), BorderLayout.WEST);
        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.addActionListener(event -> refreshData());
        header.add(refresh, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JPanel metrics = new JPanel(new GridLayout(1, 4, 14, 14));
        metrics.setOpaque(false);
        metrics.add(metricCard("Total repair jobs", totalJobsValue, new Color(228, 242, 237)));
        metrics.add(metricCard("Active repairs", activeJobsValue, new Color(234, 242, 246)));
        metrics.add(metricCard("Waiting for parts", waitingPartsValue, new Color(253, 239, 218)));
        metrics.add(metricCard("Items collected", collectedValue, new Color(238, 239, 249)));
        body.add(metrics);
        body.add(javax.swing.Box.createVerticalStrut(18));

        JPanel lower = new JPanel(new GridLayout(1, 2, 18, 18));
        lower.setOpaque(false);

        JPanel recentCard = Theme.card();
        recentCard.add(sectionTitle("Recent repair jobs"), BorderLayout.NORTH);
        recentContent.setOpaque(false);
        recentJobsTable.setFillsViewportHeight(true);
        recentJobsTable.setRowHeight(29);
        recentJobsTable.setFont(Theme.FONT_SMALL);
        recentJobsTable.setForeground(Theme.INK);
        recentJobsTable.setBackground(Color.WHITE);
        recentJobsTable.setShowVerticalLines(false);
        recentJobsTable.setGridColor(new Color(236, 241, 240));
        recentJobsTable.getTableHeader().setFont(Theme.FONT_SMALL);
        recentJobsTable.getTableHeader().setForeground(Theme.MUTED);
        recentJobsTable.getTableHeader().setBackground(new Color(241, 246, 244));
        JScrollPane recentScroll = new JScrollPane(recentJobsTable);
        recentScroll.setBorder(Theme.roundedHintBorder());
        recentContent.add(recentScroll, "table");

        JLabel empty = new JLabel("No repair jobs registered yet.", SwingConstants.CENTER);
        empty.setFont(Theme.FONT);
        empty.setForeground(Theme.MUTED);
        empty.setOpaque(true);
        empty.setBackground(Color.WHITE);
        empty.setBorder(Theme.roundedHintBorder());
        recentContent.add(empty, "empty");
        recentCard.add(recentContent, BorderLayout.CENTER);
        lower.add(recentCard);

        JPanel statusCard = Theme.card();
        statusCard.add(sectionTitle("Repair status distribution"), BorderLayout.NORTH);
        statusGrid.setOpaque(false);
        statusCard.add(statusGrid, BorderLayout.CENTER);
        lower.add(statusCard);

        body.add(lower);
        JScrollPane bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false);
        bodyScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(bodyScroll, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        try {
            Map<RepairStatus, Integer> counts = service.getStatusCounts();
            int active = counts.getOrDefault(RepairStatus.ASSIGNED, 0)
                    + counts.getOrDefault(RepairStatus.IN_REPAIR, 0)
                    + counts.getOrDefault(RepairStatus.WAITING_FOR_PART, 0);
            totalJobsValue.setText(Integer.toString(service.getJobs().size()));
            activeJobsValue.setText(Integer.toString(active));
            waitingPartsValue.setText(Integer.toString(
                    counts.getOrDefault(RepairStatus.WAITING_FOR_PART, 0)
            ));
            collectedValue.setText(Integer.toString(
                    counts.getOrDefault(RepairStatus.COLLECTED, 0)
            ));

            recentJobsModel.setRowCount(0);
            List<RepairJob> recentJobs = service.getJobs().stream()
                    .sorted(Comparator.comparing(RepairJob::getJobId).reversed())
                    .limit(6)
                    .toList();
            for (RepairJob job : recentJobs) {
                recentJobsModel.addRow(new Object[] {
                    job.getJobId(),
                    job.getVisitor().getName(),
                    job.getItem().getDescription(),
                    job.getStatus()
                });
            }
            recentContentCards.show(
                    recentContent,
                    recentJobs.isEmpty() ? "empty" : "table"
            );

            statusGrid.removeAll();
            addStatus("Registered", counts.getOrDefault(RepairStatus.REGISTERED, 0));
            addStatus("Queued", counts.getOrDefault(RepairStatus.QUEUED, 0));
            addStatus("Waitlisted", counts.getOrDefault(RepairStatus.WAITLISTED, 0));
            addStatus("Assigned", counts.getOrDefault(RepairStatus.ASSIGNED, 0));
            addStatus("In repair", counts.getOrDefault(RepairStatus.IN_REPAIR, 0));
            addStatus(
                    "Waiting for part",
                    counts.getOrDefault(RepairStatus.WAITING_FOR_PART, 0)
            );
            addStatus("Completed", counts.getOrDefault(RepairStatus.COMPLETED, 0));
            addStatus("Refer/unrepairable",
                    counts.getOrDefault(RepairStatus.REFERRED, 0)
                            + counts.getOrDefault(RepairStatus.UNREPAIRABLE, 0));
            addStatus("Collected", counts.getOrDefault(RepairStatus.COLLECTED, 0));
            statusGrid.revalidate();
            statusGrid.repaint();
        } catch (RuntimeException error) {
            totalJobsValue.setText("!");
            activeJobsValue.setText("!");
            waitingPartsValue.setText("!");
            collectedValue.setText("!");
        }
    }

    private JPanel metricCard(String label, JLabel value, Color background) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(background);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.darker()),
                BorderFactory.createEmptyBorder(16, 17, 16, 17)
        ));
        JLabel caption = new JLabel(label.toUpperCase());
        caption.setForeground(Theme.MUTED);
        caption.setFont(Theme.FONT_SMALL);
        card.add(caption, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private static JLabel metricValue() {
        JLabel label = new JLabel("0");
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 30));
        label.setForeground(Theme.INK);
        return label;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BOLD);
        label.setForeground(Theme.INK);
        return label;
    }

    private void addStatus(String label, int count) {
        JPanel item = new JPanel(new BorderLayout(10, 0));
        item.setOpaque(false);
        item.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(8, 2, 8, 2)
        ));
        JLabel name = new JLabel(label);
        name.setForeground(Theme.MUTED);
        name.setFont(Theme.FONT);
        JLabel value = new JLabel(Integer.toString(count));
        value.setForeground(Theme.INK);
        value.setFont(Theme.FONT_BOLD);
        item.add(name, BorderLayout.CENTER);
        item.add(value, BorderLayout.EAST);
        statusGrid.add(item);
    }
}
