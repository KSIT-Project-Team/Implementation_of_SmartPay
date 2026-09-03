package org.example.smartpay.ui;

import org.example.smartpay.model.Merchant;
import org.example.smartpay.repository.*;
import org.example.smartpay.service.PalmVeinService;
import org.example.smartpay.service.PaymentService;
import org.example.smartpay.service.ReportingService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class MainFrame extends JFrame {

    private final Merchant            merchant;
    private final MerchantRepository  merchantRepository;
    private final UserRepository      userRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository  auditLogRepository;
    private final AdminLogRepository  adminLogRepository;
    private final SettingRepository   settingRepository;

    private final PalmVeinService  veinService;
    private final PaymentService   paymentService;
    private final ReportingService reportingService;

    private JPanel    contentPanel;
    private CardLayout cardLayout;
    private JButton activeNavBtn;

    public MainFrame(
            Merchant merchant,
            MerchantRepository merchantRepository,
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            AuditLogRepository auditLogRepository,
            AdminLogRepository adminLogRepository,
            SettingRepository settingRepository,
            PalmVeinService veinService) {

        this.merchant            = merchant;
        this.merchantRepository  = merchantRepository;
        this.userRepository      = userRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository  = auditLogRepository;
        this.adminLogRepository  = adminLogRepository;
        this.settingRepository   = settingRepository;
        this.veinService         = veinService;
        this.paymentService      = new PaymentService(userRepository, merchantRepository,
                transactionRepository, auditLogRepository, settingRepository);
        this.reportingService    = new ReportingService(transactionRepository);

        setTitle("SmartPay Terminal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 780);
        setMinimumSize(new Dimension(1000, 660));
        setLocationRelativeTo(null);

        if (!veinService.isSdkInitialized()) {
            boolean ok = veinService.initializeSDK();
            if (!ok) {
                SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(this,
                            "Palm Vein SDK failed to initialize.\nBiometric features may not work.",
                            "Hardware Warning", JOptionPane.WARNING_MESSAGE));
            }
        }

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 0));

        // ── Sidebar ──
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBorder(new EmptyBorder(0, 0, 0, 0));

        // Logo area
        JPanel logoPanel = new JPanel(new BorderLayout());
        logoPanel.setBackground(UITheme.SIDEBAR_BG);
        logoPanel.setBorder(new EmptyBorder(24, 20, 16, 20));
        JLabel logoText = new JLabel("SMARTPAY");
        logoText.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 18));
        logoText.setForeground(Color.WHITE);
        logoPanel.add(logoText, BorderLayout.CENTER);

        JSeparator sep = new JSeparator();
        sep.setBackground(new Color(255, 255, 255, 30));
        sep.setForeground(new Color(255, 255, 255, 30));
        logoPanel.add(sep, BorderLayout.SOUTH);
        sidebar.add(logoPanel, BorderLayout.NORTH);

        // Navigation
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setBackground(UITheme.SIDEBAR_BG);
        navPanel.setBorder(new EmptyBorder(12, 10, 12, 10));

        boolean isAdmin = (merchant == null);

        JButton btnDashboard = navButton("Dashboard", true);
        JButton btnEnroll    = navButton("Enroll Customer", true);
        JButton btnPayment   = navButton("Process Payment", !isAdmin);
        JButton btnMerchants = navButton("Manage Merchants", isAdmin);
        JButton btnReports   = navButton("Reports", isAdmin);

        navPanel.add(sectionLabel("MENU"));
        navPanel.add(Box.createVerticalStrut(4));
        navPanel.add(btnDashboard);
        navPanel.add(Box.createVerticalStrut(4));
        navPanel.add(btnEnroll);
        navPanel.add(Box.createVerticalStrut(4));
        if (!isAdmin) {
            navPanel.add(btnPayment);
            navPanel.add(Box.createVerticalStrut(4));
        }
        if (isAdmin) {
            navPanel.add(sectionLabel("ADMIN"));
            navPanel.add(Box.createVerticalStrut(4));
            navPanel.add(btnMerchants);
            navPanel.add(Box.createVerticalStrut(4));
            navPanel.add(btnReports);
        }

        sidebar.add(navPanel, BorderLayout.CENTER);

        // User info + logout
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(UITheme.SIDEBAR_BG);
        bottomPanel.setBorder(new EmptyBorder(10, 10, 20, 10));

        JPanel userInfo = new JPanel(new BorderLayout(8, 0));
        userInfo.setBackground(UITheme.SIDEBAR_BG);
        userInfo.setBorder(new EmptyBorder(10, 10, 10, 10));

        String displayName = (merchant != null) ? merchant.getMerchantName() : "System Admin";
        String displayRole = (merchant != null) ? "Merchant Operator" : "Administrator";

        JLabel nameLabel = new JLabel(displayName);
        nameLabel.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 12));
        nameLabel.setForeground(UITheme.SIDEBAR_TEXT);
        if (displayName.length() > 18) {
            nameLabel.setToolTipText(displayName);
            nameLabel.setText(displayName.substring(0, 16) + "...");
        }
        JLabel roleLabel = new JLabel(displayRole);
        roleLabel.setFont(UITheme.fontSmall());
        roleLabel.setForeground(UITheme.SIDEBAR_MUTED);

        JPanel nameStack = new JPanel(new GridLayout(2, 1, 0, 0));
        nameStack.setBackground(UITheme.SIDEBAR_BG);
        nameStack.add(nameLabel);
        nameStack.add(roleLabel);
        userInfo.add(nameStack, BorderLayout.CENTER);
        bottomPanel.add(userInfo, BorderLayout.NORTH);

        JButton btnLogout = navButton("Logout", true);
        bottomPanel.add(btnLogout, BorderLayout.SOUTH);
        sidebar.add(bottomPanel, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);

        // ── Content ──
        cardLayout   = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(UITheme.BG_PAGE);

        DashboardPanel         dashboardPanel = new DashboardPanel(transactionRepository, userRepository);
        CustomerEnrollmentPanel  customerEnrollmentPanel = new CustomerEnrollmentPanel(userRepository, veinService);
        PaymentPanel           paymentPanel = new PaymentPanel(merchant, veinService, paymentService);
        MerchantEnrollmentPanel merchantEnrollmentPanel = new MerchantEnrollmentPanel(merchantRepository);
        ReportingPanel         reportingPanel = new ReportingPanel(reportingService);

        contentPanel.add(dashboardPanel,          "Dashboard");
        contentPanel.add(customerEnrollmentPanel, "Enroll Customer");
        contentPanel.add(paymentPanel,            "Process Payment");
        contentPanel.add(merchantEnrollmentPanel, "Manage Merchants");
        contentPanel.add(reportingPanel,          "Reports");

        add(contentPanel, BorderLayout.CENTER);

        // Navigation actions
        btnDashboard.addActionListener(e -> {
            dashboardPanel.refreshData();
            showCard("Dashboard", btnDashboard);
        });
        btnEnroll.addActionListener(e    -> showCard("Enroll Customer", btnEnroll));
        btnPayment.addActionListener(e   -> showCard("Process Payment", btnPayment));
        btnMerchants.addActionListener(e -> showCard("Manage Merchants", btnMerchants));
        btnReports.addActionListener(e   -> showCard("Reports", btnReports));
        btnLogout.addActionListener(e    -> logout());

        showCard("Dashboard", btnDashboard);
    }

    private void showCard(String name, JButton btn) {
        cardLayout.show(contentPanel, name);
        if (activeNavBtn != null) {
            activeNavBtn.setBackground(UITheme.SIDEBAR_BG);
            activeNavBtn.setForeground(UITheme.SIDEBAR_TEXT);
        }
        activeNavBtn = btn;
        btn.setBackground(UITheme.SIDEBAR_ACTIVE);
        btn.setForeground(Color.WHITE);
        btn.repaint();
    }

    private JButton navButton(String text, boolean visible) {
        JButton btn = new JButton(text);
        btn.setFont(new Font(UITheme.FONT_FAMILY, Font.PLAIN, 13));
        btn.setForeground(UITheme.SIDEBAR_TEXT);
        btn.setBackground(UITheme.SIDEBAR_BG);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(0, 40));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        btn.setVisible(visible);

        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (btn != activeNavBtn) {
                    btn.setBackground(UITheme.SIDEBAR_HOVER);
                }
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (btn != activeNavBtn) {
                    btn.setBackground(UITheme.SIDEBAR_BG);
                }
            }
        });
        return btn;
    }

    private JLabel sectionLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 10));
        lbl.setForeground(UITheme.SIDEBAR_MUTED);
        lbl.setBorder(new EmptyBorder(14, 12, 4, 12));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to logout?", "Logout",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            this.dispose();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        }
    }
}
