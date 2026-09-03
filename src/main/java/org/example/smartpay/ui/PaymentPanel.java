package org.example.smartpay.ui;

import org.example.smartpay.model.Merchant;
import org.example.smartpay.model.Transaction;
import org.example.smartpay.model.User;
import org.example.smartpay.sdk.CameraState;
import org.example.smartpay.sdk.SonixCameraManager;
import org.example.smartpay.sdk.VeinProcessor;
import org.example.smartpay.service.PalmVeinService;
import org.example.smartpay.service.PaymentService;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;

public class PaymentPanel extends JPanel {

    private final Merchant merchant;
    private final PalmVeinService veinService;
    private final PaymentService paymentService;
    private VeinProcessor veinProcessor;
    private final SonixCameraManager cameraManager;

    private JTextField amountField;
    private JComboBox<String> paymentModeCombo;
    private JButton payBtn;
    private JLabel scanStatusLabel;
    private ScannerDisplay scannerDisplay;

    public PaymentPanel(Merchant merchant, PalmVeinService veinService, PaymentService paymentService) {
        this.merchant = merchant;
        this.veinService = veinService;
        this.paymentService = paymentService;
        this.cameraManager = new SonixCameraManager();

        setLayout(new GridBagLayout());
        setBackground(UITheme.BG_PAGE);
        setBorder(UITheme.pagePadding());

        initUI();
    }

    private void initUI() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.weightx = 0;

        gbc.gridy = 0; gbc.insets = new Insets(0, 0, 24, 0);
        JLabel title = new JLabel("Process Payment");
        title.setFont(UITheme.fontH2());
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        add(title, gbc);

