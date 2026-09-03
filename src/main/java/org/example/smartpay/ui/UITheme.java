package org.example.smartpay.ui;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

/**
 * Clean, professional UI theme for SmartPay.
 * Official banking/terminal style - simple, flat, no emojis, no custom painting.
 */
public final class UITheme {

    private UITheme() {}

    // ─── Colours ─────────────────────────────────────────────────────────────

    public static final Color PRIMARY        = new Color(0, 82, 165);      // Deep bank blue
    public static final Color PRIMARY_DARK   = new Color(0, 58, 117);
    public static final Color PRIMARY_LIGHT  = new Color(230, 242, 255);

    public static final Color SUCCESS        = new Color(0, 128, 64);
    public static final Color SUCCESS_LIGHT  = new Color(230, 247, 237);

    public static final Color WARNING        = new Color(196, 130, 0);
    public static final Color WARNING_LIGHT  = new Color(255, 245, 220);

    public static final Color DANGER         = new Color(178, 34, 34);
    public static final Color DANGER_LIGHT   = new Color(255, 235, 235);

    public static final Color SIDEBAR_BG     = new Color(28, 37, 48);
    public static final Color SIDEBAR_HOVER  = new Color(38, 50, 64);
    public static final Color SIDEBAR_ACTIVE = new Color(0, 82, 165);
    public static final Color SIDEBAR_TEXT   = new Color(200, 210, 220);
    public static final Color SIDEBAR_MUTED  = new Color(120, 135, 150);

    public static final Color BG_PAGE        = new Color(245, 247, 250);
    public static final Color BG_CARD        = Color.WHITE;
    public static final Color BORDER_COLOR   = new Color(210, 218, 228);
    public static final Color TEXT_PRIMARY   = new Color(28, 37, 48);
    public static final Color TEXT_SECONDARY = new Color(100, 115, 130);

    // ─── Typography ───────────────────────────────────────────────────────────

    public static final String FONT_FAMILY = "Segoe UI";

    public static Font fontH1()    { return new Font(FONT_FAMILY, Font.BOLD,  26); }
    public static Font fontH2()    { return new Font(FONT_FAMILY, Font.BOLD,  20); }
    public static Font fontH3()    { return new Font(FONT_FAMILY, Font.BOLD,  15); }
    public static Font fontBody()  { return new Font(FONT_FAMILY, Font.PLAIN, 13); }
    public static Font fontSmall() { return new Font(FONT_FAMILY, Font.PLAIN, 11); }
    public static Font fontBold()  { return new Font(FONT_FAMILY, Font.BOLD,  13); }
    public static Font fontMono()  { return new Font("Consolas",  Font.PLAIN, 12); }

    // ─── Borders ─────────────────────────────────────────────────────────────

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );
    }

    public static Border pagePadding() {
        return BorderFactory.createEmptyBorder(24, 24, 24, 24);
    }

    // ─── Buttons ─────────────────────────────────────────────────────────────

    public static JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(fontBold());
        btn.setForeground(Color.WHITE);
        btn.setBackground(PRIMARY);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        return btn;
    }

    public static JButton successButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(fontBold());
        btn.setForeground(Color.WHITE);
        btn.setBackground(SUCCESS);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        return btn;
    }

    public static JButton outlineButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(fontBold());
        btn.setForeground(PRIMARY);
        btn.setBackground(BG_CARD);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createLineBorder(PRIMARY, 1));
        return btn;
    }

    public static JButton dangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(fontBold());
        btn.setForeground(Color.WHITE);
        btn.setBackground(DANGER);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        return btn;
    }

    // ─── Fields ───────────────────────────────────────────────────────────────

    public static void styleField(JTextField field) {
        field.setFont(fontBody());
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
    }

    public static void styleField(JPasswordField field) {
        field.setFont(fontBody());
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
    }

    public static void styleTextArea(JTextArea area) {
        area.setFont(fontBody());
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
    }

    // ─── Table ───────────────────────────────────────────────────────────────

    public static void styleTable(JTable table) {
        table.setFont(fontBody());
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(PRIMARY_LIGHT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.getTableHeader().setFont(fontBold());
        table.getTableHeader().setBackground(BG_PAGE);
        table.getTableHeader().setForeground(TEXT_SECONDARY);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
    }

    // ─── Card panel ───────────────────────────────────────────────────────────

    public static JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(BG_CARD);
        panel.setBorder(cardBorder());
        return panel;
    }

    // ─── Status badge ────────────────────────────────────────────────────────

    public static JLabel badge(String text, Color bg, Color fg) {
        JLabel lbl = new JLabel(" " + text + " ");
        lbl.setFont(new Font(FONT_FAMILY, Font.BOLD, 11));
        lbl.setForeground(fg);
        lbl.setBackground(bg);
        lbl.setOpaque(true);
        lbl.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        return lbl;
    }
}
