package org.example.smartpay.util;

import org.example.smartpay.model.Merchant;
import org.example.smartpay.model.Transaction;
import org.example.smartpay.model.User;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import javax.imageio.ImageIO;

public class ReceiptGenerator {

    public static void generateReceiptPDF(Transaction tx, User user, Merchant merchant, File outputFile) throws Exception {
        Document document = new Document(PageSize.A6); // Compact receipt size
        PdfWriter.getInstance(document, new FileOutputStream(outputFile));
        document.open();

        // Title and Fonts
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.BLACK);
        Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.DARK_GRAY);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
        Font footerFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

        Paragraph header = new Paragraph("SMARTPAY RECEIPT", titleFont);
        header.setAlignment(Element.ALIGN_CENTER);
        header.setSpacingAfter(15);
        document.add(header);

        // Merchant Details
        Paragraph merchantDetails = new Paragraph(
                merchant.getMerchantName() + "\n" +
                merchant.getBusinessAddress() + "\n" +
                "Phone: " + merchant.getMobileNumber(), boldFont);
        merchantDetails.setAlignment(Element.ALIGN_CENTER);
        merchantDetails.setSpacingAfter(15);
        document.add(merchantDetails);

        // Divider
        document.add(new Paragraph("--------------------------------------------------", normalFont));

        // Details Table
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setSpacingBefore(5);
        table.setSpacingAfter(10);

        addCell(table, "Transaction ID:", boldFont);
        addCell(table, String.valueOf(tx.getId()), normalFont);

        addCell(table, "Date & Time:", boldFont);
        addCell(table, new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(tx.getTransactionTime()), normalFont);

        addCell(table, "Customer:", boldFont);
        addCell(table, user.getFullName(), normalFont);

        addCell(table, "Payment Mode:", boldFont);
        addCell(table, tx.getPaymentMode(), normalFont);

        addCell(table, "Status:", boldFont);
        addCell(table, tx.getTransactionStatus(), normalFont);

        addCell(table, "Amount Paid:", boldFont);
        addCell(table, String.format("%.2f INR", tx.getAmount()), boldFont);

        document.add(table);

        // Divider
        document.add(new Paragraph("--------------------------------------------------", normalFont));

        // QR Code generation & embedding
        String qrText = String.format("TXN:%d|AMT:%.2f|MERCHANT:%s|CUSTOMER:%s|TIME:%d",
                tx.getId(), tx.getAmount(), merchant.getMerchantName(), user.getFullName(), tx.getTransactionTime().getTime());
        
        BufferedImage qrImage = QRGenerator.generateQRCodeImage(qrText, 120, 120);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(qrImage, "PNG", baos);
        byte[] qrBytes = baos.toByteArray();

        Image pdfQR = Image.getInstance(qrBytes);
        pdfQR.setAlignment(Element.ALIGN_CENTER);
        pdfQR.setSpacingBefore(5);
        pdfQR.setSpacingAfter(10);
        document.add(pdfQR);

        // Thank you footer
        Paragraph footer = new Paragraph("Thank you for using SmartPay!\nContactless & Biometric", footerFont);
        footer.setAlignment(Element.ALIGN_CENTER);
        document.add(footer);

        document.close();
    }

    private static void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(3);
        table.addCell(cell);
    }
}
