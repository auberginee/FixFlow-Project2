package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.service.OverviewSummary;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/**
 * Guided entry screen for the main FixFlow workflows.
 */
public final class HomePanel extends ScreenPanel {

    private static final Set<RepairStatus> ACTIVE_STATUSES = Set.of(
            RepairStatus.ASSIGNED,
            RepairStatus.IN_REPAIR,
            RepairStatus.WAITING_FOR_PART
    );

    private static final String[] STEP_NAMES = {
        "Visitor",
        "Session",
        "Job",
        "Assign",
        "Repair",
        "Collect"
    };

    private final Consumer<String> navigator;
    private final OperationsSnapshotCard overviewCard =
            new OperationsSnapshotCard(() -> navigateTo("dashboard"));
    private final FunctionCard visitorCard = new FunctionCard(
            "Visitors",
            "01",
            "Register people and",
            "find their repair jobs.",
            () -> navigateTo("visitors")
    );
    private final FunctionCard repairerCard = new FunctionCard(
            "Repairers",
            "02",
            "Manage skills and",
            "current availability.",
            () -> navigateTo("repairers")
    );
    private final FunctionCard sessionCard = new FunctionCard(
            "Clinic Sessions",
            "03",
            "Set dates, locations",
            "and queue capacity.",
            () -> navigateTo("sessions")
    );
    private final FunctionCard jobCard = new FunctionCard(
            "Repair Jobs",
            "04",
            "Register, assign and",
            "track every repair.",
            () -> navigateTo("jobs")
    );

    public HomePanel(
            RepairService service,
            ApplicationEventBus eventBus,
            Consumer<String> statusSink,
            Consumer<String> navigator
    ) {
        super(service, eventBus, statusSink);
        this.navigator = navigator;
        setBackground(Theme.CANVAS);
        build();
        refreshData();
        eventBus.subscribe(change -> refreshData());
    }

    private void build() {
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(buildWelcome());
        body.add(Box.createVerticalStrut(18));
        body.add(buildFunctionCards());
        body.add(Box.createVerticalStrut(20));
        body.add(buildWorkflow());

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildWelcome() {
        JPanel welcome = new JPanel(new BorderLayout(24, 0));
        welcome.setOpaque(false);
        welcome.setPreferredSize(new Dimension(900, 116));
        welcome.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));
        welcome.setMinimumSize(new Dimension(0, 116));

        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Welcome to FixFlow");
        title.setFont(new Font("Segoe UI Semibold", Font.BOLD, 26));
        title.setForeground(Theme.INK);
        JLabel subtitle = new JLabel(
                "Manage every repair from visitor check-in to collection."
        );
        subtitle.setFont(Theme.FONT);
        subtitle.setForeground(Theme.MUTED);
        copy.add(title);
        copy.add(Box.createVerticalStrut(5));
        copy.add(subtitle);
        welcome.add(copy, BorderLayout.WEST);

