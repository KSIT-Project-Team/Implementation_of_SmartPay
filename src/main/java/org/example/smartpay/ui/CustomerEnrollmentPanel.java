package org.example.smartpay.ui;

import org.example.smartpay.model.User;
import org.example.smartpay.repository.UserRepository;
import org.example.smartpay.sdk.CameraState;
import org.example.smartpay.sdk.SonixCameraManager;
import org.example.smartpay.sdk.VeinProcessor;
import org.example.smartpay.service.PalmVeinService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class CustomerEnrollmentPanel extends JPanel {

    private final UserRepository userRepository;
    private final PalmVeinService veinService;
    private VeinProcessor veinProcessor;
    private final SonixCameraManager cameraManager;

    private JTextField nameField;
    private JTextField mobileField;
    private JTextField upiField;
    private JButton startScanBtn;
    private JLabel scanStatusLabel;
    private JLabel scanStateIcon;
    private JLabel scanStateText;
    private String capturedTemplateBase64 = null;
    private JTable customerTable;
    private DefaultTableModel tableModel;
    private JTextField searchField;

    public CustomerEnrollmentPanel(UserRepository userRepository, PalmVeinService veinService) {
        this.userRepository = userRepository;
        this.veinService = veinService;
        this.cameraManager = new SonixCameraManager();

        setLayout(new BorderLayout(20, 0));
        setBorder(UITheme.pagePadding());
        setBackground(UITheme.BG_PAGE);

        buildHeader();
        buildContent();
        refreshTable();
    }

    private void buildHeader() {
        JLabel title = new JLabel("Customer Enrollment");
        title.setFont(UITheme.fontH2());
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setBorder(new EmptyBorder(0, 0, 20, 0));
        add(title, BorderLayout.NORTH);
    }

    private void buildContent() {
        Component left = buildFormPanel();
        left.setPreferredSize(new Dimension(400, 0));
        JPanel right = buildTablePanel();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(420);
        split.setResizeWeight(0.35);
        split.setBorder(null);
        split.setDividerSize(8);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);
    }

    private Component buildFormPanel() {
        JPanel card = UITheme.card();
        card.setLayout(new BorderLayout(0, 16));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(4, 0, 4, 0);
        int row = 0;

        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        fields.add(sectionHeading("Customer Details"), gbc);

        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        fields.add(fieldLabel("Full Name"), gbc);
        nameField = new JTextField();
        nameField.setToolTipText("e.g. Ravi Kumar");
        UITheme.styleField(nameField);
        gbc.gridy = row++;
        fields.add(nameField, gbc);

        gbc.gridy = row++;
        fields.add(fieldLabel("Mobile Number"), gbc);
        mobileField = new JTextField();
        mobileField.setToolTipText("10-digit mobile number");
        UITheme.styleField(mobileField);
        gbc.gridy = row++;
        fields.add(mobileField, gbc);

        gbc.gridy = row++;
        fields.add(fieldLabel("UPI ID"), gbc);
        upiField = new JTextField();
        upiField.setToolTipText("e.g. name@upi");
        UITheme.styleField(upiField);
        gbc.gridy = row++;
        fields.add(upiField, gbc);

        gbc.gridy = row++; gbc.insets = new Insets(16, 0, 4, 0);
        fields.add(sectionHeading("Biometric Enrollment"), gbc);
        gbc.insets = new Insets(4, 0, 4, 0);

        JPanel scanWidget = new JPanel(new BorderLayout(12, 0));
        scanWidget.setBackground(UITheme.BG_PAGE);
        scanWidget.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1),
                new EmptyBorder(10, 14, 10, 14)
        ));
        scanStateIcon = new JLabel("[P]", SwingConstants.CENTER);
        scanStateIcon.setFont(new Font("Consolas", Font.PLAIN, 20));
        scanStateIcon.setForeground(UITheme.TEXT_SECONDARY);
        scanStateIcon.setPreferredSize(new Dimension(40, 40));
        scanStateText = new JLabel("Scanner idle - ready to enroll");
        scanStateText.setFont(UITheme.fontBody());
        scanStateText.setForeground(UITheme.TEXT_SECONDARY);
        scanWidget.add(scanStateIcon, BorderLayout.WEST);
        scanWidget.add(scanStateText, BorderLayout.CENTER);
        gbc.gridy = row++;
        fields.add(scanWidget, gbc);

        scanStatusLabel = new JLabel("Ready to scan", SwingConstants.CENTER);
        scanStatusLabel.setFont(UITheme.fontSmall());
        scanStatusLabel.setForeground(UITheme.TEXT_SECONDARY);
        gbc.gridy = row++;
        fields.add(scanStatusLabel, gbc);

        startScanBtn = UITheme.outlineButton("Start Palm Scanner");
        startScanBtn.setPreferredSize(new Dimension(0, 38));
        startScanBtn.addActionListener(e -> startEnrollmentScan());
        gbc.gridy = row++;
        fields.add(startScanBtn, gbc);

        card.add(fields, BorderLayout.CENTER);

        JButton submitBtn = UITheme.successButton("Complete Registration");
        submitBtn.setPreferredSize(new Dimension(0, 42));
        submitBtn.addActionListener(e -> saveCustomer());
        card.add(submitBtn, BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(card);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private JPanel buildTablePanel() {
        JPanel card = UITheme.card();
        card.setLayout(new BorderLayout(0, 12));

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        JLabel tableTitle = new JLabel("Registered Customers");
        tableTitle.setFont(UITheme.fontH3());
        tableTitle.setForeground(UITheme.TEXT_PRIMARY);
        header.add(tableTitle, BorderLayout.WEST);

        searchField = new JTextField();
        searchField.setToolTipText("Search by name, mobile or UPI");
        UITheme.styleField(searchField);
        searchField.setPreferredSize(new Dimension(240, 32));
        searchField.addCaretListener(e -> filterTable(searchField.getText().trim()));
        header.add(searchField, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        String[] cols = {"S.No", "Name", "Mobile", "UPI ID", "Balance", "Status", "Hidden_ID"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        customerTable = new JTable(tableModel);
        UITheme.styleTable(customerTable);
        customerTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, v, sel, focus, r, c);
                String val = v != null ? v.toString() : "";
                lbl.setForeground("ACTIVE".equalsIgnoreCase(val) ? UITheme.SUCCESS : UITheme.DANGER);
                lbl.setFont(UITheme.fontBold());
                return lbl;
            }
        });
        customerTable.getColumnModel().getColumn(0).setMaxWidth(50);
        customerTable.getColumnModel().getColumn(4).setPreferredWidth(100);
        
        // Hide the actual Database ID column
        customerTable.getColumnModel().getColumn(6).setMinWidth(0);
        customerTable.getColumnModel().getColumn(6).setMaxWidth(0);
        customerTable.getColumnModel().getColumn(6).setWidth(0);

        JScrollPane scroll = new JScrollPane(customerTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1));
        scroll.getViewport().setBackground(UITheme.BG_CARD);
        card.add(scroll, BorderLayout.CENTER);

        JButton refreshBtn = UITheme.outlineButton("Refresh");
        refreshBtn.addActionListener(e -> refreshTable());
        
        JButton deleteBtn = UITheme.dangerButton("Delete User");
        deleteBtn.addActionListener(e -> deleteSelectedCustomer());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.add(deleteBtn);
        btnRow.add(refreshBtn);
        card.add(btnRow, BorderLayout.SOUTH);

        return card;
    }

    private void deleteSelectedCustomer() {
        int selectedRow = customerTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a customer to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int userId = (Integer) tableModel.getValueAt(selectedRow, 6);
        String name = (String) tableModel.getValueAt(selectedRow, 1);

        int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to completely delete customer '" + name + "' (ID: " + userId + ")?\nThis will also delete all their transactions permanently.", 
                "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                veinService.deleteUser(userId);
                JOptionPane.showMessageDialog(this, "Customer deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to delete customer: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        }
    }

    // ── Scan logic ────────────────────────────────────────────────────────────

    private void startEnrollmentScan() {
        startScanBtn.setEnabled(false);
        capturedTemplateBase64 = null;
        setScannerState("Initializing scanner...", UITheme.PRIMARY, "...");

        SwingWorker<String, String> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                if (veinProcessor == null) {
                    veinProcessor = VeinProcessor.getInstance();
                }
                // Ensure SDK is fully initialized (chip decrypt + activation) before opening camera.
                // This must happen BEFORE openCamera() to avoid device conflicts.
                if (!veinService.isSdkInitialized() && !veinService.initializeSDK()) {
                    throw new Exception("Palm vein SDK activation failed. Close other scanner apps and retry.");
                }
                if (!cameraManager.openCamera(0)) {
                    throw new Exception("Failed to open camera. Check USB connection.");
                }

                final byte[][] templateHolder = new byte[1][];
                final Exception[] enrollmentError = new Exception[1];

                SwingUtilities.invokeAndWait(() -> {
                    JFrame parent = (JFrame) SwingUtilities.getWindowAncestor(CustomerEnrollmentPanel.this);
                    CameraPreviewDialog dialog = new CameraPreviewDialog(parent, cameraManager, veinProcessor, true);
                    dialog.setVisible(true);
                    templateHolder[0] = dialog.getCapturedTemplate();
                    enrollmentError[0] = dialog.getEnrollmentError();
                });

                if (templateHolder[0] == null) {
                    if (enrollmentError[0] != null) {
                        throw enrollmentError[0];
                    }
                    throw new Exception("Enrollment cancelled or failed.");
                }
                return java.util.Base64.getEncoder().encodeToString(templateHolder[0]);
            }

            @Override
            protected void process(List<String> chunks) {
                String msg = chunks.get(chunks.size() - 1);
                scanStatusLabel.setText(msg);
                boolean bad = msg.toLowerCase().contains("abnormal") || msg.toLowerCase().contains("invalid");
                setScannerState(msg, bad ? UITheme.DANGER : UITheme.PRIMARY, bad ? "X" : "P");
            }

            @Override
            protected void done() {
                cameraManager.closeCamera();
                try {
                    capturedTemplateBase64 = get();
                    setScannerState("Palm enrolled - ready to save", UITheme.SUCCESS, "OK");
                    scanStatusLabel.setText("Palm enrolled successfully.");
                    startScanBtn.setText("Re-Scan Palm");
                    startScanBtn.setEnabled(true);
                } catch (Exception ex) {
                    setScannerState("Enrollment failed: " + ex.getMessage(), UITheme.DANGER, "X");
                    scanStatusLabel.setText("Enrollment failed.");
                    startScanBtn.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void saveCustomer() {
        String name   = nameField.getText().trim();
        String mobile = mobileField.getText().trim();
        String upi    = upiField.getText().trim();
        String template = capturedTemplateBase64;

        // ── Validation ──────────────────────────────────────────────────────
        if (name.isEmpty() || mobile.isEmpty() || upi.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields are required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (template == null || template.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please complete palm vein enrollment first.", "Biometric Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!mobile.matches("\\d{10}")) {
            JOptionPane.showMessageDialog(this, "Mobile number must be exactly 10 digits.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!upi.contains("@")) {
            JOptionPane.showMessageDialog(this, "UPI ID must be in format name@provider (e.g. john@upi)", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Disable button while saving
        JButton saveBtn = findSaveButton();
        if (saveBtn != null) saveBtn.setEnabled(false);
        setScannerState("Saving to database...", UITheme.PRIMARY, "[S]");

        // ── Run DB save off the EDT so the UI stays responsive ────────────
        SwingWorker<org.example.smartpay.model.User, Void> saveWorker = new SwingWorker<>() {
            @Override
            protected org.example.smartpay.model.User doInBackground() throws Exception {
                // Check duplicate
                if (userRepository.findByMobileNumber(mobile) != null) {
                    throw new Exception("A customer with mobile number " + mobile + " already exists.");
                }
                // Enroll (AES-encrypt template + insert into DB)
                return veinService.enrollUser(name, mobile, upi, template);
            }

            @Override
            protected void done() {
                if (saveBtn != null) saveBtn.setEnabled(true);
                try {
                    org.example.smartpay.model.User saved = get();
                    setScannerState("Saved! Customer ID: " + saved.getId(), UITheme.SUCCESS, "[OK]");
                    JOptionPane.showMessageDialog(
                            CustomerEnrollmentPanel.this,
                            "Customer registered successfully!\n\nName: " + saved.getFullName()
                                    + "\nID: " + saved.getId()
                                    + "\nMobile: " + saved.getMobileNumber(),
                            "Enrollment Complete",
                            JOptionPane.INFORMATION_MESSAGE);
                    clearForm();
                    refreshTable();
                } catch (java.util.concurrent.ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    setScannerState("Save failed: " + cause.getMessage(), UITheme.DANGER, "[X]");
                    String msg = cause.getMessage();
                    // Give friendly DB connection error
                    if (msg != null && (msg.contains("Connection refused") || msg.contains("Communications link"))) {
                        msg = "Cannot connect to database.\n\nMake sure MySQL is running:\n"
                            + "  Run start.bat first, then retry.";
                    }
                    JOptionPane.showMessageDialog(CustomerEnrollmentPanel.this,
                            "Save failed:\n" + msg, "Error", JOptionPane.ERROR_MESSAGE);
                    cause.printStackTrace();
                } catch (Exception ex) {
                    setScannerState("Save failed", UITheme.DANGER, "[X]");
                    JOptionPane.showMessageDialog(CustomerEnrollmentPanel.this,
                            "Save failed:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    ex.printStackTrace();
                }
            }
        };
        saveWorker.execute();
    }

    /** Walk the component tree to find the submit button (avoids storing a field reference). */
    private JButton findSaveButton() {
        // Walk parents to find the card panel and its SOUTH button
        java.awt.Container c = this;
        while (c != null) {
            for (java.awt.Component comp : c.getComponents()) {
                if (comp instanceof JButton btn) {
                    if (btn.getText() != null && btn.getText().contains("Registration")) return btn;
                }
            }
            c = c.getParent();
        }
        return null;
    }

    private void clearForm() {
        nameField.setText(""); mobileField.setText(""); upiField.setText("");
        capturedTemplateBase64 = null;
        startScanBtn.setText("Start Palm Scanner");
        startScanBtn.setEnabled(true);
        setScannerState("Scanner idle - ready to enroll", UITheme.TEXT_SECONDARY, "[P]");
        scanStatusLabel.setText("Ready to scan");
    }

    private void refreshTable() {
        try {
            tableModel.setRowCount(0);
            int serialNo = 1;
            for (User u : userRepository.findAll()) {
                tableModel.addRow(new Object[]{
                        serialNo++, u.getFullName(), u.getMobileNumber(), u.getUpiId(),
                        String.format("Rs. %.2f", u.getWalletBalance()), u.getStatus(), u.getId()
                });
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void filterTable(String kw) {
        if (kw.isEmpty()) { refreshTable(); return; }
        String lower = kw.toLowerCase();
        try {
            tableModel.setRowCount(0);
            int serialNo = 1;
            for (User u : userRepository.findAll()) {
                if (u.getFullName().toLowerCase().contains(lower) ||
                    u.getMobileNumber().contains(kw) ||
                    u.getUpiId().toLowerCase().contains(lower)) {
                    tableModel.addRow(new Object[]{
                            serialNo++, u.getFullName(), u.getMobileNumber(), u.getUpiId(),
                            String.format("Rs. %.2f", u.getWalletBalance()), u.getStatus(), u.getId()
                    });
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void setScannerState(String text, Color color, String icon) {
        scanStateIcon.setText(icon);
        scanStateIcon.setForeground(color);
        scanStateText.setText(text);
        scanStateText.setForeground(color);
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.fontBold());
        l.setForeground(UITheme.TEXT_PRIMARY);
        return l;
    }

    private JLabel sectionHeading(String text) {
        JLabel l = new JLabel(text.toUpperCase());
        l.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 10));
        l.setForeground(UITheme.TEXT_SECONDARY);
        l.setBorder(new EmptyBorder(8, 0, 2, 0));
        return l;
    }
}