        // Amount card
        JPanel amountCard = new JPanel(new BorderLayout(0, 12));
        amountCard.setBackground(UITheme.BG_CARD);
        amountCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1),
                new EmptyBorder(20, 20, 20, 20)
        ));
        amountCard.setPreferredSize(new Dimension(440, 160));

        JLabel amtLabel = new JLabel("Payment Amount (INR)");
        amtLabel.setFont(UITheme.fontBold());
        amtLabel.setForeground(UITheme.TEXT_SECONDARY);

        JPanel amtRow = new JPanel(new BorderLayout(8, 0));
        amtRow.setOpaque(false);
        JLabel rupeeSign = new JLabel("Rs.");
        rupeeSign.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));
        rupeeSign.setForeground(UITheme.TEXT_PRIMARY);
        rupeeSign.setBorder(new EmptyBorder(0, 0, 0, 8));

        amountField = new JTextField();
        amountField.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));
        amountField.setToolTipText("0.00");
        amountField.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, UITheme.BORDER_COLOR));
        amountField.setBackground(UITheme.BG_CARD);

        amtRow.add(rupeeSign, BorderLayout.WEST);
        amtRow.add(amountField, BorderLayout.CENTER);
        
        JPanel modeRow = new JPanel(new BorderLayout(8, 0));
        modeRow.setOpaque(false);
        JLabel modeLabel = new JLabel("Mode:");
        modeLabel.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));
        modeLabel.setForeground(UITheme.TEXT_SECONDARY);
        paymentModeCombo = new JComboBox<>(new String[]{"WALLET", "UPI"});
        paymentModeCombo.setFont(new Font(UITheme.FONT_FAMILY, Font.PLAIN, 16));
        modeRow.add(modeLabel, BorderLayout.WEST);
        modeRow.add(paymentModeCombo, BorderLayout.CENTER);

        amountCard.add(amtLabel, BorderLayout.NORTH);
        amountCard.add(amtRow, BorderLayout.CENTER);
        amountCard.add(modeRow, BorderLayout.SOUTH);

        gbc.gridy = 1; gbc.insets = new Insets(0, 0, 16, 0);
        add(amountCard, gbc);

        // Scanner display
        scannerDisplay = new ScannerDisplay();
        scannerDisplay.setPreferredSize(new Dimension(440, 220));
        gbc.gridy = 2; gbc.insets = new Insets(0, 0, 16, 0);
        add(scannerDisplay, gbc);

        // Status
        scanStatusLabel = new JLabel("Enter amount and tap Pay", SwingConstants.CENTER);
        scanStatusLabel.setFont(UITheme.fontBody());
        scanStatusLabel.setForeground(UITheme.TEXT_SECONDARY);
        gbc.gridy = 3; gbc.insets = new Insets(0, 0, 20, 0);
        add(scanStatusLabel, gbc);

        // Pay button
        payBtn = UITheme.primaryButton("Scan Palm & Pay");
        payBtn.setPreferredSize(new Dimension(440, 48));
        payBtn.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 16));
        payBtn.addActionListener(e -> startPaymentProcess());
        gbc.gridy = 4; gbc.insets = new Insets(0, 0, 0, 0);
        add(payBtn, gbc);
    }

    private void startPaymentProcess() {
        String amountText = amountField.getText().trim();
        if (amountText.isEmpty()) {
            showStatus("Please enter an amount.", UITheme.DANGER);
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showStatus("Enter a valid positive amount.", UITheme.DANGER);
            return;
        }

        payBtn.setEnabled(false);
        amountField.setEnabled(false);
        showStatus("Initializing scanner...", UITheme.TEXT_SECONDARY);
        scannerDisplay.setState(ScannerState.SCANNING, "Waking up camera...");

        SwingWorker<String, String> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                if (veinProcessor == null) {
                    veinProcessor = VeinProcessor.getInstance();
                }
                // SDK must already be initialized at login time via PalmVeinService.initializeSDK().
                // If for some reason it isn't, fail fast with a clear message.
                if (!veinService.isSdkInitialized()) {
                    throw new Exception("Palm Vein SDK is not ready. Please restart the application.");
                }
                if (!cameraManager.openCamera(0)) {
                    throw new Exception("Failed to open camera.");
                }

                final byte[][] templateHolder = new byte[1][];
                final Exception[] extractionError = new Exception[1];
                
                SwingUtilities.invokeAndWait(() -> {
                    JFrame parent = (JFrame) SwingUtilities.getWindowAncestor(PaymentPanel.this);
                    CameraPreviewDialog dialog = new CameraPreviewDialog(parent, cameraManager, veinProcessor, false);
                    dialog.setVisible(true);
                    
                    if (dialog.getEnrollmentError() != null) {
                        extractionError[0] = dialog.getEnrollmentError();
                    } else {
                        templateHolder[0] = dialog.getCapturedTemplate();
                    }
                });

                if (extractionError[0] != null) {
                    throw new Exception("Capture failed: " + extractionError[0].getMessage());
                }
                if (templateHolder[0] == null) {
                    throw new Exception("Capture cancelled or failed. Please retry.");
                }
                
                return java.util.Base64.getEncoder().encodeToString(templateHolder[0]);
            }

            @Override
            protected void process(List<String> chunks) {
                String msg = chunks.get(chunks.size() - 1);
                showStatus(msg, UITheme.TEXT_SECONDARY);
                scannerDisplay.setState(ScannerState.SCANNING, msg);
            }

            @Override
            protected void done() {
                cameraManager.closeCamera();
                try {
                    String liveTemplate = get();
                    showStatus("Scan complete - verifying identity...", UITheme.WARNING);
                    scannerDisplay.setState(ScannerState.VERIFYING, "Verifying...");

                    User matched = veinService.verifyUser(liveTemplate);
                    if (matched != null) {
                        scannerDisplay.setState(ScannerState.SUCCESS, "Matched: " + matched.getFullName());
                        showStatus("Identity verified: " + matched.getFullName(), UITheme.SUCCESS);
                        
                        String mode = (String) paymentModeCombo.getSelectedItem();
                        if ("WALLET".equals(mode)) {
                            Transaction txn = paymentService.processPayment(matched, merchant, amount, "WALLET");
                            showPaymentSuccess(matched, txn, amount, "WALLET");
                            reset();
                        } else {
                            Transaction txn = paymentService.initiateUPIPayment(matched, merchant, amount);
                            pollCashfreeStatus(txn, matched, amount);
                        }
                    } else {
                        // Not recognized — offer retry without losing the entered amount
                        scannerDisplay.setState(ScannerState.FAILED, "Not Recognized");
                        showStatus("Palm not recognized. Adjust hand position and try again.", UITheme.DANGER);
                        payBtn.setEnabled(true);
                        amountField.setEnabled(true);

                        Object[] options = {"Scan Again", "Cancel"};
                        int choice = JOptionPane.showOptionDialog(
                            PaymentPanel.this,
                            "Palm vein not recognized.\n\n" +
                            "Tips for better recognition:\n" +
                            "  • Place your palm flat directly over the scanner\n" +
                            "  • Keep your hand steady and don't move\n" +
                            "  • Ensure the red IR light is clearly visible\n" +
                            "  • Try with the same hand used during enrollment\n",
                            "Authentication Failed — Retry?",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE,
                            null, options, options[0]
                        );
                        if (choice == 0) {
                            // Re-trigger scan keeping the amount intact
                            scannerDisplay.setState(ScannerState.IDLE, "");
                            showStatus("Enter amount and tap Pay", UITheme.TEXT_SECONDARY);
                            startPaymentProcess();
                        } else {
                            scannerDisplay.setState(ScannerState.IDLE, "");
                            showStatus("Payment cancelled.", UITheme.TEXT_SECONDARY);
                        }
                    }
                } catch (Exception ex) {
                    scannerDisplay.setState(ScannerState.FAILED, "Error");
                    showStatus("Error: " + ex.getMessage(), UITheme.DANGER);
                    ex.printStackTrace();
                    payBtn.setEnabled(true);
                    amountField.setEnabled(true);
                } finally {
                    // Only re-enable if not already handled above
                }
            }
        };
        worker.execute();
    }

    private void pollCashfreeStatus(Transaction txn, User user, double amount) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Waiting for UPI Payment", true);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.setSize(350, 150);
        dialog.setLocationRelativeTo(this);
        
        JLabel lbl = new JLabel("Check your UPI app to approve payment...", SwingConstants.CENTER);
        lbl.setFont(UITheme.fontBody());
        JProgressBar pb = new JProgressBar();
        pb.setIndeterminate(true);
        
        dialog.add(lbl, BorderLayout.CENTER);
        dialog.add(pb, BorderLayout.SOUTH);
        dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        SwingWorker<String, Void> poller = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                long startTime = System.currentTimeMillis();
                while (System.currentTimeMillis() - startTime < 120000) { // 2 mins max
                    Thread.sleep(3000);
                    String status = paymentService.getCashfreeGateway().checkPaymentStatus(txn.getExternalTxnId());
                    if ("PAID".equalsIgnoreCase(status) || "SUCCESS".equalsIgnoreCase(status)) return "SUCCESS";
                    if ("FAILED".equalsIgnoreCase(status) || "CANCELLED".equalsIgnoreCase(status)) return "FAILED";
                }
                return "TIMEOUT";
            }

            @Override
            protected void done() {
                dialog.dispose();
                try {
                    String result = get();
                    if ("SUCCESS".equals(result)) {
                        paymentService.finalizeUPIPayment(txn, "SUCCESS", "Cashfree Order PAID");
                        showPaymentSuccess(user, txn, amount, "UPI");
                        reset();
                    } else {
                        paymentService.finalizeUPIPayment(txn, "FAILED", "Payment " + result);
                        JOptionPane.showMessageDialog(PaymentPanel.this, "UPI Payment " + result, "Payment Failed", JOptionPane.ERROR_MESSAGE);
                        reset();
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    try { paymentService.finalizeUPIPayment(txn, "FAILED", "Error polling"); } catch(Exception e){}
                    JOptionPane.showMessageDialog(PaymentPanel.this, "Error checking payment status", "Error", JOptionPane.ERROR_MESSAGE);
                    reset();
                }
            }
        };
        poller.execute();
        dialog.setVisible(true);
    }

    private void showPaymentSuccess(User user, Transaction txn, double amount, String mode) {
        JPanel msg = new JPanel(new GridLayout(0, 1, 0, 6));
        msg.setBorder(new EmptyBorder(8, 8, 8, 8));
        msg.add(boldLabel("Payment Successful"));
        msg.add(plainLabel("Customer: " + user.getFullName()));
        msg.add(plainLabel("Amount: Rs. " + String.format("%,.2f", amount)));
        msg.add(plainLabel("Txn ID: " + txn.getId()));
        if (txn.getExternalTxnId() != null) {
            msg.add(plainLabel("Ext ID: " + txn.getExternalTxnId()));
        }
        msg.add(plainLabel("Mode: " + mode));
        JOptionPane.showMessageDialog(this, msg, "Payment Success", JOptionPane.PLAIN_MESSAGE);
    }

    private JLabel boldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));
        return l;
    }

    private JLabel plainLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.fontBody());
        return l;
    }

    private void showStatus(String text, Color color) {
        scanStatusLabel.setText(text);
        scanStatusLabel.setForeground(color);
    }

    private void reset() {
        amountField.setText("");
        scannerDisplay.setState(ScannerState.IDLE, "");
        showStatus("Enter amount and tap Pay", UITheme.TEXT_SECONDARY);
    }

    private enum ScannerState { IDLE, SCANNING, VERIFYING, SUCCESS, FAILED }

    private static class ScannerDisplay extends JPanel {
        private ScannerState state = ScannerState.IDLE;
        private String statusText = "";
        private float pulse = 0f;
        private Timer pulseTimer;

        ScannerDisplay() {
            setOpaque(true);
            setBackground(UITheme.BG_CARD);
            setBorder(BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1));
            pulseTimer = new Timer(50, e -> {
                if (state == ScannerState.SCANNING) {
                    pulse = (pulse + 0.05f) % (2f * (float) Math.PI);
                    repaint();
                }
            });
            pulseTimer.start();
        }

        void setState(ScannerState state, String text) {
            this.state = state;
            this.statusText = text;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int cx = w / 2, cy = h / 2 - 10;
            int r = Math.min(w, h) / 2 - 20;

            Color ringColor, fillColor;
            String label;

            switch (state) {
                case SCANNING:
                    float alpha = 0.4f + 0.35f * (float) Math.sin(pulse);
                    ringColor = new Color(UITheme.PRIMARY.getRed(), UITheme.PRIMARY.getGreen(), UITheme.PRIMARY.getBlue(), (int) (alpha * 255));
                    fillColor = new Color(UITheme.PRIMARY_LIGHT.getRed(), UITheme.PRIMARY_LIGHT.getGreen(), UITheme.PRIMARY_LIGHT.getBlue(), 120);
                    label = "SCAN";
                    break;
                case VERIFYING:
                    ringColor = UITheme.WARNING;
                    fillColor = UITheme.WARNING_LIGHT;
                    label = "...";
                    break;
                case SUCCESS:
                    ringColor = UITheme.SUCCESS;
                    fillColor = UITheme.SUCCESS_LIGHT;
                    label = "OK";
                    break;
                case FAILED:
                    ringColor = UITheme.DANGER;
                    fillColor = UITheme.DANGER_LIGHT;
                    label = "X";
                    break;
                default:
                    ringColor = UITheme.BORDER_COLOR;
                    fillColor = UITheme.BG_PAGE;
                    label = "PAY";
            }

            if (state == ScannerState.SCANNING) {
                float outerAlpha = 0.15f + 0.15f * (float) Math.sin(pulse);
                g2.setColor(new Color(UITheme.PRIMARY.getRed(), UITheme.PRIMARY.getGreen(), UITheme.PRIMARY.getBlue(), (int) (outerAlpha * 255)));
                g2.setStroke(new BasicStroke(3f));
                g2.drawOval(cx - r - 12, cy - r - 12, (r + 12) * 2, (r + 12) * 2);
            }

            g2.setColor(fillColor);
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);
            g2.setColor(ringColor);
            g2.setStroke(new BasicStroke(state == ScannerState.IDLE ? 1.5f : 2.5f));
            g2.drawOval(cx - r, cy - r, r * 2, r * 2);

            g2.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, r / 2));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(state == ScannerState.IDLE ? UITheme.TEXT_SECONDARY : UITheme.TEXT_PRIMARY);
            g2.drawString(label, cx - fm.stringWidth(label) / 2, cy + fm.getAscent() / 2 - 4);

            if (!statusText.isEmpty()) {
                g2.setFont(UITheme.fontSmall());
                fm = g2.getFontMetrics();
                g2.setColor(UITheme.TEXT_SECONDARY);
                String displayText = statusText;
                int maxWidth = w - 24;
                while (displayText.length() > 3 && fm.stringWidth(displayText) > maxWidth) {
                    displayText = displayText.substring(0, displayText.length() - 4) + "...";
                }
                g2.drawString(displayText, cx - fm.stringWidth(displayText) / 2, h - 14);
            }
            g2.dispose();
        }
    }
}
