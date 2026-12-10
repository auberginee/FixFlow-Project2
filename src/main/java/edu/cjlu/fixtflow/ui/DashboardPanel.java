package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * Event-driven operational overview and impact report.
 */
public final class DashboardPanel extends ScreenPanel {

    private final JLabel visitorsValue = metricValue();
    private final JLabel repairersValue = metricValue();
    private final JLabel sessionsValue = metricValue();
    private final JLabel jobsValue = metricValue();
    private final JPanel statusGrid = new JPanel(new GridLayout(0, 3, 12, 12));
    private final JTextArea reportArea = new JTextArea();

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
                "Operations dashboard",
                "A live view of repair demand, capacity and completed impact."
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
        metrics.add(metricCard("Registered visitors", visitorsValue, new Color(228, 242, 237)));
        metrics.add(metricCard("Volunteer repairers", repairersValue, new Color(238, 239, 249)));
        metrics.add(metricCard("Open sessions", sessionsValue, new Color(253, 239, 218)));
        metrics.add(metricCard("Repair jobs", jobsValue, new Color(234, 242, 246)));
        body.add(metrics);
        body.add(javax.swing.Box.createVerticalStrut(18));

        JPanel lower = new JPanel(new GridLayout(1, 2, 18, 18));
        lower.setOpaque(false);

        JPanel statusCard = Theme.card();
        statusCard.add(sectionTitle("Repair pipeline"), BorderLayout.NORTH);
        statusGrid.setOpaque(false);
        statusCard.add(statusGrid, BorderLayout.CENTER);
        lower.add(statusCard);

        JPanel reportCard = Theme.card();
        reportCard.add(sectionTitle("Impact report"), BorderLayout.NORTH);
        reportArea.setEditable(false);
        reportArea.setFont(new Font("Cascadia Mono", Font.PLAIN, 13));
        reportArea.setForeground(Theme.INK);
        reportArea.setBackground(new Color(248, 250, 249));
        reportArea.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JScrollPane reportScroll = new JScrollPane(reportArea);
        reportScroll.setBorder(Theme.roundedHintBorder());
        reportCard.add(reportScroll, BorderLayout.CENTER);
        lower.add(reportCard);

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
            visitorsValue.setText(Integer.toString(service.getVisitors().size()));
            repairersValue.setText(Integer.toString(service.getRepairers().size()));
            sessionsValue.setText(Long.toString(service.getSessions().stream()
                    .filter(session -> session.isOpen())
                    .count()));
            jobsValue.setText(Integer.toString(service.getJobs().size()));

            Map<RepairStatus, Integer> counts = service.getStatusCounts();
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
            reportArea.setText(service.generateImpactReport());
            reportArea.setCaretPosition(0);
        } catch (RuntimeException error) {
            reportArea.setText("Dashboard could not be loaded.\n\n" + error.getMessage());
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
