package com.financetracker;


import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;
import java.util.function.Predicate;

import com.financetracker.errors.IllegalSQLMethodException;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.data.general.DefaultPieDataset;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignE;
import org.kordamp.ikonli.materialdesign2.MaterialDesignH;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.materialdesign2.MaterialDesignS;
import org.kordamp.ikonli.materialdesign2.MaterialDesignW;
import org.kordamp.ikonli.swing.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

public class MainPanel extends JPanel {
    private static final Logger log = LoggerFactory.getLogger(MainPanel.class);

    private final JFrame frame;
    private Profile profile;
    private ArrayList<Transaction> transactions;
    private static final Color FUNDS_COLOUR = new Color(128, 0, 128);
    private ArrayList<Transaction> periodTransactions;
    private String selectedPeriod = "Month";
    private JPanel splitPane;
    private static final String[] PERIODS = {"Day", "Month", "Year", "All time"};
    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);

    private static final Map<String, Color> CATEGORY_COLOURS = Map.of(
            "Entertainment", Color.RED,
            "Rent", Color.BLUE,
            "Food", Color.GREEN,
            "Transport", Color.ORANGE,
            "Shopping", Color.YELLOW,
            "Other", Color.GRAY,
            "Student Loan Payment", new Color(0, 128, 128),
            "Debt Payment", new Color(63, 81, 181)
    );

    private static final Color[] FALLBACK_COLOURS = {
            Color.CYAN, Color.PINK, Color.MAGENTA, new Color(139, 69, 19)
    };

    public MainPanel(JFrame frame) {
        this.frame = frame;
        // get data from database.
        try {
            profile = DatabaseHelper.getProfile();
            if (profile == null) {
                return;
            }
            transactions = DatabaseHelper.getTransactions(profile.getId());
            periodTransactions = getTransactionsForPeriod();
        }catch(IllegalSQLMethodException e){
            log.error("Failed to load dashboard data", e);
            return;
        }

        // Main layout
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        // Header Panel
        JLabel headerLabel = new JLabel(profile.getName() + " Budget Dashboard", SwingConstants.CENTER);
        headerLabel.setFont(new Font("Arial", Font.BOLD, 30));

        Font periodFont = new Font("Arial", Font.PLAIN, 16);

        JLabel periodLabel = new JLabel("Show:");
        periodLabel.setFont(periodFont);

        JComboBox<String> periodComboBox = new JComboBox<>(PERIODS);
        periodComboBox.setFont(periodFont);
        periodComboBox.setSelectedItem(selectedPeriod);

        JPanel periodPanel = new JPanel();
        periodPanel.add(periodLabel);
        periodPanel.add(periodComboBox);

        JButton themeToggleButton = ThemeManager.createToggleButton(() -> {
            MainPanel refreshed = new MainPanel(frame);
            refreshed.selectedPeriod = this.selectedPeriod;
            setNewFrameContent(frame, refreshed);
            refreshed.refreshDashboard();
        });
        themeToggleButton.setFont(periodFont);

        JPanel headerControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        headerControls.add(periodPanel);
        headerControls.add(themeToggleButton);

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.add(headerLabel, BorderLayout.CENTER);
        headerPanel.add(headerControls, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        splitPane = getSplitPane();   // assigns the field, no "JPanel" in front
        add(splitPane, BorderLayout.CENTER);

        // Added after setSelectedItem so it doesn't fire on startup
        periodComboBox.addActionListener(e -> {
            selectedPeriod = (String) periodComboBox.getSelectedItem();
            refreshDashboard();
        });


        Font buttonFont = new Font("Arial", Font.PLAIN, 16);
        Color iconColour = ThemeManager.iconColor();

        JButton exitButton = new JButton("Exit", FontIcon.of(MaterialDesignE.EXIT_TO_APP, 18, iconColour));
        exitButton.setFont(buttonFont);
        exitButton.setIconTextGap(8);

        JButton addTransactionButton = new JButton("Add Transaction", FontIcon.of(MaterialDesignP.PLUS_CIRCLE_OUTLINE, 18, ThemeManager.accentColor()));
        addTransactionButton.setFont(buttonFont);
        addTransactionButton.setIconTextGap(8);

        JButton editProfileButton = new JButton("Edit Profile", FontIcon.of(MaterialDesignA.ACCOUNT_EDIT_OUTLINE, 18, iconColour));
        editProfileButton.setFont(buttonFont);
        editProfileButton.setIconTextGap(8);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 20, 20));

        buttonPanel.add(exitButton);
        buttonPanel.add(addTransactionButton);
        buttonPanel.add(editProfileButton);

        add(buttonPanel, BorderLayout.SOUTH);

        exitButton.addActionListener(e -> frame.dispose());

        addTransactionButton.addActionListener(e ->
                setNewFrameContent(frame, new AddTransactionPanel(frame, this))
        );

        editProfileButton.addActionListener(e ->
            setNewFrameContent(frame, new EditProfilePanel(frame, this))
        );

    }

    private JPanel getSplitPane(){
        final int gap = 20; // fixed distance between the chart and the side panel

        JPanel contentPanel = new JPanel(new GridBagLayout());

        JPanel pieChartPanel = getPieChartPanel();
        JPanel transactionsPanel = getTransactionsPanel();

        // Preferred sizes set the starting 70/30 proportion; zero minimums let the frame shrink freely
        pieChartPanel.setPreferredSize(new Dimension(700, 500));
        transactionsPanel.setPreferredSize(new Dimension(300, 500));
        pieChartPanel.setMinimumSize(new Dimension(0, 0));
        transactionsPanel.setMinimumSize(new Dimension(0, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;
        gbc.gridy = 0;

        gbc.gridx = 0;
        gbc.weightx = 0.7;
        gbc.insets = new Insets(0, 0, 0, gap); // the gap lives here
        contentPanel.add(pieChartPanel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.3;
        gbc.insets = new Insets(0, 0, 0, 0);
        contentPanel.add(transactionsPanel, gbc);

        return contentPanel;
    }

    private JPanel getPieChartPanel() {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();

        // Income chunks are used up in this order after salary; unlisted ones come after, alphabetically
        List<String> incomePriority = List.of("Student Loan Payment income", "Other income");
        Comparator<String> incomeOrder = Comparator
                .comparingInt((String key) -> {
                    int i = incomePriority.indexOf(key);
                    return i == -1 ? incomePriority.size() : i;
                })
                .thenComparing(Comparator.naturalOrder());

        BigDecimal totalSpent = Money.ZERO;
        Map<String, BigDecimal> spentByCategory = new LinkedHashMap<>();
        Map<String, BigDecimal> incomeByCategory = new TreeMap<>(incomeOrder);

        for (Transaction t : periodTransactions) {
            if (t.getTransactionType() == TransactionType.INCOME) {
                incomeByCategory.merge(t.getCategory() + " income", t.getAmount(), BigDecimal::add);
            } else {
                spentByCategory.merge(t.getCategory(), t.getAmount(), BigDecimal::add);
                totalSpent = totalSpent.add(t.getAmount());
            }
        }

        BigDecimal remainingSpend = totalSpent;

        // 1) Salary absorbs spending first
        BigDecimal salary = getPeriodFunds().max(Money.ZERO);
        BigDecimal salaryUsed = salary.min(remainingSpend);
        remainingSpend = remainingSpend.subtract(salaryUsed);
        BigDecimal salaryLeft = salary.subtract(salaryUsed);

        // 2) Then income chunks, in priority order
        Map<String, BigDecimal> incomeLeft = new LinkedHashMap<>();
        for (Map.Entry<String, BigDecimal> e : incomeByCategory.entrySet()) {
            BigDecimal used = e.getValue().min(remainingSpend);
            remainingSpend = remainingSpend.subtract(used);
            BigDecimal left = e.getValue().subtract(used);
            if (left.signum() > 0) {
                incomeLeft.put(e.getKey(), left);
            }
        }

        // 3) Whatever is still unaccounted for is the overspend (exact arithmetic, so no rounding tolerance needed)
        BigDecimal overspent = remainingSpend.max(Money.ZERO);

        // Funds slices FIRST
        if (salaryLeft.signum() > 0) {
            dataset.setValue("Available", salaryLeft);
        }
        for (Map.Entry<String, BigDecimal> e : incomeLeft.entrySet()) {
            dataset.setValue(e.getKey(), e.getValue());
        }

        // Expense slices LAST
        for (Map.Entry<String, BigDecimal> e : spentByCategory.entrySet()) {
            dataset.setValue(e.getKey(), e.getValue());
        }

        String title = overspent.signum() > 0
                ? "Budget Distribution - Overspent by " + Money.format(overspent)
                : "Budget Distribution";

        return new ChartPanel(getPieChart(dataset, title));
    }


    private static boolean isFunds(String key) {
        return key.equals("Available") || key.endsWith(" income");
    }

    private static JFreeChart getPieChart(DefaultPieDataset<String> dataset, String title) {
        PiePlot<String> plot = new PiePlot<>(dataset);

        Color panelBg = UIManager.getColor("Panel.background");
        Color labelFg = UIManager.getColor("Label.foreground");
        if (panelBg == null) panelBg = Color.WHITE;
        if (labelFg == null) labelFg = Color.DARK_GRAY;

        plot.setBackgroundPaint(panelBg);
        plot.setOutlineVisible(false);
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator("{0}: £{1} ({2})"));
        plot.setLabelFont(new Font("Arial", Font.PLAIN, 12));
        plot.setLabelPaint(labelFg);
        plot.setLabelBackgroundPaint(ThemeManager.isDark() ? new Color(55, 58, 62) : new Color(245, 245, 245));
        plot.setLabelOutlinePaint(ThemeManager.borderColor());
        plot.setLabelLinkPaint(labelFg);

        plot.setSectionOutlinesVisible(true);

        int fallbackIndex = 0;
        for (String key : dataset.getKeys()) {
            if (isFunds(key)) {
                // Thin divider, only visible between funds slices
                plot.setSectionPaint(key, FUNDS_COLOUR);
                plot.setSectionOutlinePaint(key, ThemeManager.isDark() ? Color.LIGHT_GRAY : Color.BLACK);
                plot.setSectionOutlineStroke(key, new BasicStroke(1f));
            } else {
                // Outline matches the fill, so it's invisible between expenses and
                // slightly thicker than the divider so it covers it on shared edges
                Color colour = CATEGORY_COLOURS.get(key);
                if (colour == null) {
                    colour = FALLBACK_COLOURS[fallbackIndex++ % FALLBACK_COLOURS.length];
                }
                plot.setSectionPaint(key, colour);
                plot.setSectionOutlinePaint(key, colour);
                plot.setSectionOutlineStroke(key, new BasicStroke(1.5f));
            }
        }

        JFreeChart chart = new JFreeChart(title, JFreeChart.DEFAULT_TITLE_FONT, plot, true);
        chart.setBackgroundPaint(panelBg);
        if (chart.getTitle() != null) {
            chart.getTitle().setPaint(labelFg);
        }
        if (chart.getLegend() != null) {
            chart.getLegend().setBackgroundPaint(panelBg);
            chart.getLegend().setItemPaint(labelFg);
        }
        return chart;
    }


    private ArrayList<Transaction> getMonthlyTransactions(){
        ArrayList<Transaction> monthlyTransactions = new ArrayList<>();
        LocalDateTime date = LocalDateTime.now();
        int month = date.getMonthValue();
        int year = date.getYear();
        for(Transaction t: transactions){
            LocalDateTime transactionDate = t.getTimeOfTransaction();
            if(t.getTimeOfTransaction().getMonthValue() == month &&
                    transactionDate.getYear() == year){
                monthlyTransactions.add(t);
            }

        }
        return monthlyTransactions;
    }


    private void setNewFrameContent(JFrame frame, JPanel panel){
        frame.setContentPane(panel);
        frame.revalidate();
        frame.repaint();
    }

    private static BigDecimal sumAmounts(List<Transaction> transactions, Predicate<Transaction> filter){
        return transactions.stream()
                .filter(filter)
                .map(Transaction::getAmount)
                .reduce(Money.ZERO, BigDecimal::add);
    }

    private static BigDecimal calculateExpenseTransactionsTotal(List<Transaction> transactions){
        return sumAmounts(transactions, t -> t.getTransactionType() == TransactionType.EXPENSE);
    }

    private JPanel getTransactionsPanel(){
        JPanel transactionsPanel = new JPanel();

        Font transactionsFont = new Font("Arial", Font.PLAIN, 16);
        transactionsPanel.setLayout(new BoxLayout(transactionsPanel, BoxLayout.Y_AXIS));
        TitledBorder titledBorder = BorderFactory.createTitledBorder("Financial Summary");
        titledBorder.setTitleFont(new Font("Arial", Font.BOLD, 20));
        transactionsPanel.setBorder(titledBorder);

        BigDecimal periodFunds = getPeriodFunds();
        BigDecimal totalSpend = calculateExpenseTransactionsTotal(periodTransactions);
        BigDecimal totalIncome = calculateIncomeTransactionsTotal(periodTransactions);
        BigDecimal availableFunds = periodFunds.add(totalIncome).subtract(totalSpend);

        if(profile.isStudent()){
            BigDecimal loanPayments = calculateStudentLoanIncomeTotal(periodTransactions);
            BigDecimal loanAmount = periodFunds.add(loanPayments);
            totalIncome = totalIncome.subtract(loanPayments); // leave only non-loan income for the "Other income" row

            addSummaryRow(transactionsPanel, "Loan amount", loanAmount, transactionsFont, null, MaterialDesignS.SCHOOL_OUTLINE);
        }else{
            addSummaryRow(transactionsPanel, "Salary", getPeriodSalary(), transactionsFont, null, MaterialDesignC.CASH);
            addSummaryRow(transactionsPanel, "Tax", getPeriodTax(), transactionsFont, null, MaterialDesignP.PERCENT_OUTLINE);
            addSummaryRow(transactionsPanel, "National Insurance", getPeriodNationalInsurance(), transactionsFont, null, MaterialDesignS.SHIELD_ACCOUNT_OUTLINE);
        }
        if(totalIncome.signum() > 0){
            addSummaryRow(transactionsPanel, "Other income", totalIncome, transactionsFont, null, MaterialDesignC.CASH_PLUS);
        }

        addSummaryRow(transactionsPanel, "Total Spent", totalSpend, transactionsFont, null, MaterialDesignC.CART_OUTLINE);
        addSummaryRow(transactionsPanel, "Available", availableFunds, transactionsFont,
                availableFunds.signum() < 0 ? ThemeManager.dangerColor() : null, MaterialDesignW.WALLET_OUTLINE);
        if(!profile.isStudent() && profile.getDebt().signum() > 0){
            addSummaryRow(transactionsPanel, "Remaining Debt", profile.getDebt(), transactionsFont,
                    null, MaterialDesignC.CREDIT_CARD_OUTLINE);
        }

        transactionsPanel.add(Box.createVerticalGlue());
        transactionsPanel.add(Box.createVerticalStrut(12));

        Font sideButtonFont = new Font("Arial", Font.PLAIN, 13);

        JButton historyButton = new JButton("History",
                FontIcon.of(MaterialDesignH.HISTORY, 16, ThemeManager.accentColor()));
        historyButton.setFont(sideButtonFont);
        historyButton.setIconTextGap(5);
        historyButton.setToolTipText("View Transaction History");
        historyButton.addActionListener(e ->
                setNewFrameContent(frame, new TransactionHistoryPanel(frame, this))
        );

        JButton analyticsButton = new JButton("Analytics",
                FontIcon.of(MaterialDesignC.CHART_LINE, 16, ThemeManager.accentColor()));
        analyticsButton.setFont(sideButtonFont);
        analyticsButton.setIconTextGap(5);
        analyticsButton.setToolTipText("View Spending Analytics");
        analyticsButton.addActionListener(e ->
                setNewFrameContent(frame, new TransactionAnalyticsPanel(frame, this))
        );

        JPanel sideButtonRow = new JPanel(new GridLayout(1, 2, 8, 0));
        sideButtonRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        sideButtonRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        sideButtonRow.add(historyButton);
        sideButtonRow.add(analyticsButton);
        transactionsPanel.add(sideButtonRow);

        return transactionsPanel;
    }

    private void addSummaryRow(JPanel panel, String labelText, BigDecimal amount, Font font, Color valueColour, Ikon icon){
        if(panel.getComponentCount() > 0){
            panel.add(Box.createVerticalStrut(8));
        }

        Color iconColour = valueColour != null ? valueColour : ThemeManager.iconColor();
        JLabel label = new JLabel(labelText, FontIcon.of(icon, 16, iconColour), SwingConstants.LEFT);
        label.setFont(font);
        label.setIconTextGap(6);

        JLabel amountLabel = new JLabel(Money.format(amount));
        amountLabel.setFont(font.deriveFont(Font.BOLD));
        if(valueColour != null){
            amountLabel.setForeground(valueColour);
        }

        panel.add(label);
        panel.add(amountLabel);
    }

    private static BigDecimal calculateStudentLoanIncomeTotal(List<Transaction> transactions){
        return sumAmounts(transactions, t -> t.getTransactionType() == TransactionType.INCOME
                && t.getCategory().equals("Student Loan Payment"));
    }

    private static BigDecimal calculateIncomeTransactionsTotal(List<Transaction> transactions){
        return sumAmounts(transactions, t -> t.getTransactionType() == TransactionType.INCOME);
    }

    private void refreshDashboard(){
        periodTransactions = getTransactionsForPeriod();

        remove(splitPane);
        splitPane = getSplitPane();
        add(splitPane, BorderLayout.CENTER);

        revalidate();
        repaint();
    }

    private ArrayList<Transaction> getTransactionsForPeriod(){
        return switch(selectedPeriod){
            case "Day" -> getDailyTransactions();
            case "Year" -> getYearlyTransactions();
            case "All time" -> new ArrayList<>(transactions);
            default -> getMonthlyTransactions();
        };
    }

    private ArrayList<Transaction> getDailyTransactions(){
        ArrayList<Transaction> dailyTransactions = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for(Transaction t: transactions){
            if(t.getTimeOfTransaction().toLocalDate().equals(today)){
                dailyTransactions.add(t);
            }
        }
        return dailyTransactions;
    }

    private ArrayList<Transaction> getYearlyTransactions(){
        ArrayList<Transaction> yearlyTransactions = new ArrayList<>();
        int year = LocalDate.now().getYear();
        for(Transaction t: transactions){
            if(t.getTimeOfTransaction().getYear() == year){
                yearlyTransactions.add(t);
            }
        }
        return yearlyTransactions;
    }

    // Scales a monthly amount to the selected period, rounded to pence
    private BigDecimal monthlyToPeriod(BigDecimal monthlyAmount){
        BigDecimal scaled = switch(selectedPeriod){
            case "Day" -> monthlyAmount.divide(BigDecimal.valueOf(LocalDate.now().lengthOfMonth()), MathContext.DECIMAL64);
            case "Year" -> monthlyAmount.multiply(BigDecimal.valueOf(LocalDate.now().getMonthValue())); // months so far this year
            case "All time" -> monthlyAmount.multiply(BigDecimal.valueOf(getMonthsOfHistory()));
            default -> monthlyAmount;
        };
        return Money.of(scaled);
    }

    // Scales an annual amount to the selected period, rounding only once at the end
    private BigDecimal annualToPeriod(BigDecimal annualAmount){
        return monthlyToPeriod(annualAmount.divide(MONTHS_PER_YEAR, MathContext.DECIMAL64));
    }

    // Loan for students, take-home pay (salary - tax - NI) for everyone else
    private BigDecimal getPeriodFunds(){
        if(profile.isStudent()){
            return monthlyToPeriod(profile.getSalary());
        }
        return getPeriodSalary().subtract(getPeriodTax()).subtract(getPeriodNationalInsurance());
    }

    private BigDecimal getPeriodSalary(){
        return annualToPeriod(profile.getSalary());
    }

    private BigDecimal getPeriodTax(){
        return annualToPeriod(profile.calculateAnnualTax());
    }

    private BigDecimal getPeriodNationalInsurance(){
        return annualToPeriod(profile.calculateAnnualNationalInsurance());
    }

    // Months from the earliest transaction to now, counting both ends
    private int getMonthsOfHistory(){
        YearMonth earliest = YearMonth.now();
        for(Transaction t: transactions){
            YearMonth month = YearMonth.from(t.getTimeOfTransaction());
            if(month.isBefore(earliest)){
                earliest = month;
            }
        }
        return (int) ChronoUnit.MONTHS.between(earliest, YearMonth.now()) + 1;
    }
}
