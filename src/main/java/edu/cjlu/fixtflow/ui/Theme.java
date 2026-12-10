package edu.cjlu.fixtflow.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Shared visual language for all Swing screens.
 */
public final class Theme {

    public static final Color INK = new Color(22, 55, 58);
    public static final Color INK_LIGHT = new Color(38, 82, 83);
    public static final Color ACCENT = new Color(232, 166, 63);
    public static final Color ACCENT_DARK = new Color(190, 123, 28);
    public static final Color CANVAS = new Color(242, 246, 245);
    public static final Color CARD = Color.WHITE;
    public static final Color MUTED = new Color(102, 122, 120);
    public static final Color LINE = new Color(213, 224, 222);
    public static final Color SUCCESS = new Color(43, 132, 91);
    public static final Color DANGER = new Color(177, 66, 66);

    public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font TITLE = new Font("Segoe UI Semibold", Font.BOLD, 24);
    public static final Font HERO = new Font("Segoe UI Semibold", Font.BOLD, 30);

    private Theme() {
    }

    public static JPanel page() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(CANVAS);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        return panel;
    }

    public static JPanel card() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)
        ));
        return panel;
    }

    public static JPanel screenHeader(String title, String subtitle) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(TITLE);
        titleLabel.setForeground(INK);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(FONT);
        subtitleLabel.setForeground(MUTED);
        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(subtitleLabel, BorderLayout.CENTER);
        return panel;
    }

    public static JButton primaryButton(String text) {
        return button(text, ACCENT, INK);
    }

    public static JButton secondaryButton(String text) {
        return button(text, CARD, INK);
    }

    public static JButton dangerButton(String text) {
        return button(text, DANGER, Color.WHITE);
    }

    public static JButton navButton(String text) {
        JButton button = new JButton(text);
        button.setFont(FONT_BOLD);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setForeground(new Color(225, 236, 233));
        button.setBackground(INK);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 18));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JTextField textField() {
        JTextField field = new JTextField();
        styleField(field);
        return field;
    }

    public static void styleField(JTextField field) {
        field.setFont(FONT);
        field.setForeground(INK);
        field.setBackground(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
    }

    public static JScrollPane scroll(JTable table) {
        table.setFont(FONT);
        table.setRowHeight(32);
        table.setForeground(INK);
        table.setBackground(Color.WHITE);
        table.setGridColor(new Color(235, 240, 239));
        table.setShowVerticalLines(false);
        table.setSelectionBackground(new Color(217, 235, 230));
        table.setSelectionForeground(INK);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(FONT_BOLD);
        table.getTableHeader().setForeground(INK);
        table.getTableHeader().setBackground(new Color(235, 241, 239));
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        table.setDefaultRenderer(Object.class, renderer);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(LINE));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    public static Border roundedHintBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        );
    }

    private static JButton button(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setFont(FONT_BOLD);
        button.setForeground(foreground);
        button.setBackground(background);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.equals(CARD) ? LINE : background),
                BorderFactory.createEmptyBorder(9, 16, 9, 16)
        ));
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
