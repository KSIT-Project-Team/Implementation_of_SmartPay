package org.example.smartpay.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class QRGenerator {

    /**
     * Generate a QR Code as a BufferedImage.
     * @param text Content of the QR Code
     * @param width Width in pixels
     * @param height Height in pixels
     * @return BufferedImage representing the QR Code
     * @throws Exception if generation fails
     */
    public static BufferedImage generateQRCodeImage(String text, int width, int height) throws Exception {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, width, height);
        return MatrixToImageWriter.toBufferedImage(bitMatrix);
    }

    /**
     * Generate a QR Code and save it to a file.
     * @param text Content of the QR Code
     * @param width Width in pixels
     * @param height Height in pixels
     * @param filePath Output file path
     * @throws Exception if generation/write fails
     */
    public static void generateQRCodeFile(String text, int width, int height, String filePath) throws Exception {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, width, height);
        File outputFile = new File(filePath);
        File parentDir = outputFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }
        MatrixToImageWriter.writeToPath(bitMatrix, "PNG", outputFile.toPath());
    }
}