        welcome.add(overviewCard, BorderLayout.EAST);
        return welcome;
    }

    private JPanel buildFunctionCards() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(900, 214));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 214));
        cards.setMinimumSize(new Dimension(0, 188));
        cards.add(visitorCard);
        cards.add(repairerCard);
        cards.add(sessionCard);
        cards.add(jobCard);
        return cards;
    }

    private JPanel buildWorkflow() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Theme.CARD);
        panel.setPreferredSize(new Dimension(900, 350));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 350));
        panel.setMinimumSize(new Dimension(0, 280));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                BorderFactory.createEmptyBorder(12, 16, 14, 16)
        ));

        JLabel title = new JLabel("How FixFlow Works");
        title.setFont(Theme.FONT_BOLD);
        title.setForeground(Theme.INK);
        panel.add(title, BorderLayout.NORTH);

        JPanel flow = new JPanel(new GridBagLayout());
        flow.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.insets = new Insets(0, 0, 0, 0);

        for (int index = 0; index < STEP_NAMES.length; index++) {
            int stepIndex = index;
            WorkflowStepButton step = new WorkflowStepButton(
                    index + 1,
                    STEP_NAMES[index],
                    () -> navigateTo(stepTarget(stepIndex))
            );
            constraints.gridx = index * 2;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            flow.add(step, constraints);

            if (index < STEP_NAMES.length - 1) {
                JLabel arrow = new JLabel("→", SwingConstants.CENTER);
                arrow.setFont(new Font("Segoe UI", Font.PLAIN, 20));
                arrow.setForeground(Theme.MUTED);
                constraints.gridx = index * 2 + 1;
                constraints.weightx = 0;
                constraints.fill = GridBagConstraints.NONE;
                constraints.insets = new Insets(0, 7, 0, 7);
                flow.add(arrow, constraints);
                constraints.insets = new Insets(0, 0, 0, 0);
            }
        }
        panel.add(flow, BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void refreshData() {
        int visitorCount = service.getVisitors().size();
        int availableRepairers = (int) service.getRepairers().stream()
                .filter(repairer -> repairer.isAvailable())
                .count();
        long openSessions = service.getSessions().stream()
                .filter(RepairSession::isOpen)
                .count();
        long activeJobs = service.getJobs().stream()
                .filter(job -> ACTIVE_STATUSES.contains(job.getStatus()))
                .count();

        visitorCard.setStatus(visitorCount + " registered");
        repairerCard.setStatus(availableRepairers + " available");
        sessionCard.setStatus(openSessions + " open");
        jobCard.setStatus(activeJobs + " active");

        overviewCard.setSummary(service.getOverviewSummary());
    }

    private void navigateTo(String key) {
        navigator.accept(key);
    }

    private static String stepTarget(int index) {
        return switch (index) {
            case 0 -> "visitors";
            case 1 -> "sessions";
            default -> "jobs";
        };
    }

    private static final class OperationsSnapshotCard extends JButton {

        private int totalJobs;
        private int pendingJobs;
        private int unassignedJobs;
        private boolean hovered;

        private OperationsSnapshotCard(Runnable action) {
            setPreferredSize(new Dimension(360, 98));
            setMinimumSize(new Dimension(300, 98));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("View operations snapshot");
            getAccessibleContext().setAccessibleName("View operations snapshot.");
            addActionListener(event -> action.run());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    hovered = false;
                    repaint();
                }
            });
        }

        private void setSummary(OverviewSummary summary) {
            totalJobs = summary.totalJobs();
            pendingJobs = summary.pendingJobs();
            unassignedJobs = summary.unassignedJobs();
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
                int inset = 2;
                int width = getWidth() - inset * 2;
                int height = getHeight() - inset * 2;
                g.setColor(hovered ? Theme.CANVAS : Theme.CARD);
                g.fillRoundRect(inset, inset, width, height, 9, 9);
                g.setColor(hasFocus() ? Theme.ACCENT_DARK : Theme.LINE);
                g.setStroke(new BasicStroke(hasFocus() ? 2f : 1f));
                g.drawRoundRect(inset, inset, width, height, 9, 9);

                int left = 16;
                int right = getWidth() - 16;
                g.setColor(Theme.INK);
                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 17));
                g.drawString("Operations Snapshot", left, 27);

                g.setColor(Theme.MUTED);
                g.setFont(Theme.FONT_SMALL);
                g.drawString("Monitor workload and recent repairs.", left, 48);

                String metrics = totalJobs + " jobs  ·  "
                        + pendingJobs + " pending  ·  "
                        + unassignedJobs + " unassigned";
                g.setColor(Theme.INK);
                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 11));
                g.drawString(metrics, left, 70);

                String action = "View  →";
                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 11));
                g.setColor(Theme.ACCENT_DARK);
                int actionWidth = g.getFontMetrics().stringWidth(action);
                g.drawString(action, right - actionWidth, getHeight() - 13);
            } finally {
                g.dispose();
            }
        }
    }

    private static final class FunctionCard extends JButton {

        private final String title;
        private final String number;
        private final String descriptionLineOne;
        private final String descriptionLineTwo;
        private String status = "0";
        private boolean hovered;

        private FunctionCard(
                String title,
                String number,
                String descriptionLineOne,
                String descriptionLineTwo,
                Runnable action
        ) {
            this.title = title;
            this.number = number;
            this.descriptionLineOne = descriptionLineOne;
            this.descriptionLineTwo = descriptionLineTwo;
            setPreferredSize(new Dimension(220, 174));
            setMinimumSize(new Dimension(180, 174));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Open " + title);
            getAccessibleContext().setAccessibleName("Open " + title);
            addActionListener(event -> action.run());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    hovered = false;
                    repaint();
                }
            });
        }

        private void setStatus(String status) {
            this.status = status;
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
                int inset = 2;
                int width = getWidth() - inset * 2;
                int height = getHeight() - inset * 2;
                Color fill = hovered ? Theme.CANVAS : Theme.CARD;
                g.setColor(fill);
                g.fillRoundRect(inset, inset, width, height, 10, 10);
                g.setColor(hasFocus() ? Theme.ACCENT : Theme.LINE);
                g.setStroke(new BasicStroke(hasFocus() ? 2f : 1f));
                g.drawRoundRect(inset, inset, width, height, 10, 10);

                int left = 18;
                int right = getWidth() - 18;
                g.setColor(Theme.INK);
                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 20));
                g.drawString(title, left, 38);

                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 10));
                g.setColor(Theme.MUTED);
                int numberWidth = g.getFontMetrics().stringWidth(number);
                g.drawString(number, right - numberWidth, 34);

                g.setColor(Theme.MUTED);
                g.setFont(Theme.FONT_SMALL);
                g.drawString(descriptionLineOne, left, 72);
                g.drawString(descriptionLineTwo, left, 91);

                g.setColor(Theme.LINE);
                g.drawLine(left, getHeight() - 51, right, getHeight() - 51);

                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 11));
                g.setColor(Theme.MUTED);
                g.drawString(status, left, getHeight() - 25);

                String open = "Open  →";
                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 11));
                g.setColor(Theme.INK);
                int openWidth = g.getFontMetrics().stringWidth(open);
                g.drawString(open, right - openWidth, getHeight() - 25);
            } finally {
                g.dispose();
            }
        }
    }

    private static final class WorkflowStepButton extends JButton {

        private final int number;
        private final String title;
        private boolean hovered;

        private WorkflowStepButton(int number, String title, Runnable action) {
            this.number = number;
            this.title = title;
            setPreferredSize(new Dimension(116, 72));
            setMinimumSize(new Dimension(92, 70));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Go to step " + number + ": " + title);
            getAccessibleContext().setAccessibleName(
                    "Step " + number + ", " + title
            );
            addActionListener(event -> action.run());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );
                int inset = 2;
                int width = getWidth() - inset * 2;
                int height = getHeight() - inset * 2;
                g.setColor(hovered ? Theme.CANVAS : Theme.CARD);
                g.fillRoundRect(inset, inset, width, height, 8, 8);
                g.setColor(hasFocus() ? Theme.ACCENT : Theme.LINE);
                g.setStroke(new BasicStroke(hasFocus() ? 2f : 1f));
                g.drawRoundRect(inset, inset, width, height, 8, 8);

                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 10));
                g.setColor(Theme.MUTED);
                g.drawString(String.format("%02d", number), 12, 20);

                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 13));
                g.setColor(Theme.INK);
                g.drawString(title, 12, 46);
            } finally {
                g.dispose();
            }
        }
    }
}
