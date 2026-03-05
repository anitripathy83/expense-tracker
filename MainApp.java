package com.expensetracker.ui;

import com.expensetracker.ui.panels.ExpenseListPanel;
import com.expensetracker.ui.panels.SummaryPanel;

import javax.swing.*;
import java.awt.*;

public class MainApp {

    public static void main(String[] args) {
        // Use system look & feel for a native appearance
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // fallback to default
        }

        SwingUtilities.invokeLater(MainApp::createAndShowGUI);
    }

    private static void createAndShowGUI() {
        JFrame frame = new JFrame("💸 Full Stack Expense Tracker");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setMinimumSize(new Dimension(750, 500));
        frame.setLocationRelativeTo(null); // Center on screen

        // Tabbed pane
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        ExpenseListPanel listPanel = new ExpenseListPanel();
        SummaryPanel summaryPanel = new SummaryPanel();

        tabs.addTab("📋 Expenses", listPanel);
        tabs.addTab("📊 Summary", summaryPanel);

        // Refresh summary whenever user switches to it
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 1) {
                summaryPanel.loadSummary();
            }
        });

        frame.setContentPane(tabs);
        frame.setVisible(true);
    }
}
