package org.example.smartpay.ui;

import org.example.smartpay.service.ReportingService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;

public class ReportingPanel extends JPanel {

    private final ReportingService reportingService;

    public ReportingPanel(ReportingService reportingService) {
        this.reportingService = reportingService;

        setLayout(new BorderLayout(0, 24));
        setBorder(UITheme.pagePadding());
        setBackground(UITheme.BG_PAGE);

        buildHeader();
        buildContent();
    }

    private void buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("Reports & Analytics");
        title.setFont(UITheme.fontH2());
        title.setForeground(UITheme.TEXT_PRIMARY);

        JLabel sub = new JLabel("Export transaction and merchant data for analysis");
        sub.setFont(UITheme.fontBody());
        sub.setForeground(UITheme.TEXT_SECONDARY);
        sub.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.setOpaque(false);
        left.add(title, BorderLayout.NORTH);
        left.add(sub, BorderLayout.CENTER);
        header.add(left, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);
    }

    private void buildContent() {
        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);

        grid.add(reportCard(
                "Daily Transactions",
                "A full breakdown of every transaction processed each day, grouped by date.",
                "Export PDF", "Export Excel",
                () -> export("pdf", "Daily_Transactions_Report", "daily"),
                () -> export("xlsx", "Daily_Transactions_Report", "daily")
        ));

        grid.add(reportCard(
                "Merchant Volume Summary",
                "Aggregated payment volumes, counts and success rates per merchant partner.",
                "Export PDF", "Export Excel",
                () -> export("pdf", "Merchant_Summary_Report", "merchant"),
                () -> export("xlsx", "Merchant_Summary_Report", "merchant")
        ));

        grid.add(reportCard(
                "Revenue Analytics",
                "Day-over-day revenue trends with comparisons to previous periods.",
                "Export PDF", "Export Excel",
                () -> export("pdf", "Revenue_Analytics_Report", "daily"),
                () -> export("xlsx", "Revenue_Analytics_Report", "daily")
        ));

        grid.add(reportCard(
                "Customer Activity",
                "Registered customers, wallet balances, and transaction frequencies.",
                "Export PDF", "Export Excel",
                () -> export("pdf", "Customer_Activity_Report", "merchant"),
                () -> export("xlsx", "Customer_Activity_Report", "merchant")
        ));

        add(grid, BorderLayout.CENTER);
    }

    private JPanel reportCard(String title, String description,
                              String btn1Label, String btn2Label,
                              Runnable onBtn1, Runnable onBtn2) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(UITheme.BG_CARD);
        card.setBorder(UITheme.cardBorder());

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 2));
        titleStack.setOpaque(false);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UITheme.fontH3());
        titleLabel.setForeground(UITheme.TEXT_PRIMARY);

        JLabel descLabel = new JLabel(
                "<html><body style='width:200px;color:#64748b;font-size:11px'>" + description + "</body></html>");
        descLabel.setFont(UITheme.fontSmall());

        titleStack.add(titleLabel);
        titleStack.add(descLabel);
        topRow.add(titleStack, BorderLayout.CENTER);
        card.add(topRow, BorderLayout.NORTH);

        JSeparator sep = new JSeparator();
        sep.setForeground(UITheme.BORDER_COLOR);
        card.add(sep, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new GridLayout(1, 2, 8, 0));
        btnRow.setOpaque(false);

        JButton pdfBtn = UITheme.primaryButton(btn1Label);
        pdfBtn.addActionListener(e -> onBtn1.run());

        JButton xlsBtn = UITheme.outlineButton(btn2Label);
        xlsBtn.addActionListener(e -> onBtn2.run());

        btnRow.add(pdfBtn);
        btnRow.add(xlsBtn);
        card.add(btnRow, BorderLayout.SOUTH);

        return card;
    }

    private void export(String format, String defaultName, String type) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Report");
        String ext = format.equals("pdf") ? "pdf" : "xlsx";
        fc.setFileFilter(new FileNameExtensionFilter(
                format.equals("pdf") ? "PDF Document" : "Excel Spreadsheet", ext));
        fc.setSelectedFile(new File(defaultName + "." + ext));

        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = fc.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith("." + ext)) {
            file = new File(file.getParentFile(), file.getName() + "." + ext);
        }

        final File target = file;
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (type.equals("daily")) {
                    if (format.equals("pdf")) reportingService.exportDailyTransactionsToPDF(target);
                    else                      reportingService.exportDailyTransactionsToExcel(target);
                } else {
                    if (format.equals("pdf")) reportingService.exportMerchantSummaryToPDF(target);
                    else                      reportingService.exportMerchantSummaryToExcel(target);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(ReportingPanel.this,
                            "Report saved to:\n" + target.getAbsolutePath(),
                            "Export Successful", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(ReportingPanel.this,
                            "Export failed: " + ex.getMessage(),
                            "Export Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }
}
