package com.financetracker;

import com.financetracker.errors.IllegalSQLMethodException;
import net.miginfocom.swing.MigLayout;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.swing.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Displays spending pattern graphs (Spending Over Time, Spending by Category,
 * and Income vs. Expenses) along with key spending metrics.
 */
public class TransactionAnalyticsPanel extends JPanel {
    private static final Logger log = LoggerFactory.getLogger(TransactionAnalyticsPanel.class);

    private static final String[] PERIODS = {"Month", "Year", "All time"};
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd MMM");
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM yyyy");

    private static final Map<String, Color> CATEGORY_COLOURS = Map.of(
            "Entertainment", new Color(229, 57, 53),
            "Rent", new Color(30, 136, 229),
            "Food", new Color(67, 160, 71),
            "Transport", new Color(251, 140, 0),
            "Shopping", new Color(253, 216, 53),
            "Other", new Color(117, 117, 117),
            "Student Loan Payment", new Color(0, 137, 123),
            "Debt Payment", new Color(63, 81, 181)
    );

    private final JFrame frame;
    private Profile profile;
    private List<Transaction> allTransactions = new ArrayList<>();
    private String selectedPeriod;
    private int selectedTab;

    private JPanel contentContainer;

    public TransactionAnalyticsPanel(JFrame frame, MainPanel mainPanel) {
        this(frame, "Month", 0);
    }

