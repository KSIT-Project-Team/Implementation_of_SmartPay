package org.example.smartpay.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Swing panel that displays live camera frames received from the palm vein scanner.
 */
public class CameraPreviewPanel extends JPanel {
    private volatile BufferedImage latestFrame;

    public CameraPreviewPanel() {
        setBackground(Color.BLACK);
        setDoubleBuffered(true);
    }

    /**
     * Update the displayed frame with new JPEG bytes from the camera callback.
     */
    public void updateFrame(BufferedImage img) {
        if (img != null) {
            latestFrame = img;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        BufferedImage frame = latestFrame;
        if (frame != null) {
            // Scale to fit while preserving aspect ratio
            double scaleX = (double) getWidth() / frame.getWidth();
            double scaleY = (double) getHeight() / frame.getHeight();
            double scale = Math.min(scaleX, scaleY);
            int w = (int) (frame.getWidth() * scale);
            int h = (int) (frame.getHeight() * scale);
            int x = (getWidth() - w) / 2;
            int y = (getHeight() - h) / 2;
            g.drawImage(frame, x, y, w, h, this);
        } else {
            g.setColor(Color.DARK_GRAY);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Color.WHITE);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            String msg = "Waiting for camera feed...";
            FontMetrics fm = g.getFontMetrics();
            g.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2);
        }
    }
}
