package org.example.smartpay.ui;

import org.example.smartpay.repository.TransactionRepository;
import org.example.smartpay.repository.UserRepository;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.*;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.Map;

public class DashboardPanel extends JPanel {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    private JLabel totalRevenueLabel;
    private JLabel totalCustomersLabel;
    private JLabel successRateLabel;
    private JLabel todayTxCountLabel;
    private ChartPanel chartPanel;
    private JPanel bodyPanel;

    public DashboardPanel(TransactionRepository transactionRepository, UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;

        setLayout(new BorderLayout(0, 20));
        setBorder(UITheme.pagePadding());
        setBackground(UITheme.BG_PAGE);

        buildHeader();
        buildBody();
        refreshData();

        // Auto-refresh analytics every 10 seconds for real-time dashboard updates
        javax.swing.Timer refreshTimer = new javax.swing.Timer(10000, e -> refreshData());
        refreshTimer.start();
    }

    private void buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("Dashboard Overview");
        title.setFont(UITheme.fontH2());
        title.setForeground(UITheme.TEXT_PRIMARY);
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        JLabel clock = new JLabel(new SimpleDateFormat("EEE, dd MMM yyyy").format(new Date()));
        clock.setFont(UITheme.fontBody());
        clock.setForeground(UITheme.TEXT_SECONDARY);
        right.add(clock);
        right.add(Box.createHorizontalStrut(12));
        JButton refreshBtn = UITheme.outlineButton("Refresh");
        refreshBtn.setPreferredSize(new Dimension(90, 32));
        refreshBtn.addActionListener(e -> refreshData());
        right.add(refreshBtn);
        header.add(right, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
    }

    private void buildBody() {
        bodyPanel = new JPanel();
        bodyPanel.setLayout(new BoxLayout(bodyPanel, BoxLayout.Y_AXIS));
        bodyPanel.setOpaque(false);

        JPanel row = new JPanel(new GridLayout(1, 4, 16, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(0, 110));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        totalRevenueLabel   = new JLabel("Rs. 0.00", SwingConstants.LEFT);
        totalCustomersLabel = new JLabel("0", SwingConstants.LEFT);
        successRateLabel    = new JLabel("100%", SwingConstants.LEFT);
        todayTxCountLabel   = new JLabel("0", SwingConstants.LEFT);

        row.add(kpiCard("Today's Revenue", totalRevenueLabel, UITheme.PRIMARY, UITheme.PRIMARY_LIGHT));
        row.add(kpiCard("Registered Customers", totalCustomersLabel, UITheme.SUCCESS, UITheme.SUCCESS_LIGHT));
        row.add(kpiCard("Success Rate", successRateLabel, UITheme.WARNING, UITheme.WARNING_LIGHT));
        row.add(kpiCard("Today's Transactions", todayTxCountLabel, UITheme.TEXT_SECONDARY, UITheme.BG_PAGE));
        bodyPanel.add(row);
        bodyPanel.add(Box.createVerticalStrut(20));

        JPanel chartCard = new JPanel(new BorderLayout(0, 12));
        chartCard.setBackground(UITheme.BG_CARD);
        chartCard.setBorder(UITheme.cardBorder());
        chartCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));

        JLabel chartTitle = new JLabel("Revenue Trend - Last 10 Days");
        chartTitle.setFont(UITheme.fontH3());
        chartTitle.setForeground(UITheme.TEXT_PRIMARY);
        chartCard.add(chartTitle, BorderLayout.NORTH);

        chartPanel = new ChartPanel();
        chartPanel.setPreferredSize(new Dimension(0, 220));
        chartPanel.setMinimumSize(new Dimension(0, 180));
        chartPanel.setBackground(UITheme.BG_CARD);
        chartCard.add(chartPanel, BorderLayout.CENTER);

