package org.example.smartpay.service;

import org.example.smartpay.repository.TransactionRepository;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.awt.Color;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class ReportingService {
    private final TransactionRepository transactionRepository;

    public ReportingService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    // Export Daily Transactions Report to PDF
    public void exportDailyTransactionsToPDF(File file) throws Exception {
        List<Map<String, Object>> data = transactionRepository.getDailyTransactionReport();

        Document document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, new FileOutputStream(file));
        document.open();

        // Title
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.DARK_GRAY);
        Paragraph title = new Paragraph("SmartPay - Daily Transaction Report", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(20);
        document.add(title);

        // Date generated
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY);
        Paragraph generatedAt = new Paragraph("Generated on: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()), subFont);
        generatedAt.setAlignment(Element.ALIGN_RIGHT);
        generatedAt.setSpacingAfter(20);
        document.add(generatedAt);

        // Create table
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setSpacingBefore(10f);
        table.setSpacingAfter(10f);

        // Header cells
        Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
        String[] headers = {"Date", "Total Transactions", "Successful Vol (INR)", "Failed Vol (INR)"};
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headFont));
            cell.setBackgroundColor(new Color(41, 128, 185)); // Sleek Blue
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(6);
            table.addCell(cell);
        }

        // Data rows
        Font dataFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
        for (Map<String, Object> row : data) {
            table.addCell(new PdfPCell(new Phrase(String.valueOf(row.get("date")), dataFont)));
            table.addCell(new PdfPCell(new Phrase(String.valueOf(row.get("count")), dataFont)));
            table.addCell(new PdfPCell(new Phrase(String.format("%.2f", (Double) row.get("success_amount")), dataFont)));
            table.addCell(new PdfPCell(new Phrase(String.format("%.2f", (Double) row.get("failed_amount")), dataFont)));
        }

        document.add(table);
        document.close();
    }

    // Export Daily Transactions Report to Excel
    public void exportDailyTransactionsToExcel(File file) throws IOException, SQLException {
        List<Map<String, Object>> data = transactionRepository.getDailyTransactionReport();

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(file)) {
            Sheet sheet = workbook.createSheet("Daily Transactions");

            // Header Style
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);
            headerCellStyle.setFillForegroundColor(IndexedColors.CORNFLOWER_BLUE.getIndex());
            headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerCellStyle.setAlignment(HorizontalAlignment.CENTER);

            // Create headers
            Row headerRow = sheet.createRow(0);
            String[] headers = {"Date", "Total Transactions", "Successful Vol (INR)", "Failed Vol (INR)"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerCellStyle);
            }

            // Create Data Rows
            int rowNum = 1;
            for (Map<String, Object> rowData : data) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(String.valueOf(rowData.get("date")));
                row.createCell(1).setCellValue((Integer) rowData.get("count"));
                row.createCell(2).setCellValue((Double) rowData.get("success_amount"));
                row.createCell(3).setCellValue((Double) rowData.get("failed_amount"));
            }

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(fileOut);
        }
    }

    // Export Merchant Summary Report to PDF
    public void exportMerchantSummaryToPDF(File file) throws Exception {
        List<Map<String, Object>> data = transactionRepository.getMerchantSummary();

        Document document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, new FileOutputStream(file));
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.DARK_GRAY);
        Paragraph title = new Paragraph("SmartPay - Merchant Volume Summary", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(20);
        document.add(title);

        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY);
        Paragraph generatedAt = new Paragraph("Generated on: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()), subFont);
        generatedAt.setAlignment(Element.ALIGN_RIGHT);
        generatedAt.setSpacingAfter(20);
        document.add(generatedAt);

        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(100);
        table.setSpacingBefore(10f);

        Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
        String[] headers = {"Merchant Name", "Transaction Count", "Total Volume (INR)"};
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headFont));
            cell.setBackgroundColor(new Color(39, 174, 96)); // Greenish theme
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(6);
            table.addCell(cell);
        }

        Font dataFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
        for (Map<String, Object> row : data) {
            table.addCell(new PdfPCell(new Phrase(String.valueOf(row.get("merchant_name")), dataFont)));
            table.addCell(new PdfPCell(new Phrase(String.valueOf(row.get("tx_count")), dataFont)));
            table.addCell(new PdfPCell(new Phrase(String.format("%.2f", (Double) row.get("total_amount")), dataFont)));
        }

        document.add(table);
        document.close();
    }

    // Export Merchant Summary Report to Excel
    public void exportMerchantSummaryToExcel(File file) throws IOException, SQLException {
        List<Map<String, Object>> data = transactionRepository.getMerchantSummary();

        try (Workbook workbook = new XSSFWorkbook();
             FileOutputStream fileOut = new FileOutputStream(file)) {
            Sheet sheet = workbook.createSheet("Merchant Summary");

            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);
            headerCellStyle.setFillForegroundColor(IndexedColors.GREEN.getIndex());
            headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerCellStyle.setAlignment(HorizontalAlignment.CENTER);

            Row headerRow = sheet.createRow(0);
            String[] headers = {"Merchant Name", "Transaction Count", "Total Volume (INR)"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerCellStyle);
            }

            int rowNum = 1;
            for (Map<String, Object> rowData : data) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(String.valueOf(rowData.get("merchant_name")));
                row.createCell(1).setCellValue((Integer) rowData.get("tx_count"));
                row.createCell(2).setCellValue((Double) rowData.get("total_amount"));
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(fileOut);
        }
    }
}
