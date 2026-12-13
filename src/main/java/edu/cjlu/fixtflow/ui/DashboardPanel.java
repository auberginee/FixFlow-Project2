package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.service.OverviewSummary;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Concise operational dashboard for station activity and recent repair work.
 */
public final class DashboardPanel extends ScreenPanel {

    private final JLabel totalVisitorsValue = metricValue();
    private final JLabel availableRepairersValue = metricValue();
    private final JLabel openSessionsValue = metricValue();
    private final JLabel pendingJobsValue = metricValue();
    private final StatusBarRow pendingRow =
            new StatusBarRow("Pending", Theme.ACCENT_DARK);
    private final StatusBarRow inProgressRow =
            new StatusBarRow("In Progress", Theme.INK_LIGHT);
    private final StatusBarRow completedRow =
            new StatusBarRow("Completed", Theme.INK);
    private final JLabel unassignedValue = quickValue();
    private final JLabel nearCapacityValue = quickValue();
    private final JPanel recentContent = new JPanel(new BorderLayout());
    private final Consumer<String> navigator;

    public DashboardPanel(
            RepairService service,
            ApplicationEventBus eventBus,
            Consumer<String> statusSink,
            Consumer<String> navigator
    ) {
        super(service, eventBus, statusSink);
        this.navigator = navigator;
        setBackground(Theme.CARD);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                BorderFactory.createEmptyBorder(14, 20, 14, 20)
        ));
        build();
        refreshData();
        eventBus.subscribe(change -> refreshData());
    }

    private void build() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(Theme.screenHeader(
                "Overview",
                "Monitor your campus repair station at a glance."
        ));
        body.add(Box.createVerticalStrut(12));

        JPanel metrics = new JPanel(new GridLayout(2, 2, 16, 16));
        metrics.setOpaque(false);
        metrics.setPreferredSize(new Dimension(900, 190));
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
        metrics.add(metricCard(
                "Total Visitors",
                totalVisitorsValue,
                new OverviewIcon(IconKind.PEOPLE)
        ));
        metrics.add(metricCard(
                "Available Repairers",
                availableRepairersValue,
                new OverviewIcon(IconKind.WRENCH)
        ));
        metrics.add(metricCard(
                "Open Sessions",
                openSessionsValue,
                new OverviewIcon(IconKind.CALENDAR)
        ));
        metrics.add(metricCard(
                "Pending Jobs",
                pendingJobsValue,
                new OverviewIcon(IconKind.CLIPBOARD)
        ));
        body.add(metrics);
        body.add(Box.createVerticalStrut(12));

        JPanel middle = new JPanel(new GridLayout(1, 2, 16, 16));
        middle.setOpaque(false);
        middle.setPreferredSize(new Dimension(900, 205));
        middle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 205));
        middle.add(buildJobStatusCard());
        middle.add(buildQuickInsightsCard());
        body.add(middle);
        body.add(Box.createVerticalStrut(12));
        JPanel recent = buildRecentCard();
        recent.setPreferredSize(new Dimension(900, 270));
        recent.setMaximumSize(new Dimension(Integer.MAX_VALUE, 270));
        body.add(recent);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildJobStatusCard() {
        JPanel card = Theme.card();
        card.add(sectionTitle("Job Status"), BorderLayout.NORTH);
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.add(pendingRow);
        rows.add(Box.createVerticalStrut(12));
        rows.add(inProgressRow);
        rows.add(Box.createVerticalStrut(12));
        rows.add(completedRow);
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildQuickInsightsCard() {
        JPanel card = Theme.card();
        card.add(sectionTitle("Quick Insights"), BorderLayout.NORTH);
        JPanel insights = new JPanel();
        insights.setOpaque(false);
        insights.setLayout(new BoxLayout(insights, BoxLayout.Y_AXIS));
        insights.add(quickInsight("Unassigned Jobs", unassignedValue));
        insights.add(Box.createVerticalStrut(18));
        insights.add(quickInsight("Sessions Near Capacity", nearCapacityValue));
        card.add(insights, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRecentCard() {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, 8));
        card.add(sectionTitle("Recent Repair Jobs"), BorderLayout.NORTH);
        recentContent.setOpaque(false);
        card.add(recentContent, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 2));
        actions.setOpaque(false);
        JButton viewAll = Theme.secondaryButton("View All Jobs  ↓");
        viewAll.setFont(Theme.FONT_SMALL);
        viewAll.addActionListener(event -> navigator.accept("jobs"));
        actions.add(viewAll);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    @Override
    public void refreshData() {
        try {
            OverviewSummary summary = service.getOverviewSummary();
            totalVisitorsValue.setText(Integer.toString(summary.totalVisitors()));
            availableRepairersValue.setText(
                    Integer.toString(summary.availableRepairers())
            );
            openSessionsValue.setText(Integer.toString(summary.openSessions()));
            pendingJobsValue.setText(Integer.toString(summary.pendingJobs()));

            int total = summary.totalJobs();
            pendingRow.setCount(summary.pendingStatusJobs(), total);
            inProgressRow.setCount(summary.inProgressJobs(), total);
            completedRow.setCount(summary.completedJobs(), total);
            unassignedValue.setText(Integer.toString(summary.unassignedJobs()));
            nearCapacityValue.setText(
                    Integer.toString(summary.sessionsNearCapacity())
            );
            refreshRecentJobs(summary);
        } catch (RuntimeException error) {
            totalVisitorsValue.setText("!");
            availableRepairersValue.setText("!");
            openSessionsValue.setText("!");
            pendingJobsValue.setText("!");
        }
    }

    private void refreshRecentJobs(OverviewSummary summary) {
        recentContent.removeAll();
        if (summary.recentJobs().isEmpty()) {
            JLabel empty = new JLabel("No repair jobs registered yet.");
            empty.setFont(Theme.FONT);
            empty.setForeground(Theme.MUTED);
            empty.setHorizontalAlignment(JLabel.CENTER);
            empty.setBorder(BorderFactory.createEmptyBorder(28, 0, 28, 0));
            recentContent.add(empty, BorderLayout.CENTER);
        } else {
            JPanel rows = new JPanel();
            rows.setOpaque(false);
            rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
            summary.recentJobs().stream().limit(3).forEach(job ->
                    rows.add(new RecentJobRow(job)));
            recentContent.add(rows, BorderLayout.CENTER);
        }
        recentContent.revalidate();
        recentContent.repaint();
    }

    private JPanel metricCard(String label, JLabel value, Icon icon) {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(Theme.CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        caption.setForeground(Theme.INK);
        JLabel iconLabel = new JLabel(icon);
        heading.add(caption, BorderLayout.WEST);
        heading.add(iconLabel, BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel quickInsight(String label, JLabel value) {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setOpaque(false);
        JLabel caption = new JLabel(label);
        caption.setFont(Theme.FONT);
        caption.setForeground(Theme.MUTED);
        panel.add(caption, BorderLayout.NORTH);
        panel.add(value, BorderLayout.CENTER);
        return panel;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 16));
        label.setForeground(Theme.INK);
        return label;
    }

    private static JLabel metricValue() {
        JLabel label = new JLabel("0");
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 26));
        label.setForeground(Theme.INK);
        return label;
    }

    private static JLabel quickValue() {
        JLabel label = new JLabel("0");
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 24));
        label.setForeground(Theme.INK);
        return label;
    }

    private static final class StatusBarRow extends JPanel {

        private final JLabel value = new JLabel("0  ·  0%");
        private final StatusBar bar;

        private StatusBarRow(String label, Color color) {
            super(new BorderLayout(0, 5));
            setOpaque(false);

            JPanel heading = new JPanel(new BorderLayout());
            heading.setOpaque(false);
            JLabel name = new JLabel(label);
            name.setFont(Theme.FONT);
            name.setForeground(Theme.INK);
            value.setFont(Theme.FONT_SMALL);
            value.setForeground(Theme.MUTED);
            heading.add(name, BorderLayout.WEST);
            heading.add(value, BorderLayout.EAST);

            bar = new StatusBar(color);
            add(heading, BorderLayout.NORTH);
            add(bar, BorderLayout.CENTER);
        }

        private void setCount(int count, int total) {
            int percentage = total == 0
                    ? 0
                    : (int) Math.round(count * 100.0 / total);
            value.setText(count + "  ·  " + percentage + "%");
            bar.setProgress(count, total);
        }
    }

    private static final class StatusBar extends JPanel {

        private final Color fill;
        private int count;
        private int total;

        private StatusBar(Color fill) {
            this.fill = fill;
            setOpaque(false);
            setPreferredSize(new Dimension(120, 8));
        }

        private void setProgress(int count, int total) {
            this.count = count;
            this.total = total;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );
                g.setColor(new Color(112, 139, 168, 32));
                g.fillRoundRect(0, 1, getWidth(), 6, 6, 6);
                if (total > 0 && count > 0) {
                    int filled = Math.max(8, Math.round(
                            getWidth() * Math.min(1f, (float) count / total)
                    ));
                    g.setColor(fill);
                    g.fillRoundRect(0, 1, filled, 6, 6, 6);
                }
            } finally {
                g.dispose();
            }
        }
    }

    private static final class RecentJobRow extends JPanel {

        private RecentJobRow(RepairJob job) {
            super(new BorderLayout(12, 0));
            setOpaque(false);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                    BorderFactory.createEmptyBorder(6, 2, 6, 2)
            ));

            JPanel identity = new JPanel();
            identity.setOpaque(false);
            identity.setLayout(new BoxLayout(identity, BoxLayout.Y_AXIS));
            JLabel jobId = new JLabel(job.getJobId());
            jobId.setFont(new Font("Segoe UI Semibold", Font.BOLD, 14));
            jobId.setForeground(Theme.INK);
            String repairer = job.getAssignedRepairer()
                    .map(value -> value.getName())
                    .orElse("Unassigned");
            JLabel detail = new JLabel(
                    job.getVisitor().getName()
                            + "  ·  " + repairer
                            + "  ·  " + job.getSession().getSessionId()
            );
            detail.setFont(Theme.FONT_SMALL);
            detail.setForeground(Theme.MUTED);
            identity.add(jobId);
            identity.add(Box.createVerticalStrut(2));
            identity.add(detail);

            StatusPill pill = new StatusPill(job.getStatus());
            JPanel pillWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            pillWrap.setOpaque(false);
            pillWrap.add(pill);
            add(identity, BorderLayout.CENTER);
            add(pillWrap, BorderLayout.EAST);
        }
    }

    private static final class StatusPill extends JLabel {

        private final Color fill;

        private StatusPill(RepairStatus status) {
            String label;
            Color text;
            if (status == RepairStatus.IN_REPAIR
                    || status == RepairStatus.WAITING_FOR_PART) {
                label = "In Progress";
                fill = new Color(112, 139, 168, 42);
                text = Theme.INK;
            } else if (status == RepairStatus.COMPLETED
                    || status == RepairStatus.UNREPAIRABLE
                    || status == RepairStatus.REFERRED
                    || status == RepairStatus.COLLECTED) {
                label = "Completed";
                fill = new Color(185, 154, 108, 42);
                text = Theme.INK;
            } else {
                label = "Pending";
                fill = Theme.CANVAS;
                text = Theme.ACCENT_DARK;
            }
            setText(label);
            setForeground(text);
            setFont(new Font("Segoe UI Semibold", Font.BOLD, 11));
            setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );
                g.setColor(fill);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            } finally {
                g.dispose();
            }
            super.paintComponent(graphics);
        }
    }

    private enum IconKind {
        PEOPLE,
        WRENCH,
        CALENDAR,
        CLIPBOARD
    }

    private static final class OverviewIcon implements Icon {

        private final IconKind kind;

        private OverviewIcon(IconKind kind) {
            this.kind = kind;
        }

        @Override
        public int getIconWidth() {
            return 22;
        }

        @Override
        public int getIconHeight() {
            return 22;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(x, y);
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );
                g.setColor(Theme.MUTED);
                g.setStroke(new BasicStroke(
                        1.7f,
                        BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND
                ));
                switch (kind) {
                    case PEOPLE -> {
                        g.drawOval(5, 3, 6, 6);
                        g.drawOval(12, 5, 5, 5);
                        g.drawArc(2, 10, 12, 9, 0, 180);
                        g.drawArc(10, 11, 10, 8, 0, 180);
                    }
                    case WRENCH -> {
                        g.drawOval(3, 2, 8, 8);
                        g.drawLine(9, 9, 18, 18);
                        g.drawLine(15, 18, 19, 14);
                    }
                    case CALENDAR -> {
                        g.drawRoundRect(3, 5, 16, 14, 2, 2);
                        g.drawLine(3, 9, 19, 9);
                        g.drawLine(7, 2, 7, 7);
                        g.drawLine(15, 2, 15, 7);
                    }
                    case CLIPBOARD -> {
                        g.drawRoundRect(4, 4, 14, 16, 2, 2);
                        g.drawRoundRect(8, 2, 6, 4, 2, 2);
                        g.drawLine(7, 10, 15, 10);
                        g.drawLine(7, 14, 13, 14);
                    }
                }
            } finally {
                g.dispose();
            }
        }
    }
}