    private TransactionAnalyticsPanel(JFrame frame, String initialPeriod, int initialTab) {
        this.frame = frame;
        this.selectedPeriod = initialPeriod;
        this.selectedTab = initialTab;

        try {
            this.profile = DatabaseHelper.getProfile();
            if (profile == null) {
                return;
            }
            this.allTransactions = DatabaseHelper.getTransactions(profile.getId());
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to load transactions for analytics", e);
            return;
        }

        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 24, 30));

        add(createHeader(), BorderLayout.NORTH);

        contentContainer = new JPanel(new BorderLayout());
        add(contentContainer, BorderLayout.CENTER);
        rebuildAnalytics();

        add(createFooter(), BorderLayout.SOUTH);
    }

    private JPanel createHeader() {
        Font controlFont = new Font("Arial", Font.PLAIN, 15);

        JLabel periodLabel = new JLabel("Period:");
        periodLabel.setFont(controlFont);

        JComboBox<String> periodComboBox = new JComboBox<>(PERIODS);
        periodComboBox.setFont(controlFont);
        periodComboBox.setSelectedItem(selectedPeriod);
        periodComboBox.addActionListener(e -> {
            selectedPeriod = (String) periodComboBox.getSelectedItem();
            rebuildAnalytics();
        });

        JButton themeToggle = ThemeManager.createToggleButton(() -> {
            frame.setContentPane(new TransactionAnalyticsPanel(frame, selectedPeriod, selectedTab));
            frame.revalidate();
            frame.repaint();
        });
        themeToggle.setFont(controlFont);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controls.add(periodLabel);
        controls.add(periodComboBox);
        controls.add(themeToggle);

        JLabel title = new JLabel("Transaction Analytics - " + profile.getName(), SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 28));

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.add(controls, BorderLayout.NORTH);
        header.add(title, BorderLayout.CENTER);
        return header;
    }

    private void rebuildAnalytics() {
        contentContainer.removeAll();
        List<Transaction> periodTransactions = filterByPeriod();

        if (periodTransactions.isEmpty()) {
            JLabel emptyLabel = new JLabel("No transactions recorded for this period yet.", SwingConstants.CENTER);
            emptyLabel.setFont(new Font("Arial", Font.PLAIN, 16));
            contentContainer.add(emptyLabel, BorderLayout.CENTER);
        } else {
            JPanel body = new JPanel(new BorderLayout(0, 14));
            body.add(createSummaryCards(periodTransactions), BorderLayout.NORTH);
            body.add(createChartsTabbedPane(periodTransactions), BorderLayout.CENTER);
            contentContainer.add(body, BorderLayout.CENTER);
        }

        contentContainer.revalidate();
        contentContainer.repaint();
    }

    private JPanel createSummaryCards(List<Transaction> transactions) {
        BigDecimal totalSpent = Money.ZERO;
        int expenseCount = 0;
        Map<String, BigDecimal> byCategory = new HashMap<>();

        for (Transaction t : transactions) {
            if (t.getTransactionType() == TransactionType.EXPENSE) {
                totalSpent = totalSpent.add(t.getAmount());
                expenseCount++;
                byCategory.merge(t.getCategory(), t.getAmount(), BigDecimal::add);
            }
        }

        BigDecimal avgExpense = expenseCount > 0
                ? totalSpent.divide(BigDecimal.valueOf(expenseCount), Money.SCALE, RoundingMode.HALF_UP)
                : Money.ZERO;

        String topCategoryText = "None";
        Optional<Map.Entry<String, BigDecimal>> topEntry = byCategory.entrySet().stream()
                .max(Map.Entry.comparingByValue());
        if (topEntry.isPresent()) {
            topCategoryText = topEntry.get().getKey() + " (" + Money.format(topEntry.get().getValue()) + ")";
        }

        JPanel cards = new JPanel(new MigLayout("fillx, insets 0, gap 14", "[grow, fill][grow, fill][grow, fill]"));
        cards.add(createMetricCard("Total Spent", Money.format(totalSpent)));
        cards.add(createMetricCard("Average Expense", Money.format(avgExpense)));
        cards.add(createMetricCard("Top Category", topCategoryText));
        return cards;
    }

    private JPanel createMetricCard(String labelText, String valueText) {
        JPanel card = new JPanel(new MigLayout("wrap 1, fillx, insets 10 14 10 14, gap 0 4", "[grow, fill]"));
        card.setBorder(BorderFactory.createLineBorder(ThemeManager.borderColor()));

        JLabel title = new JLabel(labelText);
        title.setFont(new Font("Arial", Font.PLAIN, 13));

        JLabel value = new JLabel(valueText);
        value.setFont(new Font("Arial", Font.BOLD, 17));
        value.setForeground(ThemeManager.accentColor());

        card.add(title);
        card.add(value);
        return card;
    }

    private JTabbedPane createChartsTabbedPane(List<Transaction> transactions) {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Arial", Font.PLAIN, 14));

        tabs.addTab("Spending Over Time",
                FontIcon.of(MaterialDesignC.CHART_LINE, 16, ThemeManager.iconColor()),
                new ChartPanel(createSpendingTrendChart(transactions)));

        tabs.addTab("Spending by Category",
                FontIcon.of(MaterialDesignC.CHART_BAR, 16, ThemeManager.iconColor()),
                new ChartPanel(createCategoryBarChart(transactions)));

        tabs.addTab("Income vs. Expenses",
                FontIcon.of(MaterialDesignC.CHART_AREASPLINE, 16, ThemeManager.iconColor()),
                new ChartPanel(createIncomeVsExpenseChart(transactions)));

        if (selectedTab >= 0 && selectedTab < tabs.getTabCount()) {
            tabs.setSelectedIndex(selectedTab);
        }
        tabs.addChangeListener(e -> selectedTab = tabs.getSelectedIndex());
        return tabs;
    }

    private JFreeChart createSpendingTrendChart(List<Transaction> transactions) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        boolean daily = "Month".equals(selectedPeriod);

        if (daily) {
            Map<LocalDate, BigDecimal> byDay = new TreeMap<>();
            for (Transaction t : transactions) {
                if (t.getTransactionType() == TransactionType.EXPENSE) {
                    byDay.merge(t.getTimeOfTransaction().toLocalDate(), t.getAmount(), BigDecimal::add);
                }
            }
            for (Map.Entry<LocalDate, BigDecimal> e : byDay.entrySet()) {
                dataset.addValue(e.getValue(), "Expenses", e.getKey().format(DAY_FORMAT));
            }
        } else {
            Map<YearMonth, BigDecimal> byMonth = new TreeMap<>();
            for (Transaction t : transactions) {
                if (t.getTransactionType() == TransactionType.EXPENSE) {
                    byMonth.merge(YearMonth.from(t.getTimeOfTransaction()), t.getAmount(), BigDecimal::add);
                }
            }
            for (Map.Entry<YearMonth, BigDecimal> e : byMonth.entrySet()) {
                dataset.addValue(e.getValue(), "Expenses", e.getKey().format(MONTH_FORMAT));
            }
        }

        JFreeChart chart = ChartFactory.createLineChart(
                daily ? "Daily Spending Trend" : "Monthly Spending Trend",
                daily ? "Day" : "Month",
                "Amount (£)",
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false
        );

        CategoryPlot plot = chart.getCategoryPlot();
        LineAndShapeRenderer renderer = new LineAndShapeRenderer(true, true);
        renderer.setSeriesPaint(0, ThemeManager.accentColor());
        renderer.setSeriesStroke(0, new BasicStroke(2.5f));
        renderer.setSeriesShape(0, new Ellipse2D.Double(-4, -4, 8, 8));
        plot.setRenderer(renderer);

        styleCategoryChart(chart);
        return chart;
    }

    private JFreeChart createCategoryBarChart(List<Transaction> transactions) {
        Map<String, BigDecimal> byCategory = new HashMap<>();
        for (Transaction t : transactions) {
            if (t.getTransactionType() == TransactionType.EXPENSE) {
                byCategory.merge(t.getCategory(), t.getAmount(), BigDecimal::add);
            }
        }

        List<Map.Entry<String, BigDecimal>> sorted = new ArrayList<>(byCategory.entrySet());
        sorted.sort(Map.Entry.<String, BigDecimal>comparingByValue().reversed());

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        List<String> categories = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> e : sorted) {
            dataset.addValue(e.getValue(), "Spent", e.getKey());
            categories.add(e.getKey());
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Spending by Category",
                "Category",
                "Amount (£)",
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false
        );

        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = new BarRenderer() {
            @Override
            public Paint getItemPaint(int row, int column) {
                if (column >= 0 && column < categories.size()) {
                    return CATEGORY_COLOURS.getOrDefault(categories.get(column), ThemeManager.accentColor());
                }
                return ThemeManager.accentColor();
            }
        };
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.14);
        plot.setRenderer(renderer);

        styleCategoryChart(chart);
        return chart;
    }

    private JFreeChart createIncomeVsExpenseChart(List<Transaction> transactions) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        Map<YearMonth, BigDecimal> incomeByMonth = new TreeMap<>();
        Map<YearMonth, BigDecimal> expenseByMonth = new TreeMap<>();

        for (Transaction t : transactions) {
            YearMonth ym = YearMonth.from(t.getTimeOfTransaction());
            incomeByMonth.putIfAbsent(ym, Money.ZERO);
            expenseByMonth.putIfAbsent(ym, Money.ZERO);
            if (t.getTransactionType() == TransactionType.INCOME) {
                incomeByMonth.merge(ym, t.getAmount(), BigDecimal::add);
            } else {
                expenseByMonth.merge(ym, t.getAmount(), BigDecimal::add);
            }
        }

        for (YearMonth ym : incomeByMonth.keySet()) {
            String label = ym.format(MONTH_FORMAT);
            dataset.addValue(incomeByMonth.get(ym), "Income", label);
            dataset.addValue(expenseByMonth.get(ym), "Expenses", label);
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Income vs. Expenses by Month",
                "Month",
                "Amount (£)",
                dataset,
                PlotOrientation.VERTICAL,
                true, true, false
        );

        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = new BarRenderer();
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.12);
        renderer.setSeriesPaint(0, ThemeManager.isDark() ? new Color(102, 187, 106) : new Color(46, 125, 50));
        renderer.setSeriesPaint(1, ThemeManager.dangerColor());
        plot.setRenderer(renderer);

        styleCategoryChart(chart);
        return chart;
    }

    private static void styleCategoryChart(JFreeChart chart) {
        Color panelBg = UIManager.getColor("Panel.background");
        Color labelFg = UIManager.getColor("Label.foreground");
        if (panelBg == null) panelBg = Color.WHITE;
        if (labelFg == null) labelFg = Color.DARK_GRAY;

        chart.setBackgroundPaint(panelBg);
        if (chart.getTitle() != null) {
            chart.getTitle().setPaint(labelFg);
            chart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 16));
        }
        if (chart.getLegend() != null) {
            chart.getLegend().setBackgroundPaint(panelBg);
            chart.getLegend().setItemPaint(labelFg);
        }

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(panelBg);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(ThemeManager.borderColor());
        plot.setDomainGridlinesVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setLabelPaint(labelFg);
        domainAxis.setTickLabelPaint(labelFg);
        domainAxis.setCategoryLabelPositions(CategoryLabelPositions.UP_45);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setLabelPaint(labelFg);
        rangeAxis.setTickLabelPaint(labelFg);
        rangeAxis.setAutoRangeIncludesZero(true);
    }

    private List<Transaction> filterByPeriod() {
        if ("All time".equals(selectedPeriod)) {
            return new ArrayList<>(allTransactions);
        }
        LocalDate now = LocalDate.now();
        List<Transaction> filtered = new ArrayList<>();
        for (Transaction t : allTransactions) {
            LocalDateTime dt = t.getTimeOfTransaction();
            if ("Year".equals(selectedPeriod)) {
                if (dt.getYear() == now.getYear()) {
                    filtered.add(t);
                }
            } else {
                if (dt.getYear() == now.getYear() && dt.getMonthValue() == now.getMonthValue()) {
                    filtered.add(t);
                }
            }
        }
        return filtered;
    }

    private JPanel createFooter() {
        JButton backButton = new JButton("Back to Dashboard",
                FontIcon.of(MaterialDesignA.ARROW_LEFT, 18, ThemeManager.accentColor()));
        backButton.setFont(new Font("Arial", Font.PLAIN, 16));
        backButton.setIconTextGap(8);
        backButton.setPreferredSize(new Dimension(220, 40));
        backButton.addActionListener(e -> {
            frame.setContentPane(new MainPanel(frame));
            frame.revalidate();
            frame.repaint();
        });

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        footer.add(backButton);
        return footer;
    }
}
