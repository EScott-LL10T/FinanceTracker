package com.financetracker;



import com.financetracker.errors.IllegalSQLMethodException;
import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.swing.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

public class AddTransactionPanel extends JPanel {
    private static final Logger log = LoggerFactory.getLogger(AddTransactionPanel.class);
    private final JFrame frame;

    private JSpinner amountSpinner;
    private JComboBox<String> categoryComboBox;
    private JTextArea descriptionTextArea;
    private JScrollPane descriptionScrollPane;
    private DatePicker datePicker;
    private JComboBox<String> typeComboBox;
    private Profile profile;
    private JLabel costLabel;
    private JLabel descriptionLabel;
    private JLabel typeLabel;

    public AddTransactionPanel(JFrame frame, MainPanel mainPanel){
        this.frame = frame;
        try {
            this.profile = DatabaseHelper.getProfile();
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to load profile for adding transaction", e);
            return;
        }

        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(24, 40, 30, 40));

        Font buttonFont = new Font("Arial", Font.PLAIN, 16);
        Font titleFont = new Font("SansSerif", Font.BOLD, 28);

        assert profile != null;
        JLabel title = new JLabel("Add Transaction - " + profile.getName());
        title.setFont(titleFont);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        JButton themeToggle = ThemeManager.createToggleButton(() -> {
            frame.setContentPane(new AddTransactionPanel(frame, new MainPanel(frame)));
            frame.revalidate();
            frame.repaint();
        });
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.add(themeToggle);

        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.add(topBar, BorderLayout.NORTH);
        header.add(title, BorderLayout.CENTER);
        add(BorderLayout.NORTH, header);

        JPanel form = getForm();
        JPanel centerWrapper = new JPanel(new MigLayout("fill, insets 0", "[grow, center]",
                "[grow, center]"));
        centerWrapper.add(form, "growx, wmin 420, wmax 620");
        add(centerWrapper, BorderLayout.CENTER);

        JButton cancelButton = new JButton("Cancel", FontIcon.of(MaterialDesignC.CLOSE, 18,
                ThemeManager.dangerColor()));
        cancelButton.setFont(buttonFont);
        cancelButton.setIconTextGap(8);

        JButton addTransactionButton = new JButton("Add Transaction",
                FontIcon.of(MaterialDesignP.PLUS_CIRCLE_OUTLINE, 18, ThemeManager.accentColor()));
        addTransactionButton.setFont(buttonFont);
        addTransactionButton.setIconTextGap(8);

        JPanel buttonRow = new JPanel(new GridLayout(1, 2, 24, 0));
        buttonRow.add(cancelButton);
        buttonRow.add(addTransactionButton);

        JPanel buttonWrapper = new JPanel(new MigLayout("fillx, insets 0", "[grow, center]"));
        buttonWrapper.add(buttonRow, "growx, wmin 420, wmax 620, h 42!");

        categoryComboBox.addActionListener(e -> {
            Object selected = categoryComboBox.getSelectedItem();
            if("Student Loan Payment".equals(selected)){
                costLabel.setText("sfe Amount £:");
                descriptionLabel.setVisible(false);
                descriptionScrollPane.setVisible(false);
            }else if("Debt Payment".equals(selected)){
                costLabel.setText("Remaining: " + Money.format(profile.getDebt()) + ":");
                descriptionLabel.setVisible(true);
                descriptionScrollPane.setVisible(true);
            }else{
                costLabel.setText("Cost £:");
                descriptionLabel.setVisible(true);
                descriptionScrollPane.setVisible(true);
            }

            if("Other".equals(selected)){
                typeLabel.setVisible(true);
                typeComboBox.setVisible(true);
            }else{
                typeLabel.setVisible(false);
                typeComboBox.setVisible(false);
            }
            form.revalidate();
            form.repaint();
        });

        add(buttonWrapper, BorderLayout.SOUTH);


        cancelButton.addActionListener(e -> {
            frame.setContentPane(mainPanel);
            frame.revalidate();
            frame.repaint();
        });

