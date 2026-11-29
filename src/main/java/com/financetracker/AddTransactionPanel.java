package com.financetracker;



import com.financetracker.errors.IllegalSQLMethodException;
import com.formdev.flatlaf.FlatClientProperties;
import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignP;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

public class AddTransactionPanel extends JPanel {
    private final JFrame frame;

    private JSpinner amountSpinner;
    private JComboBox<String> categoryComboBox;
    private JTextField descriptionTextField;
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
            e.printMessage();
            return;
        }

        setLayout(new BorderLayout(0, 20));
        setBorder(BorderFactory.createEmptyBorder(25, 40, 25, 40));

        Font buttonFont = new Font("Arial", Font.PLAIN, 16);
        Font titleFont = new Font("SansSerif", Font.BOLD, 30);

        assert profile != null;
        JLabel title = new JLabel("Add Transaction " + profile.getName());
        title.setFont(titleFont);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        add(BorderLayout.NORTH, title);

        JPanel form = getForm();
        add(form, BorderLayout.CENTER);

        JButton cancelButton = new JButton("Cancel", FontIcon.of(MaterialDesignC.CLOSE, 18, new Color(180, 50, 50)));
        cancelButton.setFont(buttonFont);
        cancelButton.setIconTextGap(8);

        JButton addTransactionButton = new JButton("Add Transaction", FontIcon.of(MaterialDesignP.PLUS_CIRCLE_OUTLINE, 18, new Color(25, 118, 210)));
        addTransactionButton.setFont(buttonFont);
        addTransactionButton.setIconTextGap(8);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 40, 0));
        buttonPanel.add(cancelButton);
        buttonPanel.add(addTransactionButton);

        categoryComboBox.addActionListener(e -> {
            if(categoryComboBox.getSelectedItem()!= null
                    && categoryComboBox.getSelectedItem().equals("Student Loan Payment")){
                costLabel.setText("Loan Payment Amount £:");
                descriptionLabel.setVisible(false);
                descriptionTextField.setVisible(false);
            }else{
                costLabel.setText("Cost £:");
                descriptionLabel.setVisible(true);
                descriptionTextField.setVisible(true);
            }

            if(categoryComboBox.getSelectedItem() != null && categoryComboBox.getSelectedItem().equals("Other")){
                typeLabel.setVisible(true);
                typeComboBox.setVisible(true);
            }else{
                typeLabel.setVisible(false);
                typeComboBox.setVisible(false);
            }
            form.revalidate();
            form.repaint();
        });

        add(buttonPanel, BorderLayout.SOUTH);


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
        if (categoryText.equals("Other")) {
            if(typeComboBox.getSelectedItem() != null){
                transactionType = typeComboBox.getSelectedItem().toString();
            }
        }else if(categoryText.equals("Student Loan Payment")){
            transactionType = "Income";
        }
        String description = descriptionTextField.getText();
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
        } catch (IllegalSQLMethodException e) {
            e.printMessage();
            return;
        }


        frame.setContentPane(new MainPanel(frame));
        frame.revalidate();
        frame.repaint();

    }

    private JPanel getForm(){
        JPanel form = new JPanel(new MigLayout("wrap 2, fillx, hidemode 3, insets 25 30 25 30, gap 12 14", "[right][grow, fill]"));
        form.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        Font formFont = new Font("Arial", Font.PLAIN, 14);

        costLabel = new JLabel("Cost £:");
        costLabel.setFont(formFont);

        amountSpinner = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000000.0, 10.0));
        amountSpinner.setFont(formFont);

        JLabel categoryLabel = new JLabel("Category:");
        categoryLabel.setFont(formFont);

        if(profile.getRole().equals("Student")){
            categoryComboBox = new JComboBox<>(new String[]{"Entertainment", "Rent", "Food", "Transport", "Shopping",
                    "Student Loan Payment", "Other"});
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

        descriptionTextField = new JTextField();
        descriptionTextField.setFont(formFont);
        descriptionTextField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "e.g. Weekly groceries");
        descriptionTextField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JLabel dateLabel = new JLabel("Date of transaction:");
        dateLabel.setFont(formFont);

        DatePickerSettings dateSettings = new DatePickerSettings();
        dateSettings.setFormatForDatesCommonEra("dd/MM/yyyy");
        dateSettings.setFontValidDate(formFont);
        datePicker = new DatePicker(dateSettings);
        datePicker.setDateToToday();
        JButton calendarButton = datePicker.getComponentToggleCalendarButton();
        calendarButton.setText("");
        calendarButton.setIcon(FontIcon.of(MaterialDesignC.CALENDAR, 16, new Color(60, 63, 65)));

        form.add(costLabel);
        form.add(amountSpinner);
        form.add(categoryLabel);
        form.add(categoryComboBox);
        form.add(typeLabel);
        form.add(typeComboBox);
        form.add(descriptionLabel);
        form.add(descriptionTextField);
        form.add(dateLabel);
        form.add(datePicker);

        return form;
    }
}