        bodyPanel.add(chartCard);
        add(bodyPanel, BorderLayout.CENTER);
    }

    private JPanel kpiCard(String title, JLabel valueLabel, Color accentColor, Color lightColor) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(UITheme.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1),
                new EmptyBorder(20, 20, 20, 20)
        ));

        JLabel topLabel = new JLabel(title.toUpperCase());
        topLabel.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 10));
        topLabel.setForeground(UITheme.TEXT_SECONDARY);
        card.add(topLabel, BorderLayout.NORTH);

        valueLabel.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));
        valueLabel.setForeground(UITheme.TEXT_PRIMARY);
        card.add(valueLabel, BorderLayout.CENTER);

        return card;
    }

    public void refreshData() {
        SwingUtilities.invokeLater(() -> {
            try {
                Map<String, Double> dailyRevenue = transactionRepository.getDailyRevenue();
                String todayStr = new SimpleDateFormat("yyyy-MM-dd").format(new Date());

                double todayVol = dailyRevenue.getOrDefault(todayStr, 0.0);
                totalRevenueLabel.setText(String.format("Rs. %,.2f", todayVol));

                int userCount = userRepository.findAll().size();
                totalCustomersLabel.setText(String.valueOf(userCount));

                List<org.example.smartpay.model.Transaction> allTx = transactionRepository.findAll();
                int total = allTx.size();
                int success = 0;
                int todayTx = 0;
                for (org.example.smartpay.model.Transaction t : allTx) {
                    if ("SUCCESS".equalsIgnoreCase(t.getTransactionStatus())) success++;
                    if (t.getTransactionTime() != null &&
                        t.getTransactionTime().toString().startsWith(todayStr)) todayTx++;
                }
                double rate = total > 0 ? (double) success / total * 100.0 : 100.0;
                successRateLabel.setText(String.format("%.1f%%", rate));
                todayTxCountLabel.setText(String.valueOf(todayTx));

                List<String> sortedKeys = new ArrayList<>(dailyRevenue.keySet());
                Collections.sort(sortedKeys);
                int start = Math.max(0, sortedKeys.size() - 10);
                List<Double> pts = new ArrayList<>();
                List<String> dates = new ArrayList<>();
                for (int i = start; i < sortedKeys.size(); i++) {
                    pts.add(dailyRevenue.get(sortedKeys.get(i)));
                    dates.add(sortedKeys.get(i).substring(5));
                }
                chartPanel.setChartData(pts, dates);

            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    private static class ChartPanel extends JPanel {
        private List<Double> data = new ArrayList<>();
        private List<String> dates = new ArrayList<>();

        ChartPanel() {
            setOpaque(true);
        }

        void setChartData(List<Double> data, List<String> dates) {
            this.data = data;
            this.dates = dates;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int padL = 56, padR = 20, padT = 16, padB = 36;

            if (data == null || data.size() < 2) {
                g2.setFont(UITheme.fontBody());
                g2.setColor(UITheme.TEXT_SECONDARY);
                String msg = "No data available";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                g2.dispose();
                return;
            }

            int cw = w - padL - padR;
            int ch = h - padT - padB;
            double maxVal = data.stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
            if (maxVal == 0) maxVal = 1.0;

            int divs = 4;
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{4, 4}, 0));
            g2.setFont(UITheme.fontSmall());
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i <= divs; i++) {
                int y = padT + i * ch / divs;
                g2.setColor(UITheme.BORDER_COLOR);
                g2.drawLine(padL, y, padL + cw, y);
                double val = maxVal * (divs - i) / divs;
                String lbl = val >= 1000 ? String.format("%.0fk", val / 1000) : String.format("%.0f", val);
                g2.setColor(UITheme.TEXT_SECONDARY);
                g2.drawString(lbl, padL - fm.stringWidth(lbl) - 6, y + fm.getAscent() / 2);
            }

            g2.setStroke(new BasicStroke(1f));
            double xStep = (double) cw / (data.size() - 1);
            List<Point2D.Double> pts = new ArrayList<>();
            for (int i = 0; i < data.size(); i++) {
                double x = padL + i * xStep;
                double y = padT + ch * (1.0 - data.get(i) / maxVal);
                pts.add(new Point2D.Double(x, y));
            }

            Path2D.Double area = new Path2D.Double();
            area.moveTo(pts.get(0).x, padT + ch);
            for (Point2D.Double p : pts) area.lineTo(p.x, p.y);
            area.lineTo(pts.get(pts.size() - 1).x, padT + ch);
            area.closePath();
            g2.setPaint(new GradientPaint(0, padT, new Color(UITheme.PRIMARY.getRed(), UITheme.PRIMARY.getGreen(), UITheme.PRIMARY.getBlue(), 60), 0, padT + ch, new Color(UITheme.PRIMARY.getRed(), UITheme.PRIMARY.getGreen(), UITheme.PRIMARY.getBlue(), 5)));
            g2.fill(area);

            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(UITheme.PRIMARY);
            Path2D.Double line = new Path2D.Double();
            line.moveTo(pts.get(0).x, pts.get(0).y);
            for (int i = 1; i < pts.size(); i++) {
                Point2D.Double prev = pts.get(i - 1);
                Point2D.Double curr = pts.get(i);
                double cx = (prev.x + curr.x) / 2;
                line.curveTo(cx, prev.y, cx, curr.y, curr.x, curr.y);
            }
            g2.draw(line);

            g2.setFont(UITheme.fontSmall());
            fm = g2.getFontMetrics();
            int minLabelGap = fm.stringWidth("00-00") + 8;
            int labelStep = 1;
            if (pts.size() > 1 && cw / (pts.size() - 1) < minLabelGap) {
                labelStep = (int) Math.ceil((double) minLabelGap / (cw / (pts.size() - 1)));
            }
            for (int i = 0; i < pts.size(); i++) {
                Point2D.Double p = pts.get(i);
                g2.setColor(Color.WHITE);
                g2.fillOval((int) p.x - 5, (int) p.y - 5, 10, 10);
                g2.setColor(UITheme.PRIMARY);
                g2.fillOval((int) p.x - 3, (int) p.y - 3, 6, 6);
                boolean showLabel = i == 0 || i == pts.size() - 1 || i % labelStep == 0;
                if (showLabel && i < dates.size()) {
                    String lbl = dates.get(i);
                    int lx = (int) p.x - fm.stringWidth(lbl) / 2;
                    lx = Math.max(padL, Math.min(lx, w - padR - fm.stringWidth(lbl)));
                    g2.setColor(UITheme.TEXT_SECONDARY);
                    g2.drawString(lbl, lx, h - 6);
                }
            }
            g2.dispose();
        }
    }
}