        addTransactionButton.addActionListener(e -> addTransaction());

    }

    private void addTransaction(){
        BigDecimal amount = Money.of((double) amountSpinner.getValue());
        String categoryText = (String) categoryComboBox.getSelectedItem();
        if(categoryText == null){
            categoryText = "Entertainment";
        }
        // "Expense", "Income"
        String transactionType = "Expense";
        boolean isDebtPayment = categoryText.equals("Debt Payment");
        if (categoryText.equals("Other")) {
            if(typeComboBox.getSelectedItem() != null){
                transactionType = typeComboBox.getSelectedItem().toString();
            }
        }else if(categoryText.equals("Student Loan Payment")){
            transactionType = "Income";
        }

        if (isDebtPayment) {
            if (amount.signum() <= 0) {
                JOptionPane.showMessageDialog(frame, "Please enter a debt payment greater than £0.00.",
                        "Invalid Payment", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (profile.getDebt().signum() <= 0) {
                JOptionPane.showMessageDialog(frame, "You have no remaining debt to pay off.",
                        "No Remaining Debt", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            if (amount.compareTo(profile.getDebt()) > 0) {
                JOptionPane.showMessageDialog(frame,
                        "Payment exceeds your remaining debt of " + Money.format(profile.getDebt()) + ".",
                        "Invalid Payment", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        String description = descriptionTextArea.getText().trim();
        if (isDebtPayment && description.isEmpty()) {
            description = "Debt payment";
        }
        if((description.isEmpty() || description.length() > 1000)
                && !categoryText.equals("Student Loan Payment")){
            return;
        }
        LocalDate date = datePicker.getDate();
        if(date == null) {
            if(categoryText.equals("Student Loan Payment")){
                date = LocalDate.now();
            }else{
                return;
            }
        }
        String dateString = date.atTime(LocalTime.now()).truncatedTo(ChronoUnit.SECONDS).toString();

        try {
            DatabaseHelper.addTransaction(amount, categoryText, description, dateString, profile.getId(),
                    transactionType);
            if (isDebtPayment) {
                DatabaseHelper.adjustProfileDebt(profile.getId(), amount.negate());
            }
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to save transaction for profile id={}", profile.getId(), e);
            return;
        }


        frame.setContentPane(new MainPanel(frame));
        frame.revalidate();
        frame.repaint();

    }

    private JPanel getForm(){
        JPanel form = new JPanel(new MigLayout("wrap 2, fillx, hidemode 3, insets 28 32 28 32, gap 14 16", "[right, pref!][grow, fill]"));
        form.setBorder(BorderFactory.createLineBorder(ThemeManager.borderColor()));

        Font formFont = new Font("Arial", Font.PLAIN, 15);

        costLabel = new JLabel("Cost £:");
        costLabel.setFont(formFont);

        amountSpinner = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000000.0, 10.0));
        amountSpinner.setFont(formFont);

        JLabel categoryLabel = new JLabel("Category:");
        categoryLabel.setFont(formFont);

        if(profile.isStudent()){
            categoryComboBox = new JComboBox<>(new String[]{"Entertainment", "Rent", "Food", "Transport", "Shopping",
                    "Student Loan Payment", "Other"});
        }else if(profile.getDebt().signum() > 0){
            categoryComboBox = new JComboBox<>(new String[]{"Entertainment", "Rent", "Food", "Transport", "Shopping",
                    "Debt Payment", "Other"});
        }else{
            categoryComboBox = new JComboBox<>(new String[]{"Entertainment", "Rent", "Food", "Transport", "Shopping",
                    "Other"});
        }
        categoryComboBox.setFont(formFont);

        typeLabel = new JLabel("Type:");
        typeLabel.setFont(formFont);

        typeComboBox = new JComboBox<>(new String[]{"Expense", "Income"});
        typeComboBox.setFont(formFont);

        typeLabel.setVisible(false);
        typeComboBox.setVisible(false);

        descriptionLabel = new JLabel("Description:");
        descriptionLabel.setFont(formFont);

        descriptionTextArea = new JTextArea(4, 24);
        descriptionTextArea.setFont(formFont);
        descriptionTextArea.setLineWrap(true);
        descriptionTextArea.setWrapStyleWord(true);
        descriptionTextArea.setMargin(new Insets(6, 8, 6, 8));
        descriptionScrollPane = new JScrollPane(descriptionTextArea);
        descriptionScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

        JLabel dateLabel = new JLabel("Date of transaction:");
        dateLabel.setFont(formFont);

        DatePickerSettings dateSettings = new DatePickerSettings();
        dateSettings.setFormatForDatesCommonEra("dd/MM/yyyy");
        dateSettings.setFontValidDate(formFont);
        applyDatePickerTheme(dateSettings);
        datePicker = new DatePicker(dateSettings);
        datePicker.setDateToToday();
        JButton calendarButton = datePicker.getComponentToggleCalendarButton();
        calendarButton.setText("");
        calendarButton.setIcon(FontIcon.of(MaterialDesignC.CALENDAR, 16, ThemeManager.iconColor()));

        form.add(costLabel);
        form.add(amountSpinner, "h 36!");
        form.add(categoryLabel);
        form.add(categoryComboBox, "h 36!");
        form.add(typeLabel);
        form.add(typeComboBox, "h 36!");
        form.add(descriptionLabel, "top, gaptop 6");
        form.add(descriptionScrollPane, "h 96!, growx");
        form.add(dateLabel);
        form.add(datePicker, "h 36!");

        return form;
    }

    private static void applyDatePickerTheme(DatePickerSettings settings) {
        if (!ThemeManager.isDark()) {
            return;
        }
        Color fieldBg = UIManager.getColor("TextField.background");
        Color fieldFg = UIManager.getColor("TextField.foreground");
        Color panelBg = UIManager.getColor("Panel.background");
        if (fieldBg != null) {
            settings.setColor(DatePickerSettings.DateArea.TextFieldBackgroundValidDate, fieldBg);
            settings.setColor(DatePickerSettings.DateArea.TextFieldBackgroundInvalidDate, fieldBg);
            settings.setColor(DatePickerSettings.DateArea.TextFieldBackgroundVetoedDate, fieldBg);
            settings.setColor(DatePickerSettings.DateArea.CalendarBackgroundNormalDates, fieldBg);
        }
        if (fieldFg != null) {
            settings.setColor(DatePickerSettings.DateArea.DatePickerTextValidDate, fieldFg);
            settings.setColor(DatePickerSettings.DateArea.CalendarTextNormalDates, fieldFg);
            settings.setColor(DatePickerSettings.DateArea.CalendarTextWeekdays, fieldFg);
        }
        if (panelBg != null) {
            settings.setColor(DatePickerSettings.DateArea.BackgroundOverallCalendarPanel, panelBg);
            settings.setColor(DatePickerSettings.DateArea.BackgroundMonthAndYearMenuLabels, panelBg);
            settings.setColor(DatePickerSettings.DateArea.BackgroundTodayLabel, panelBg);
            settings.setColor(DatePickerSettings.DateArea.BackgroundClearLabel, panelBg);
            settings.setColor(DatePickerSettings.DateArea.BackgroundCalendarPanelLabelsOnHover, ThemeManager.accentColor());
        }
    }
}
