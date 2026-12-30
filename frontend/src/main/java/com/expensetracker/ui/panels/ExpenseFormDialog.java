package com.expensetracker.ui.panels;

import com.expensetracker.ui.models.Expense;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class ExpenseFormDialog extends JDialog {

    private final JTextField titleField = new JTextField(20);
    private final JTextField amountField = new JTextField(20);
    private final JComboBox<String> categoryBox;
    private final JTextField dateField = new JTextField(20);
    private final JTextArea descriptionArea = new JTextArea(3, 20);

    private Expense result = null;

    private static final String[] CATEGORIES = {
        "Food", "Transport", "Housing", "Entertainment",
        "Health", "Shopping", "Education", "Utilities", "Other"
    };

    public ExpenseFormDialog(Frame parent, String title, Expense existing) {
        super(parent, title, true);
        categoryBox = new JComboBox<>(CATEGORIES);

        if (existing != null) {
            titleField.setText(existing.getTitle());
            amountField.setText(String.valueOf(existing.getAmount()));
            categoryBox.setSelectedItem(existing.getCategory());
            dateField.setText(existing.getDate());
            descriptionArea.setText(existing.getDescription());
        } else {
            dateField.setText(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE));
        }

        buildUI();
        pack();
        setLocationRelativeTo(parent);
    }

    private void buildUI() {
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(new EmptyBorder(20, 20, 10, 20));

        // Form fields
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        addRow(form, gbc, 0, "Title *", titleField);
        addRow(form, gbc, 1, "Amount ($) *", amountField);
        addRow(form, gbc, 2, "Category *", categoryBox);
        addRow(form, gbc, 3, "Date (yyyy-MM-dd) *", dateField);

        // Description spans full width
        gbc.gridx = 0; gbc.gridy = 4;
        form.add(new JLabel("Description:"), gbc);
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        form.add(new JScrollPane(descriptionArea), gbc);

        content.add(form, BorderLayout.CENTER);

        // Buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveBtn = new JButton("Save");
        JButton cancelBtn = new JButton("Cancel");
        saveBtn.setBackground(new Color(76, 175, 80));
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFocusPainted(false);
        btnPanel.add(cancelBtn);
        btnPanel.add(saveBtn);
        content.add(btnPanel, BorderLayout.SOUTH);

        saveBtn.addActionListener(e -> onSave());
        cancelBtn.addActionListener(e -> dispose());

        setContentPane(content);
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 1;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void onSave() {
        String title = titleField.getText().trim();
        String amountStr = amountField.getText().trim();
        String date = dateField.getText().trim();
        String category = (String) categoryBox.getSelectedItem();

        if (title.isEmpty() || amountStr.isEmpty() || date.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title, Amount, and Date are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter a valid positive amount.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validate date format
        try {
            LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Date must be in format yyyy-MM-dd (e.g. 2024-03-15).", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        result = new Expense(title, amount, category, date, descriptionArea.getText().trim());
        dispose();
    }

    public Expense getResult() {
        return result;
    }
}
