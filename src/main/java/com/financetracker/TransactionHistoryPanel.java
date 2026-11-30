package com.financetracker;

import com.financetracker.errors.IllegalSQLMethodException;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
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
 * Displays the user's transaction history in a paginated table, showing Previous/Next
 * navigation buttons whenever there are transactions before or after the current page.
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
    private DefaultTableModel tableModel;
    private JPanel paginationPanel;
    private JButton prevButton;
    private JButton nextButton;
    private JLabel pageLabel;

    public TransactionHistoryPanel(JFrame frame, MainPanel mainPanel) {
        this(frame, mainPanel, 0);
    }

    private TransactionHistoryPanel(JFrame frame, MainPanel mainPanel, int initialPage) {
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
        add(createCenterContent(), BorderLayout.CENTER);
        add(createFooter(mainPanel), BorderLayout.SOUTH);

        renderPage();
    }

    private JPanel createHeader() {
        JButton themeToggle = ThemeManager.createToggleButton(() -> {
            frame.setContentPane(new TransactionHistoryPanel(frame, new MainPanel(frame), currentPage));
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

    private JComponent createCenterContent() {
        if (transactions.isEmpty()) {
            JLabel emptyLabel = new JLabel("No transactions recorded yet.", SwingConstants.CENTER);
            emptyLabel.setFont(new Font("Arial", Font.PLAIN, 16));
            return emptyLabel;
        }

        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        table.setRowHeight(34);
        table.setShowHorizontalLines(true);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);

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
        return scrollPane;
    }

    private JPanel createFooter(MainPanel mainPanel) {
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

        JButton backButton = new JButton("Back to Dashboard", FontIcon.of(MaterialDesignA.ARROW_LEFT, 18, ThemeManager.accentColor()));
        backButton.setFont(new Font("Arial", Font.PLAIN, 16));
        backButton.setIconTextGap(8);
        backButton.setPreferredSize(new Dimension(220, 40));
        backButton.addActionListener(e -> {
            frame.setContentPane(new MainPanel(frame));
            frame.revalidate();
            frame.repaint();
        });

        JPanel backPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        backPanel.add(backButton);

        JPanel footer = new JPanel(new MigLayout("wrap 1, fillx, hidemode 3, insets 0, gap 0 12", "[grow, fill]"));
        footer.add(paginationPanel);
        footer.add(backPanel);
        return footer;
    }

    private void renderPage() {
        int total = transactions.size();
        if (total == 0) {
            subtitleLabel.setText("0 transactions");
            paginationPanel.setVisible(false);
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

    int getTotalPages() {
        if (transactions.isEmpty()) {
            return 1;
        }
        return (transactions.size() + PAGE_SIZE - 1) / PAGE_SIZE;
    }

    int getCurrentPage() {
        return currentPage;
    }

    boolean isPrevVisible() {
        return prevButton != null && prevButton.isVisible();
    }

    boolean isNextVisible() {
        return nextButton != null && nextButton.isVisible();
    }

    boolean isPaginationVisible() {
        return paginationPanel != null && paginationPanel.isVisible();
    }
}
