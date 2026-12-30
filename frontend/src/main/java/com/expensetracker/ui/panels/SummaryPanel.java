package com.expensetracker.ui.panels;

import com.expensetracker.ui.utils.ApiClient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.util.Map;

public class SummaryPanel extends JPanel {

    private final JPanel cardsContainer;
    private final JLabel totalLabel;

    // Category colors
    private static final Color[] COLORS = {
        new Color(76, 175, 80),   new Color(33, 150, 243),
        new Color(255, 152, 0),   new Color(156, 39, 176),
        new Color(244, 67, 54),   new Color(0, 188, 212),
        new Color(121, 85, 72),   new Color(96, 125, 139),
        new Color(63, 81, 181)
    };

    public SummaryPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(15, 15, 15, 15));
        setBackground(new Color(245, 245, 250));

        JLabel heading = new JLabel("📊 Spending Summary by Category");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(new Color(50, 50, 80));
        add(heading, BorderLayout.NORTH);

        cardsContainer = new JPanel(new GridLayout(0, 3, 12, 12));
        cardsContainer.setBackground(new Color(245, 245, 250));

        JScrollPane scroll = new JScrollPane(cardsContainer);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setBackground(new Color(245, 245, 250));
        add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(235, 235, 245));
        footer.setBorder(new EmptyBorder(8, 10, 8, 10));

        JButton refreshBtn = new JButton("↻ Refresh");
        refreshBtn.setBackground(new Color(120, 120, 120));
        refreshBtn.setForeground(Color.WHITE);
        refreshBtn.setFocusPainted(false);
        refreshBtn.addActionListener(e -> loadSummary());
        footer.add(refreshBtn, BorderLayout.WEST);

        totalLabel = new JLabel("Grand Total: $0.00");
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        totalLabel.setForeground(new Color(50, 50, 80));
        footer.add(totalLabel, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        loadSummary();
    }

    public void loadSummary() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            Map<String, BigDecimal> data;
            BigDecimal total;
            Exception error;

            @Override
            protected Void doInBackground() {
                try {
                    data = ApiClient.getTotalByCategory();
                    total = ApiClient.getTotalExpenses();
                } catch (Exception ex) {
                    error = ex;
                }
                return null;
            }

            @Override
            protected void done() {
                if (error != null) {
                    // No popup: the Expenses tab already shows one at startup
                    totalLabel.setText("Could not load the summary. Is the backend running?");
                    return;
                }
                cardsContainer.removeAll();
                int colorIdx = 0;
                for (Map.Entry<String, BigDecimal> entry : data.entrySet()) {
                    Color c = COLORS[colorIdx % COLORS.length];
                    cardsContainer.add(makeCategoryCard(entry.getKey(), entry.getValue(), total, c));
                    colorIdx++;
                }
                totalLabel.setText(String.format("Grand Total: $%.2f", total));
                cardsContainer.revalidate();
                cardsContainer.repaint();
            }
        };
        worker.execute();
    }

    private JPanel makeCategoryCard(String category, BigDecimal amount, BigDecimal total, Color color) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(color);
                g2.fillRoundRect(0, 0, getWidth(), 8, 8, 8);
                g2.fillRect(0, 0, getWidth(), 4);
                g2.dispose();
            }
        };
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        JLabel catLabel = new JLabel(category);
        catLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        catLabel.setForeground(color);
        catLabel.setAlignmentX(CENTER_ALIGNMENT);

        JLabel amountLabel = new JLabel(String.format("$%.2f", amount));
        amountLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        amountLabel.setForeground(new Color(40, 40, 60));
        amountLabel.setAlignmentX(CENTER_ALIGNMENT);

        double pct = total.signum() > 0 ? amount.doubleValue() / total.doubleValue() * 100 : 0;
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue((int) pct);
        bar.setForeground(color);
        bar.setBackground(new Color(230, 230, 240));
        bar.setStringPainted(true);
        bar.setString(String.format("%.1f%%", pct));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 14));

        card.add(catLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(amountLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(bar);

        return card;
    }
}
