package org.example.smartpay.ui;

import org.example.smartpay.model.Merchant;
import org.example.smartpay.repository.MerchantRepository;
import org.example.smartpay.security.BCryptHasher;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class MerchantEnrollmentPanel extends JPanel {

    private final MerchantRepository merchantRepository;

    private JTextField   nameField;
    private JTextField   ownerField;
    private JTextField   mobileField;
    private JTextField   accountField;
    private JTextField   ifscField;
    private JTextArea    addressField;
    private JPasswordField passwordField;

    private JTable merchantTable;
    private DefaultTableModel tableModel;
    private JTextField searchField;

    public MerchantEnrollmentPanel(MerchantRepository merchantRepository) {
        this.merchantRepository = merchantRepository;

        setLayout(new BorderLayout(20, 0));
        setBorder(UITheme.pagePadding());
        setBackground(UITheme.BG_PAGE);

        buildHeader();
        buildContent();
        refreshTable();
    }

    private void buildHeader() {
        JLabel title = new JLabel("Merchant Management");
        title.setFont(UITheme.fontH2());
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setBorder(new EmptyBorder(0, 0, 20, 0));
        add(title, BorderLayout.NORTH);
    }

    private void buildContent() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildFormPanel(), buildTablePanel());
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
        gbc.insets = new Insets(3, 0, 3, 0);
        int row = 0;

        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        fields.add(sectionHeading("Business Information"), gbc);

        gbc.gridy = row++;
        fields.add(fieldLabel("Business / Store Name"), gbc);
        nameField = new JTextField();
        nameField.setToolTipText("e.g. SmartPay Retail Store");
        UITheme.styleField(nameField);
        gbc.gridy = row++;
        fields.add(nameField, gbc);

        gbc.gridy = row++;
        fields.add(fieldLabel("Owner Full Name"), gbc);
        ownerField = new JTextField();
        UITheme.styleField(ownerField);
        gbc.gridy = row++;
        fields.add(ownerField, gbc);

        gbc.gridy = row++;
        fields.add(fieldLabel("Store Address"), gbc);
        addressField = new JTextArea(3, 20);
        addressField.setLineWrap(true);
        addressField.setWrapStyleWord(true);
        UITheme.styleTextArea(addressField);
        JScrollPane addrScroll = new JScrollPane(addressField);
        addrScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1));
        gbc.gridy = row++;
        fields.add(addrScroll, gbc);

        gbc.gridy = row++; gbc.insets = new Insets(12, 0, 3, 0);
        fields.add(sectionHeading("Login Credentials"), gbc);
        gbc.insets = new Insets(3, 0, 3, 0);

        gbc.gridy = row++;
        fields.add(fieldLabel("Mobile Number (Login Username)"), gbc);
        mobileField = new JTextField();
        mobileField.setToolTipText("10-digit mobile number");
        UITheme.styleField(mobileField);
        gbc.gridy = row++;
        fields.add(mobileField, gbc);

        gbc.gridy = row++;
        fields.add(fieldLabel("Login Password"), gbc);
        passwordField = new JPasswordField();
        passwordField.setToolTipText("Min. 6 characters");
        UITheme.styleField(passwordField);
        gbc.gridy = row++;
        fields.add(passwordField, gbc);

        gbc.gridy = row++; gbc.insets = new Insets(12, 0, 3, 0);
        fields.add(sectionHeading("Settlement Details"), gbc);
        gbc.insets = new Insets(3, 0, 3, 0);

        gbc.gridy = row++;
        fields.add(fieldLabel("Settlement Account Number"), gbc);
        accountField = new JTextField();
        UITheme.styleField(accountField);
        gbc.gridy = row++;
        fields.add(accountField, gbc);

        gbc.gridy = row++;
        fields.add(fieldLabel("Bank IFSC Code"), gbc);
        ifscField = new JTextField();
        ifscField.setToolTipText("e.g. SBIN0001234");
        UITheme.styleField(ifscField);
        gbc.gridy = row++;
        fields.add(ifscField, gbc);

        card.add(fields, BorderLayout.CENTER);

        JButton submitBtn = UITheme.successButton("Register Merchant");
        submitBtn.setPreferredSize(new Dimension(0, 42));
        submitBtn.addActionListener(e -> saveMerchant());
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
        JLabel tableTitle = new JLabel("Registered Merchants");
        tableTitle.setFont(UITheme.fontH3());
        tableTitle.setForeground(UITheme.TEXT_PRIMARY);
        header.add(tableTitle, BorderLayout.WEST);

        searchField = new JTextField();
        searchField.setToolTipText("Search merchants...");
        UITheme.styleField(searchField);
        searchField.setPreferredSize(new Dimension(220, 32));
        searchField.addCaretListener(e -> filterTable(searchField.getText().trim()));
        header.add(searchField, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        String[] cols = {"S.No", "Store Name", "Owner", "Mobile", "Account No.", "IFSC", "Hidden_ID"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        merchantTable = new JTable(tableModel);
        UITheme.styleTable(merchantTable);
        merchantTable.getColumnModel().getColumn(0).setMaxWidth(50);
        
        // Hide the actual Database ID column
        merchantTable.getColumnModel().getColumn(6).setMinWidth(0);
        merchantTable.getColumnModel().getColumn(6).setMaxWidth(0);
        merchantTable.getColumnModel().getColumn(6).setWidth(0);

        JScrollPane scroll = new JScrollPane(merchantTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1));
        scroll.getViewport().setBackground(UITheme.BG_CARD);
        card.add(scroll, BorderLayout.CENTER);

        JButton refreshBtn = UITheme.outlineButton("Refresh");
        refreshBtn.addActionListener(e -> refreshTable());
        
        JButton deleteBtn = UITheme.dangerButton("Delete Merchant");
        deleteBtn.addActionListener(e -> deleteSelectedMerchant());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.add(deleteBtn);
        btnRow.add(refreshBtn);
        card.add(btnRow, BorderLayout.SOUTH);

        return card;
    }

    private void deleteSelectedMerchant() {
        int selectedRow = merchantTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a merchant to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int merchantId = (Integer) tableModel.getValueAt(selectedRow, 6);
        String storeName = (String) tableModel.getValueAt(selectedRow, 1);

        int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to completely delete merchant '" + storeName + "' (ID: " + merchantId + ")?\nThis will also delete all their transactions permanently.", 
                "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                merchantRepository.deleteMerchantAndTransactions(merchantId);
                JOptionPane.showMessageDialog(this, "Merchant deleted successfully.", "Deleted", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Failed to delete merchant: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        }
    }

    private void saveMerchant() {
        String name     = nameField.getText().trim();
        String owner    = ownerField.getText().trim();
        String mobile   = mobileField.getText().trim();
        String password = new String(passwordField.getPassword());
        String account  = accountField.getText().trim();
        String ifsc     = ifscField.getText().trim();
        String address  = addressField.getText().trim();

        if (name.isEmpty() || owner.isEmpty() || mobile.isEmpty() || password.isEmpty()
                || account.isEmpty() || ifsc.isEmpty() || address.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields are required.", "Validation",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (password.length() < 6) {
            JOptionPane.showMessageDialog(this, "Password must be at least 6 characters.", "Validation",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            if (merchantRepository.findByMobileNumber(mobile) != null) {
                JOptionPane.showMessageDialog(this, "A merchant with this mobile number already exists.",
                        "Duplicate", JOptionPane.ERROR_MESSAGE);
                return;
            }
            String hash = BCryptHasher.hashPassword(password);
            Merchant m = new Merchant(name, owner, mobile, account, ifsc, address, hash);
            merchantRepository.save(m);
            JOptionPane.showMessageDialog(this, "Merchant registered successfully!", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            refreshTable();
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        nameField.setText(""); ownerField.setText(""); mobileField.setText("");
        passwordField.setText(""); accountField.setText(""); ifscField.setText("");
        addressField.setText("");
    }

    private void refreshTable() {
        try {
            tableModel.setRowCount(0);
            int serialNo = 1;
            for (Merchant m : merchantRepository.findAll()) {
                tableModel.addRow(new Object[]{
                        serialNo++, m.getMerchantName(), m.getOwnerName(),
                        m.getMobileNumber(), m.getBankAccountNumber(), m.getIfscCode(), m.getId()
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
            for (Merchant m : merchantRepository.findAll()) {
                if (m.getMerchantName().toLowerCase().contains(lower) ||
                    m.getOwnerName().toLowerCase().contains(lower) ||
                    m.getMobileNumber().contains(kw)) {
                    tableModel.addRow(new Object[]{
                            serialNo++, m.getMerchantName(), m.getOwnerName(),
                            m.getMobileNumber(), m.getBankAccountNumber(), m.getIfscCode(), m.getId()
                    });
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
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
