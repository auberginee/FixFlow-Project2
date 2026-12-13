package edu.cjlu.fixtflow.ui;

import edu.cjlu.fixtflow.service.RepairService;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;

/**
 * Application shell with navigation, content cards and a status bar.
 */
public final class MainFrame extends JFrame {

    private final RepairService service;
    private final ApplicationEventBus eventBus;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, ScreenPanel> screens = new LinkedHashMap<>();
    private final JLabel statusLabel = new JLabel("Ready");
    private final JPanel navigationPanel = new JPanel();

    public MainFrame(RepairService service, ApplicationEventBus eventBus) {
        super("FixFlow Campus Repair Clinic");
        this.service = service;
        this.eventBus = eventBus;
        configureLookAndFeel();
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 720));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        add(createHeader(), BorderLayout.NORTH);
        add(createNavigation(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        add(createStatusBar(), BorderLayout.SOUTH);
        registerScreens();
        navigate("home");
    }

    public void showScreen(String key) {
        navigate(key);
    }

    private void registerScreens() {
        addScreen(
                "home",
                "Home",
                new HomePanel(service, eventBus, this::setStatus, this::showScreen)
        );
        addScreen(
                "dashboard",
                "Overview",
                new DashboardPanel(service, eventBus, this::setStatus)
        );
        addScreen(
                "visitors",
                "Visitors",
                new VisitorsPanel(service, eventBus, this::setStatus)
        );
        addScreen(
                "repairers",
                "Repairers",
                new RepairersPanel(service, eventBus, this::setStatus)
        );
        addScreen(
                "sessions",
                "Clinic sessions",
                new SessionsPanel(service, eventBus, this::setStatus)
        );
        addScreen(
                "jobs",
                "Repair jobs",
                new JobsPanel(service, eventBus, this::setStatus)
        );
    }

    private void addScreen(String key, String navLabel, ScreenPanel screen) {
        screens.put(key, screen);
        content.add(screen, key);
        JButton button = Theme.navButton(navLabel);
        button.addActionListener(event -> navigate(key));
        navButtons.put(key, button);
        navigationPanel.add(button);
        navigationPanel.add(Box.createVerticalStrut(4));
    }

    private void navigate(String key) {
        ScreenPanel screen = screens.get(key);
        if (screen == null) {
            return;
        }
        cards.show(content, key);
        navButtons.forEach((screenKey, button) -> {
            boolean selected = screenKey.equals(key);
            button.setBackground(selected ? Theme.INK_LIGHT : Theme.INK);
            button.setForeground(selected ? Color.WHITE : new Color(214, 228, 224));
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, selected ? 4 : 0, 0, 0, Theme.ACCENT),
                    BorderFactory.createEmptyBorder(12, selected ? 18 : 22, 12, 18)
            ));
        });
        screen.refreshData();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.INK);
        header.setBorder(BorderFactory.createEmptyBorder(18, 28, 18, 28));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("FixFlow");
        title.setForeground(Color.WHITE);
        title.setFont(Theme.HERO);
        JLabel subtitle = new JLabel("Campus repair clinic  /  Project 2");
        subtitle.setForeground(new Color(179, 207, 199));
        subtitle.setFont(Theme.FONT);
        brand.add(title);
        brand.add(Box.createVerticalStrut(2));
        brand.add(subtitle);
        header.add(brand, BorderLayout.WEST);

        JLabel database = new JLabel("APACHE DERBY  |  EMBEDDED");
        database.setForeground(new Color(232, 166, 63));
        database.setFont(new Font("Segoe UI Semibold", Font.BOLD, 12));
        header.add(database, BorderLayout.EAST);
        return header;
    }

    private JPanel createNavigation() {
        navigationPanel.setBackground(Theme.INK);
        navigationPanel.setPreferredSize(new Dimension(205, 0));
        navigationPanel.setLayout(new BoxLayout(navigationPanel, BoxLayout.Y_AXIS));
        navigationPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 18, 0));
        return navigationPanel;
    }

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(231, 237, 235));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(8, 24, 8, 24)
        ));
        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setForeground(Theme.MUTED);
        bar.add(statusLabel, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        JLabel local = new JLabel("Local data store");
        local.setFont(Theme.FONT_SMALL);
        local.setForeground(Theme.MUTED);
        right.add(local);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void setStatus(String message) {
        statusLabel.setText(message == null || message.isBlank() ? "Ready" : message);
    }

    private static void configureLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // The system look and feel remains a safe fallback.
        }
        UIManager.put("OptionPane.messageFont", Theme.FONT);
        UIManager.put("OptionPane.buttonFont", Theme.FONT_BOLD);
        UIManager.put("Label.font", Theme.FONT);
        UIManager.put("Button.font", Theme.FONT_BOLD);
        UIManager.put("TextField.font", Theme.FONT);
        UIManager.put("ComboBox.font", Theme.FONT);
        UIManager.put("Table.font", Theme.FONT);
    }
}
