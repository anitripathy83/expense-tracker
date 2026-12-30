package com.expensetracker.ui.panels;

import com.expensetracker.ui.models.Expense;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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

    private static final int MAX_TEXT_LENGTH = 255; // same limit as the backend

    public ExpenseFormDialog(Frame parent, String title, Expense existing) {
        super(parent, title, true);
        categoryBox = new JComboBox<>(categoriesFor(existing).toArray(new String[0]));

        if (existing != null) {
            titleField.setText(existing.getTitle());
            amountField.setText(existing.getAmount().toPlainString());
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

        String description = descriptionArea.getText().trim();
        if (title.length() > MAX_TEXT_LENGTH || description.length() > MAX_TEXT_LENGTH) {
            JOptionPane.showMessageDialog(this, "Title and Description can each be at most " + MAX_TEXT_LENGTH + " characters.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal amount = parseAmount(amountStr);
        if (amount == null) {
            JOptionPane.showMessageDialog(this, "Please enter a positive amount with at most 2 decimals and no thousands separators (e.g. 1250.50).", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validate date format
        try {
            LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Date must be in format yyyy-MM-dd (e.g. 2024-03-15).", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        result = new Expense(title, amount, category, date, description);
        dispose();
    }

    public Expense getResult() {
        return result;
    }

    /** The standard categories, plus the expense's own one if it isn't among them. */
    static List<String> categoriesFor(Expense existing) {
        List<String> categories = new ArrayList<>(Arrays.asList(CATEGORIES));
        if (existing != null && existing.getCategory() != null && !categories.contains(existing.getCategory())) {
            categories.add(existing.getCategory());
        }
        return categories;
    }

    /**
     * Parses "12", "12.5" or "12,50". Returns null if the text is not a positive amount.
     * "1,250" is refused rather than guessed at: it could mean 1250 or 1.25.
     */
    static BigDecimal parseAmount(String text) {
        if (!text.matches("[0-9]{1,10}([.,][0-9]{1,2})?")) return null;
        BigDecimal amount = new BigDecimal(text.replace(',', '.'));
        return amount.signum() > 0 ? amount : null;
    }
}
