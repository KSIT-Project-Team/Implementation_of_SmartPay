package org.example.smartpay.ui;

import org.example.smartpay.model.Merchant;
import org.example.smartpay.repository.*;
import org.example.smartpay.security.BCryptHasher;
import org.example.smartpay.service.PalmVeinService;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.SQLException;

public class LoginFrame extends JFrame {

    private JTextField      usernameField;
    private JPasswordField  passwordField;
    private JButton         loginButton;
    private JComboBox<String> roleComboBox;
    private JLabel          statusLabel;

    private final MerchantRepository  merchantRepository;
    private final UserRepository      userRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository  auditLogRepository;
    private final AdminLogRepository  adminLogRepository;
    private final SettingRepository   settingRepository;
    private final PalmVeinService     veinService;

    public LoginFrame() {
        this.merchantRepository     = new MerchantRepository();
        this.userRepository         = new UserRepository();
        this.transactionRepository  = new TransactionRepository();
        this.auditLogRepository     = new AuditLogRepository();
        this.adminLogRepository     = new AdminLogRepository();
        this.settingRepository      = new SettingRepository();
        this.veinService            = new PalmVeinService(userRepository, settingRepository);

        FlatLightLaf.setup();

        setTitle("SmartPay - Secure Biometric Payment Terminal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(480, 600);
        setMinimumSize(new Dimension(420, 540));
        setLocationRelativeTo(null);
        setResizable(false);

        initUI();
    }

    private void initUI() {
        // Center everything on a clean background
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(new Color(240, 243, 247));
        setContentPane(root);

        // ── Single login card ──
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(UITheme.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 218, 228), 1),
                new EmptyBorder(40, 40, 40, 40)
        ));
        card.setPreferredSize(new Dimension(400, 520));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.weightx = 1.0;
        c.insets = new Insets(4, 0, 4, 0);

        // Logo / Brand
        JLabel brandLabel = new JLabel("SMARTPAY", SwingConstants.CENTER);
        brandLabel.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 28));
        brandLabel.setForeground(UITheme.PRIMARY);
        c.gridy = 0;
        card.add(brandLabel, c);

        JLabel tagLine = new JLabel("Secure Biometric Payment Terminal", SwingConstants.CENTER);
        tagLine.setFont(UITheme.fontSmall());
        tagLine.setForeground(UITheme.TEXT_SECONDARY);
        c.gridy = 1; c.insets = new Insets(0, 0, 32, 0);
        card.add(tagLine, c);

        // Role
        c.gridy = 2; c.insets = new Insets(6, 0, 2, 0);
        card.add(formLabel("Login Role"), c);
        roleComboBox = new JComboBox<>(new String[]{"Merchant Operator", "System Administrator"});
        roleComboBox.setFont(UITheme.fontBody());
        c.gridy = 3; c.insets = new Insets(2, 0, 16, 0);
        card.add(roleComboBox, c);

        // Username
        c.gridy = 4; c.insets = new Insets(6, 0, 2, 0);
        card.add(formLabel("Username / Mobile"), c);
        usernameField = new JTextField();
        usernameField.setToolTipText("Mobile number or 'admin'");
        UITheme.styleField(usernameField);
        c.gridy = 5; c.insets = new Insets(2, 0, 16, 0);
        card.add(usernameField, c);

        // Password
        c.gridy = 6; c.insets = new Insets(6, 0, 2, 0);
        card.add(formLabel("Password"), c);
        passwordField = new JPasswordField();
        UITheme.styleField(passwordField);
        c.gridy = 7; c.insets = new Insets(2, 0, 28, 0);
        card.add(passwordField, c);

        // Login button
        loginButton = UITheme.primaryButton("Sign In");
        loginButton.setPreferredSize(new Dimension(0, 44));
        loginButton.addActionListener(this::handleLogin);
        c.gridy = 8; c.insets = new Insets(4, 0, 12, 0);
        card.add(loginButton, c);

        // Status
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(UITheme.fontSmall());
        statusLabel.setForeground(UITheme.DANGER);
        c.gridy = 9; c.insets = new Insets(0, 0, 0, 0);
        card.add(statusLabel, c);

        // Footer
        c.gridy = 10; c.insets = new Insets(24, 0, 0, 0);
        JLabel footer = new JLabel("SmartPay v1.2  |  Secure Terminal", SwingConstants.CENTER);
        footer.setFont(UITheme.fontSmall());
        footer.setForeground(UITheme.TEXT_SECONDARY);
        card.add(footer, c);

        root.add(card, new GridBagConstraints());

        passwordField.addActionListener(this::handleLogin);
        usernameField.addActionListener(this::handleLogin);
    }

    private JLabel formLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UITheme.fontBold());
        lbl.setForeground(UITheme.TEXT_PRIMARY);
        return lbl;
    }

    private void handleLogin(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        boolean isAdmin = roleComboBox.getSelectedIndex() == 1;

        if (username.isEmpty() || password.isEmpty()) {
            setStatus("Please enter all credentials.", false);
            return;
        }

        loginButton.setEnabled(false);
        setStatus("Authenticating...", null);

        SwingUtilities.invokeLater(() -> {
            try {
                if (isAdmin) {
                    if ("admin".equals(username) && "admin123".equals(password)) {
                        openDashboard(null);
                    } else {
                        setStatus("Invalid administrator credentials.", false);
                        loginButton.setEnabled(true);
                    }
                } else {
                    Merchant merchant = merchantRepository.findByMobileNumber(username);
                    if (merchant != null && BCryptHasher.checkPassword(password, merchant.getPasswordHash())) {
                        openDashboard(merchant);
                    } else {
                        setStatus("Invalid mobile number or password.", false);
                        loginButton.setEnabled(true);
                    }
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
                setStatus("Database connection error.", false);
                loginButton.setEnabled(true);
            }
        });
    }

    private void setStatus(String text, Boolean success) {
        statusLabel.setText(text);
        if (success == null) {
            statusLabel.setForeground(UITheme.PRIMARY);
        } else {
            statusLabel.setForeground(success ? UITheme.SUCCESS : UITheme.DANGER);
        }
    }

    private void openDashboard(Merchant merchant) {
        setStatus("Login successful. Loading terminal...", true);
        loginButton.setEnabled(false);

        SwingWorker<MainFrame, String> loader = new SwingWorker<>() {
            @Override
            protected MainFrame doInBackground() throws Exception {
                publish("Loading modules...");
                MainFrame frame = new MainFrame(
                        merchant, merchantRepository, userRepository,
                        transactionRepository, auditLogRepository,
                        adminLogRepository, settingRepository, veinService);
                publish("Ready!");
                return frame;
            }

            @Override
            protected void process(java.util.List<String> chunks) {
                setStatus(chunks.get(chunks.size() - 1), null);
            }

            @Override
            protected void done() {
                try {
                    MainFrame mainFrame = get();
                    mainFrame.setVisible(true);
                    LoginFrame.this.dispose();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    setStatus("Failed to open terminal: " + ex.getMessage(), false);
                    loginButton.setEnabled(true);
                }
            }
        };
        loader.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
