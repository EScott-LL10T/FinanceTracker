package com.financetracker;

import com.financetracker.errors.IllegalSQLMethodException;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignD;
import org.kordamp.ikonli.swing.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Displays the user's transaction history in a paginated table, allowing deletion of
 * individual transactions and showing Previous/Next navigation when history spans multiple pages.
 */
public class TransactionHistoryPanel extends JPanel {
    private static final Logger log = LoggerFactory.getLogger(TransactionHistoryPanel.class);

    static final int PAGE_SIZE = 10;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String[] COLUMNS = {"Date", "Category", "Type", "Description", "Amount"};

    private final JFrame frame;
    private Profile profile;
    private List<Transaction> transactions = new ArrayList<>();
    private int currentPage;

    private JLabel subtitleLabel;
    private JPanel centerContainer;
    private JTable table;
    private DefaultTableModel tableModel;
    private JPanel paginationPanel;
    private JButton prevButton;
    private JButton nextButton;
    private JButton deleteButton;
    private JLabel pageLabel;

    public TransactionHistoryPanel(JFrame frame) {
        this(frame, 0);
    }

    private TransactionHistoryPanel(JFrame frame, int initialPage) {
        this.frame = frame;
        this.currentPage = Math.max(0, initialPage);

        try {
            this.profile = DatabaseHelper.getProfile();
            if (profile == null) {
                return;
            }
            this.transactions = DatabaseHelper.getTransactions(profile.getId());
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to load transaction history", e);
            return;
        }

        int totalPages = getTotalPages();
        if (this.currentPage >= totalPages) {
            this.currentPage = Math.max(0, totalPages - 1);
        }

        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 24, 30));

        add(createHeader(), BorderLayout.NORTH);

        centerContainer = new JPanel(new BorderLayout());
        add(centerContainer, BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);

        rebuildCenterContent();
        renderPage();
    }

    private JPanel createHeader() {
        JButton themeToggle = ThemeManager.createToggleButton(() -> {
            frame.setContentPane(new TransactionHistoryPanel(frame, currentPage));
            frame.revalidate();
            frame.repaint();
        });

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.add(themeToggle);

        JLabel title = new JLabel("Transaction History - " + profile.getName(), SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 28));

        subtitleLabel = new JLabel("", SwingConstants.CENTER);
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 4));
        titles.add(title);
        titles.add(subtitleLabel);

        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.add(topBar, BorderLayout.NORTH);
        header.add(titles, BorderLayout.CENTER);
        return header;
    }

    private void rebuildCenterContent() {
        centerContainer.removeAll();
        if (transactions.isEmpty()) {
            table = null;
            tableModel = null;
            JLabel emptyLabel = new JLabel("No transactions recorded yet.", SwingConstants.CENTER);
            emptyLabel.setFont(new Font("Arial", Font.PLAIN, 16));
            centerContainer.add(emptyLabel, BorderLayout.CENTER);
            return;
        }

        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.setRowHeight(34);
        table.setShowHorizontalLines(true);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && deleteButton != null) {
                deleteButton.setEnabled(table.getSelectedRow() >= 0);
            }
        });

        // Column widths proportional to content
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(85);
        table.getColumnModel().getColumn(3).setPreferredWidth(280);
        table.getColumnModel().getColumn(4).setPreferredWidth(115);

        // Right-aligned, color-coded amount renderer
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setFont(tbl.getFont().deriveFont(Font.BOLD));
                if (!isSelected && value != null) {
                    String text = value.toString();
                    if (text.startsWith("+")) {
                        setForeground(ThemeManager.isDark() ? new Color(129, 199, 132) : new Color(46, 125, 50));
                    } else {
                        setForeground(ThemeManager.dangerColor());
                    }
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(ThemeManager.borderColor()));
        centerContainer.add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel createFooter() {
        Font buttonFont = new Font("Arial", Font.PLAIN, 15);

        prevButton = new JButton("Previous", FontIcon.of(MaterialDesignC.CHEVRON_LEFT, 18, ThemeManager.iconColor()));
        prevButton.setFont(buttonFont);
        prevButton.setIconTextGap(6);
        prevButton.addActionListener(e -> {
            if (currentPage > 0) {
                currentPage--;
                renderPage();
            }
        });

        nextButton = new JButton("Next", FontIcon.of(MaterialDesignC.CHEVRON_RIGHT, 18, ThemeManager.iconColor()));
        nextButton.setFont(buttonFont);
        nextButton.setHorizontalTextPosition(SwingConstants.LEADING);
        nextButton.setIconTextGap(6);
        nextButton.addActionListener(e -> {
            if (currentPage < getTotalPages() - 1) {
                currentPage++;
                renderPage();
            }
        });

        pageLabel = new JLabel("", SwingConstants.CENTER);
        pageLabel.setFont(buttonFont);

        // Fixed side columns keep "Page X of Y" centered even when Prev or Next is hidden
        paginationPanel = new JPanel(new MigLayout("fillx, insets 0", "[130!, left][grow, center][130!, right]"));
        paginationPanel.add(prevButton, "w 125!, h 36!");
        paginationPanel.add(pageLabel);
        paginationPanel.add(nextButton, "w 125!, h 36!");

        JButton backButton = new JButton("Back to Dashboard",
                FontIcon.of(MaterialDesignA.ARROW_LEFT, 18, ThemeManager.accentColor()));
        backButton.setFont(new Font("Arial", Font.PLAIN, 16));
        backButton.setIconTextGap(8);
        backButton.setPreferredSize(new Dimension(210, 40));
        backButton.addActionListener(e -> {
            frame.setContentPane(new MainPanel(frame));
            frame.revalidate();
            frame.repaint();
        });

        deleteButton = new JButton("Delete Selected",
                FontIcon.of(MaterialDesignD.DELETE_OUTLINE, 18, ThemeManager.dangerColor()));
        deleteButton.setFont(new Font("Arial", Font.PLAIN, 16));
        deleteButton.setIconTextGap(8);
        deleteButton.setPreferredSize(new Dimension(190, 40));
        deleteButton.setEnabled(false);
        deleteButton.addActionListener(e -> deleteSelectedTransaction());

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        actionPanel.add(backButton);
        actionPanel.add(deleteButton);

        JPanel footer = new JPanel(new MigLayout("wrap 1, fillx, hidemode 3, insets 0, gap 0 12", "[grow, fill]"));
        footer.add(paginationPanel);
        footer.add(actionPanel);
        return footer;
    }

    private void deleteSelectedTransaction() {
        if (table == null) {
            return;
        }
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            return;
        }
        int index = currentPage * PAGE_SIZE + selectedRow;
        if (index >= transactions.size()) {
            return;
        }

        Transaction selected = transactions.get(index);
        boolean isDebtPayment = "Debt Payment".equals(selected.getCategory());
        String message = String.format("Delete %s transaction of %s from %s?",
                selected.getCategory(),
                Money.format(selected.getAmount()),
                selected.getTimeOfTransaction().format(DATE_FORMAT));
        if (isDebtPayment) {
            message += "\nThis will restore " + Money.format(selected.getAmount()) + " to your remaining debt.";
        }

        int choice = JOptionPane.showConfirmDialog(
                frame,
                message,
                "Confirm Delete Transaction",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            DatabaseHelper.deleteTransaction(selected.getId());
            if (isDebtPayment) {
                DatabaseHelper.adjustProfileDebt(profile.getId(), selected.getAmount());
            }
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to delete transaction id={}", selected.getId(), e);
            return;
        }

        transactions.remove(index);
        if (transactions.isEmpty()) {
            rebuildCenterContent();
        } else if (currentPage >= getTotalPages()) {
            currentPage = getTotalPages() - 1;
        }
        renderPage();
    }

    private void renderPage() {
        int total = transactions.size();
        if (deleteButton != null) {
            deleteButton.setEnabled(false);
        }

        if (total == 0) {
            subtitleLabel.setText("0 transactions");
            paginationPanel.setVisible(false);
            revalidate();
            repaint();
            return;
        }

        int totalPages = getTotalPages();
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, total);

        tableModel.setRowCount(0);
        for (int i = start; i < end; i++) {
            Transaction t = transactions.get(i);
            boolean isIncome = t.getTransactionType() == TransactionType.INCOME;
            String typeText = isIncome ? "Income" : "Expense";
            String amountText = (isIncome ? "+" : "-") + Money.format(t.getAmount());

            tableModel.addRow(new Object[]{
                    t.getTimeOfTransaction().format(DATE_FORMAT),
                    t.getCategory(),
                    typeText,
                    t.getDescription(),
                    amountText
            });
        }

        subtitleLabel.setText(String.format("Showing %d–%d of %d transactions", start + 1, end, total));

        boolean paginated = total > PAGE_SIZE;
        paginationPanel.setVisible(paginated);
        if (paginated) {
            prevButton.setVisible(currentPage > 0);
            nextButton.setVisible(currentPage < totalPages - 1);
            pageLabel.setText("Page " + (currentPage + 1) + " of " + totalPages);
        }

        revalidate();
        repaint();
    }

    private int getTotalPages() {
        if (transactions.isEmpty()) {
            return 1;
        }
        return (transactions.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }
}
