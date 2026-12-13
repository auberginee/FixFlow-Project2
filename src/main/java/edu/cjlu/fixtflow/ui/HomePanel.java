package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.domain.RepairJob;
import edu.cjlu.fixtflow.domain.RepairSession;
import edu.cjlu.fixtflow.domain.RepairStatus;
import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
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
    private final JLabel nextStepMessage = new JLabel();
    private final JButton nextStepButton = Theme.primaryButton("Open");
    private final FunctionCard visitorCard = new FunctionCard(
            "Visitors",
            "01",
            "Register people and",
            "find their repair jobs.",
            false,
            () -> navigateTo("visitors")
    );
    private final FunctionCard repairerCard = new FunctionCard(
            "Repairers",
            "02",
            "Manage skills and",
            "current availability.",
            false,
            () -> navigateTo("repairers")
    );
    private final FunctionCard sessionCard = new FunctionCard(
            "Clinic Sessions",
            "03",
            "Set dates, locations",
            "and queue capacity.",
            false,
            () -> navigateTo("sessions")
    );
    private final FunctionCard jobCard = new FunctionCard(
            "Repair Jobs",
            "04",
            "Register, assign and",
            "track every repair.",
            true,
            () -> navigateTo("jobs")
    );
    private final List<WorkflowStepButton> workflowSteps = new ArrayList<>();
    private String nextStepTarget = "visitors";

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

        JPanel next = new JPanel(new BorderLayout(0, 7));
        next.setBackground(new Color(250, 243, 227));
        next.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(229, 207, 166)),
                BorderFactory.createEmptyBorder(12, 15, 12, 15)
        ));
        next.setPreferredSize(new Dimension(360, 92));
        JLabel label = new JLabel("NEXT STEP");
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 10));
        label.setForeground(Theme.ACCENT_DARK);
        nextStepMessage.setFont(Theme.FONT_SMALL);
        nextStepMessage.setForeground(Theme.INK);
        nextStepButton.setFont(new Font("Segoe UI Semibold", Font.BOLD, 12));
        nextStepButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.ACCENT_DARK),
                BorderFactory.createEmptyBorder(6, 11, 6, 11)
        ));
        nextStepButton.addActionListener(event -> navigateTo(nextStepTarget));
        JPanel nextActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        nextActions.setOpaque(false);
        nextActions.add(nextStepButton);
        next.add(label, BorderLayout.NORTH);
        next.add(nextStepMessage, BorderLayout.CENTER);
        next.add(nextActions, BorderLayout.SOUTH);
        welcome.add(next, BorderLayout.EAST);
        return welcome;
    }

    private JPanel buildFunctionCards() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 188));
        cards.add(visitorCard);
        cards.add(repairerCard);
        cards.add(sessionCard);
        cards.add(jobCard);
        return cards;
    }

    private JPanel buildWorkflow() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Theme.CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE),
                BorderFactory.createEmptyBorder(14, 18, 16, 18)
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
            workflowSteps.add(step);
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

        int currentStep = currentStep(openSessions);
        for (int index = 0; index < workflowSteps.size(); index++) {
            workflowSteps.get(index).setCurrent(index == currentStep);
        }
        updateNextStep(openSessions);
    }

    private int currentStep(long openSessions) {
        List<RepairJob> jobs = service.getJobs();
        if (service.getVisitors().isEmpty()) {
            return 0;
        }
        if (openSessions == 0) {
            return 1;
        }
        if (jobs.isEmpty()) {
            return 2;
        }
        if (jobs.stream().anyMatch(job -> job.getStatus() == RepairStatus.QUEUED)) {
            return 3;
        }
        if (jobs.stream().anyMatch(job -> ACTIVE_STATUSES.contains(job.getStatus()))) {
            return 4;
        }
        if (jobs.stream().anyMatch(job -> job.getStatus() == RepairStatus.COMPLETED
                || job.getStatus() == RepairStatus.UNREPAIRABLE
                || job.getStatus() == RepairStatus.REFERRED)) {
            return 5;
        }
        return 5;
    }

    private void updateNextStep(long openSessions) {
        if (service.getVisitors().isEmpty()) {
            setNextStep(
                    "visitors",
                    "Register a visitor to start the workflow.",
                    "Open Visitors"
            );
        } else if (openSessions == 0) {
            setNextStep(
                    "sessions",
                    "Create an open clinic session before accepting jobs.",
                    "Open Sessions"
            );
        } else if (service.getRepairers().isEmpty()) {
            setNextStep(
                    "repairers",
                    "Add a repairer with the skills your clinic needs.",
                    "Open Repairers"
            );
        } else if (service.getJobs().isEmpty()) {
            setNextStep(
                    "jobs",
                    "Register the first repair job.",
                    "Open Jobs"
            );
        } else if (service.getJobs().stream()
                .anyMatch(job -> job.getStatus() == RepairStatus.QUEUED)) {
            setNextStep(
                    "jobs",
                    "Review queued jobs and assign eligible repairers.",
                    "Open Jobs"
            );
        } else {
            setNextStep(
                    "jobs",
                    "Continue tracking the current repair workflow.",
                    "Open Jobs"
            );
        }
    }

    private void setNextStep(String target, String message, String buttonText) {
        nextStepTarget = target;
        nextStepMessage.setText(message);
        nextStepButton.setText(buttonText);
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

    private static final class FunctionCard extends JButton {

        private final String title;
        private final String number;
        private final String descriptionLineOne;
        private final String descriptionLineTwo;
        private final boolean featured;
        private String status = "0";
        private boolean hovered;

        private FunctionCard(
                String title,
                String number,
                String descriptionLineOne,
                String descriptionLineTwo,
                boolean featured,
                Runnable action
        ) {
            this.title = title;
            this.number = number;
            this.descriptionLineOne = descriptionLineOne;
            this.descriptionLineTwo = descriptionLineTwo;
            this.featured = featured;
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
                Color fill = featured
                        ? new Color(250, 244, 230)
                        : hovered ? new Color(247, 250, 249) : Theme.CARD;
                g.setColor(fill);
                g.fillRoundRect(inset, inset, width, height, 10, 10);
                g.setColor(hasFocus() ? Theme.ACCENT_DARK
                        : featured ? new Color(222, 188, 130) : Theme.LINE);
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
                g.setColor(featured ? Theme.ACCENT_DARK : Theme.INK);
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
        private boolean current;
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

        private void setCurrent(boolean current) {
            this.current = current;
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
                g.setColor(current
                        ? new Color(250, 243, 227)
                        : hovered ? new Color(247, 250, 249) : Theme.CARD);
                g.fillRoundRect(inset, inset, width, height, 8, 8);
                g.setColor(current ? Theme.ACCENT_DARK
                        : hasFocus() ? Theme.INK : Theme.LINE);
                g.setStroke(new BasicStroke(current || hasFocus() ? 2f : 1f));
                g.drawRoundRect(inset, inset, width, height, 8, 8);

                g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 10));
                g.setColor(current ? Theme.ACCENT_DARK : Theme.MUTED);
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
