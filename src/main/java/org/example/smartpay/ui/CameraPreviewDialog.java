package org.example.smartpay.ui;

import org.example.smartpay.sdk.CameraState;
import org.example.smartpay.sdk.SonixCameraManager;
import org.example.smartpay.sdk.VeinProcessor;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Modal dialog that shows a live palm-vein camera feed and provides capture/enrollment controls.
 */
public class CameraPreviewDialog extends JDialog {

    private final CameraPreviewPanel previewPanel;
    private final JLabel statusLabel;
    private final JButton actionButton;
    private final JButton cancelButton;
    private final SonixCameraManager cameraManager;
    private final VeinProcessor veinProcessor;
    private final boolean isEnrollment;

    private byte[] capturedTemplate;
    private byte[] capturedFrame;
    private boolean cancelled = false;
    private Exception enrollmentError;
    private boolean enrollmentStarted = false;

    public CameraPreviewDialog(JFrame owner, SonixCameraManager cameraManager,
                                VeinProcessor veinProcessor, boolean isEnrollment) {
        super(owner, isEnrollment ? "Palm Enrollment" : "Payment Authentication", true);
        this.cameraManager = cameraManager;
        this.veinProcessor = veinProcessor;
        this.isEnrollment = isEnrollment;

        setSize(660, 540);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        previewPanel = new CameraPreviewPanel();
        previewPanel.setPreferredSize(new Dimension(640, 480));
        previewPanel.setBackground(Color.BLACK);

        String statusText = isEnrollment
            ? "Position your palm over the scanner — enrollment will start automatically..."
            : "Place your palm over the scanner and click Capture";
        statusLabel = new JLabel(statusText, SwingConstants.CENTER);
        statusLabel.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));
        statusLabel.setForeground(UITheme.PRIMARY);
        statusLabel.setBorder(new EmptyBorder(4, 8, 4, 8));

        String buttonText = isEnrollment ? "↻ Retry Capture" : "↻ Retry Capture";
        actionButton = UITheme.primaryButton(buttonText);
        actionButton.setPreferredSize(new Dimension(220, 42));
        actionButton.addActionListener(e -> startEnrollment());

        cancelButton = UITheme.outlineButton("Cancel");
        cancelButton.addActionListener(e -> {
            cancelled = true;
            dispose();
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttonPanel.setBackground(UITheme.BG_PAGE);
        buttonPanel.add(actionButton);
        buttonPanel.add(cancelButton);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 8));
        bottomPanel.setBackground(UITheme.BG_PAGE);
        bottomPanel.setBorder(new EmptyBorder(8, 16, 12, 16));
        bottomPanel.add(statusLabel, BorderLayout.NORTH);
        bottomPanel.add(buttonPanel, BorderLayout.CENTER);

        add(previewPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        cameraManager.setPreviewListener(previewPanel::updateFrame);

        // Start preview only if not already started by the caller
        try {
            cameraManager.startCapture();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            statusLabel.setText("Failed to start camera preview: " + ex.getMessage());
            statusLabel.setForeground(UITheme.DANGER);
        }

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                // Wait 1500ms for camera to stabilise and first frames to arrive before auto-capturing
                Timer timer = new Timer(1500, ev -> startEnrollment());
                timer.setRepeats(false);
                timer.start();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                cameraManager.setPreviewListener(null);
                if (!isEnrollment) {
                    CameraState.clearAll();
                }
            }
        });
    }

    // Removed onAction router since both modes use auto-capture

    private void startEnrollment() {
        if (enrollmentStarted) {
            return;
        }
        enrollmentStarted = true;
        actionButton.setEnabled(false);
        statusLabel.setText("Scanning palm — keep your hand steady...");
        statusLabel.setForeground(UITheme.WARNING);

        SwingWorker<byte[], String> worker = new SwingWorker<>() {
            @Override
            protected byte[] doInBackground() throws Exception {
                // SDK must already be initialized by the caller before opening this dialog.
                // Do NOT call veinProcessor.init() here — it re-opens the chip interface
                // while the camera is already streaming, causing a device conflict.
                if (!veinProcessor.isInitialized()) {
                    throw new Exception("Palm Vein SDK is not initialized. Please restart the application.");
                }

                veinProcessor.setStatusListener(msg -> publish(msg));
                try {
                    return veinProcessor.enrollProcess(cameraManager);
                } finally {
                    veinProcessor.setStatusListener(null);
                }
            }

            @Override
            protected void process(java.util.List<String> chunks) {
                String msg = chunks.get(chunks.size() - 1);
                statusLabel.setText(msg);
            }

            @Override
            protected void done() {
                enrollmentStarted = false;
                try {
                    byte[] template = get();
                    if (template != null && template.length > 0) {
                        capturedTemplate = template;
                        statusLabel.setText("Enrollment successful!");
                        statusLabel.setForeground(UITheme.SUCCESS);
                        Timer timer = new Timer(800, evt -> dispose());
                        timer.setRepeats(false);
                        timer.start();
                    } else {
                        statusLabel.setText("Enrollment failed. Adjust palm position and tap Retry Capture.");
                        statusLabel.setForeground(UITheme.DANGER);
                        actionButton.setEnabled(true);
                    }
                } catch (Exception e) {
                    enrollmentError = e;
                    statusLabel.setText("Error: " + e.getMessage());
                    statusLabel.setForeground(UITheme.DANGER);
                    actionButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    // Removed captureForPayment as we now use startEnrollment for smart auto-capture in both modes

    public byte[] getCapturedTemplate() {
        return capturedTemplate;
    }

    public byte[] getCapturedFrame() {
        return capturedFrame;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public Exception getEnrollmentError() {
        return enrollmentError;
    }
}
