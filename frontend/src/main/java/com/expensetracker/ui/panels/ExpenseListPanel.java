package com.expensetracker.ui.panels;

import com.expensetracker.ui.models.Expense;
import com.expensetracker.ui.utils.ApiClient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ExpenseListPanel extends JPanel {

    private final JTable table;
    private final DefaultTableModel tableModel;
    private final JLabel totalLabel;

    private static final String[] COLUMNS = {"ID", "Title", "Category", "Amount ($)", "Date", "Description"};

    public ExpenseListPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setBackground(new Color(245, 245, 250));

        // ── Top toolbar ───────────────────────────────────────────────────────
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(new Color(245, 245, 250));

        JLabel heading = new JLabel("💸 Expense Tracker");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 22));
        heading.setForeground(new Color(50, 50, 80));
        toolbar.add(heading, BorderLayout.WEST);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setBackground(new Color(245, 245, 250));

        JButton addBtn    = makeButton("+ Add",    new Color(76, 175, 80));
        JButton editBtn   = makeButton("✏ Edit",   new Color(33, 150, 243));
        JButton deleteBtn = makeButton("🗑 Delete", new Color(244, 67, 54));
        JButton refreshBtn = makeButton("↻ Refresh", new Color(120, 120, 120));

        btnPanel.add(addBtn);
        btnPanel.add(editBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(refreshBtn);
        toolbar.add(btnPanel, BorderLayout.EAST);

        add(toolbar, BorderLayout.NORTH);

        // ── Table ─────────────────────────────────────────────────────────────
        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(tableModel);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(28);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getTableHeader().setBackground(new Color(63, 81, 181));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setSelectionBackground(new Color(197, 202, 233));
        table.setGridColor(new Color(220, 220, 230));
        table.setShowGrid(true);

        // Hide ID column (we still use it internally)
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 210)));
        add(scrollPane, BorderLayout.CENTER);

        // ── Footer / total ────────────────────────────────────────────────────
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(235, 235, 245));
        footer.setBorder(new EmptyBorder(8, 10, 8, 10));
        totalLabel = new JLabel("Total: $0.00");
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        totalLabel.setForeground(new Color(50, 50, 80));
        footer.add(totalLabel, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        // ── Button actions ────────────────────────────────────────────────────
        addBtn.addActionListener(e -> onAdd());
        editBtn.addActionListener(e -> onEdit());
        deleteBtn.addActionListener(e -> onDelete());
        refreshBtn.addActionListener(e -> loadExpenses());

        // Initial load
        loadExpenses();
    }

    // ── Load data from API ─────────────────────────────────────────────────────
    public void loadExpenses() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            List<Expense> expenses;
            double total;
            String error;

            @Override
            protected Void doInBackground() {
                try {
                    expenses = ApiClient.getAllExpenses();
                    total = ApiClient.getTotalExpenses();
                } catch (Exception ex) {
                    error = ex.getMessage();
                }
                return null;
            }

            @Override
            protected void done() {
                if (error != null) {
                    JOptionPane.showMessageDialog(ExpenseListPanel.this,
                            "Could not connect to backend.\nMake sure Spring Boot is running on port 8080.\n\nError: " + error,
                            "Connection Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                tableModel.setRowCount(0);
                for (Expense e : expenses) {
                    tableModel.addRow(new Object[]{
                            e.getId(),
                            e.getTitle(),
                            e.getCategory(),
                            String.format("%.2f", e.getAmount()),
                            e.getDate(),
                            e.getDescription()
                    });
                }
                totalLabel.setText(String.format("Total: $%.2f", total));
            }
        };
        worker.execute();
    }

    private void onAdd() {
        ExpenseFormDialog dialog = new ExpenseFormDialog(
                (Frame) SwingUtilities.getWindowAncestor(this), "Add Expense", null);
        dialog.setVisible(true);
        Expense result = dialog.getResult();
        if (result == null) return;

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            String error;
            @Override protected Void doInBackground() {
                try { ApiClient.createExpense(result); }
                catch (Exception ex) { error = ex.getMessage(); }
                return null;
            }
            @Override protected void done() {
                if (error != null) showError("Failed to add expense: " + error);
                else loadExpenses();
            }
        };
        worker.execute();
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Please select an expense to edit."); return; }

        Long id = (Long) tableModel.getValueAt(row, 0);
        Expense existing = buildExpenseFromRow(row);

        ExpenseFormDialog dialog = new ExpenseFormDialog(
                (Frame) SwingUtilities.getWindowAncestor(this), "Edit Expense", existing);
        dialog.setVisible(true);
        Expense result = dialog.getResult();
        if (result == null) return;

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            String error;
            @Override protected Void doInBackground() {
                try { ApiClient.updateExpense(id, result); }
                catch (Exception ex) { error = ex.getMessage(); }
                return null;
            }
            @Override protected void done() {
                if (error != null) showError("Failed to update expense: " + error);
                else loadExpenses();
            }
        };
        worker.execute();
    }

    private void onDelete() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Please select an expense to delete."); return; }

        Long id = (Long) tableModel.getValueAt(row, 0);
        String title = (String) tableModel.getValueAt(row, 1);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete expense \"" + title + "\"?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            String error;
            @Override protected Void doInBackground() {
                try { ApiClient.deleteExpense(id); }
                catch (Exception ex) { error = ex.getMessage(); }
                return null;
            }
            @Override protected void done() {
                if (error != null) showError("Failed to delete expense: " + error);
                else loadExpenses();
            }
        };
        worker.execute();
    }

    private Expense buildExpenseFromRow(int row) {
        Expense e = new Expense();
        e.setId((Long) tableModel.getValueAt(row, 0));
        e.setTitle((String) tableModel.getValueAt(row, 1));
        e.setCategory((String) tableModel.getValueAt(row, 2));
        e.setAmount(Double.parseDouble((String) tableModel.getValueAt(row, 3)));
        e.setDate((String) tableModel.getValueAt(row, 4));
        e.setDescription((String) tableModel.getValueAt(row, 5));
        return e;
    }

    private JButton makeButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
