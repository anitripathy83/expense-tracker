package com.expensetracker.ui.panels;

import com.expensetracker.ui.models.Expense;
import com.expensetracker.ui.utils.ApiClient;
import com.expensetracker.ui.utils.ApiException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

public class ExpenseListPanel extends JPanel {

    private final JTable table;
    private final DefaultTableModel tableModel;
    private final JLabel totalLabel;

    /** The expenses shown in the table, in table model order. */
    private List<Expense> expenses = List.of();

    private static final String[] COLUMNS = {"Title", "Category", "Amount ($)", "Date", "Description"};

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
            List<Expense> loaded;
            BigDecimal total;
            Exception error;

            @Override
            protected Void doInBackground() {
                try {
                    loaded = ApiClient.getAllExpenses();
                    total = ApiClient.getTotalExpenses();
                } catch (Exception ex) {
                    error = ex;
                }
                return null;
            }

            @Override
            protected void done() {
                if (error != null) {
                    showError("Could not load expenses.\n" + describe(error));
                    return;
                }
                expenses = loaded;
                tableModel.setRowCount(0);
                for (Expense e : expenses) {
                    tableModel.addRow(new Object[]{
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
        openAddForm(null);
    }

    private void onEdit() {
        Expense selected = selectedExpense();
        if (selected == null) { JOptionPane.showMessageDialog(this, "Please select an expense to edit."); return; }
        openEditForm(selected.getId(), selected);
    }

    private void onDelete() {
        Expense selected = selectedExpense();
        if (selected == null) { JOptionPane.showMessageDialog(this, "Please select an expense to delete."); return; }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete expense \"" + selected.getTitle() + "\"?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        send(() -> ApiClient.deleteExpense(selected.getId()), "Could not delete the expense.", () -> {});
    }

    private void openAddForm(Expense prefill) {
        Expense entered = showForm("Add Expense", prefill);
        if (entered == null) return;
        send(() -> ApiClient.createExpense(entered), "Could not add the expense.", () -> openAddForm(entered));
    }

    private void openEditForm(Long id, Expense prefill) {
        Expense entered = showForm("Edit Expense", prefill);
        if (entered == null) return;
        send(() -> ApiClient.updateExpense(id, entered), "Could not update the expense.", () -> openEditForm(id, entered));
    }

    /** Shows the form and returns what the user entered, or null if they cancelled. */
    private Expense showForm(String title, Expense prefill) {
        ExpenseFormDialog dialog = new ExpenseFormDialog(
                (Frame) SwingUtilities.getWindowAncestor(this), title, prefill);
        dialog.setVisible(true);
        return dialog.getResult();
    }

    private interface ApiCall {
        void run() throws IOException;
    }

    /**
     * Runs a change against the API in the background, then reloads the table.
     * If it fails, shows why and calls retry, so what the user typed isn't lost.
     */
    private void send(ApiCall call, String failureMessage, Runnable retry) {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            Exception error;

            @Override protected Void doInBackground() {
                try { call.run(); }
                catch (Exception ex) { error = ex; }
                return null;
            }

            @Override protected void done() {
                if (error == null) {
                    loadExpenses();
                    return;
                }
                showError(failureMessage + "\n" + describe(error));
                if (error instanceof ApiException api && api.isNotFound()) {
                    loadExpenses(); // it was already deleted, so the table is out of date
                } else {
                    retry.run();
                }
            }
        };
        worker.execute();
    }

    private Expense selectedExpense() {
        int row = table.getSelectedRow();
        return row < 0 ? null : expenses.get(table.convertRowIndexToModel(row));
    }

    private static String describe(Exception error) {
        if (error instanceof ApiException) return error.getMessage();
        if (error instanceof IOException) {
            return "Could not reach the backend. Make sure it is running on port 8080.\n\nError: " + error.getMessage();
        }
        return "Unexpected error: " + error;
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
