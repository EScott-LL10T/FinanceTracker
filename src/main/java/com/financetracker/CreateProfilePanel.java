package com.financetracker;


import com.financetracker.errors.IllegalSQLMethodException;
import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.swing.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public class CreateProfilePanel extends JPanel{
    private static final Logger log = LoggerFactory.getLogger(CreateProfilePanel.class);
    private final JFrame frame;
    private JTextField nameField;
    private JComboBox<String> roleComboBox;
    private JSpinner debtSpinner;
    private JLabel debtLabel;
    private JSpinner salarySpinner;
    private JLabel salaryLabel;


    public CreateProfilePanel(JFrame frame){
        this.frame = frame;

        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(24, 40, 30, 40));

        JPanel header = getHeader();
        add(header, BorderLayout.NORTH);

        JPanel form = getForm();
        JPanel centerWrapper = new JPanel(new MigLayout("fill, insets 0", "[grow, center]", "[grow, center]"));
        centerWrapper.add(form, "growx, wmin 420, wmax 620");
        add(centerWrapper, BorderLayout.CENTER);

        // Button
        JButton continueButton = new JButton("Continue", FontIcon.of(MaterialDesignA.ARROW_RIGHT, 18, ThemeManager.accentColor()));
        continueButton.setHorizontalTextPosition(SwingConstants.LEADING);
        continueButton.setIconTextGap(8);
        continueButton.setPreferredSize(new Dimension(180, 42));

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(continueButton);

        roleComboBox.addActionListener(e ->{
            if (roleComboBox.getSelectedItem() == null || !roleComboBox.getSelectedItem().equals("Student")){
                salaryLabel.setVisible(true);
                debtLabel.setVisible(true);
                debtSpinner.setVisible(true);
                salaryLabel.setText("Annual Salary:");
            }else{
                salaryLabel.setText("sfe payment:");
                debtLabel.setVisible(false);
                debtSpinner.setVisible(false);
            }
            form.revalidate();
            form.repaint();
        });

        add(buttonPanel, BorderLayout.SOUTH);

        continueButton.addActionListener(e -> continue_());

    }

    private JPanel getHeader() {
        Font titleFont = new Font("SansSerif", Font.BOLD, 26);

        JLabel title = new JLabel("Welcome to Finance Tracker");
        title.setFont(titleFont);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel formTitle = new JLabel("Create a New Profile");
        formTitle.setFont(new Font("SansSerif", Font.PLAIN, 18));
        formTitle.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 4));
        titles.add(title);
        titles.add(formTitle);

        JButton themeToggle = ThemeManager.createToggleButton(() -> {
            frame.setContentPane(new CreateProfilePanel(frame));
            frame.revalidate();
            frame.repaint();
        });
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.add(themeToggle);

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.add(topBar, BorderLayout.NORTH);
        header.add(titles, BorderLayout.CENTER);
        return header;
    }

    private void continue_(){
        String name = nameField.getText().trim();
        if(name.isEmpty() || name.length() > 2253){ // longest name currently is 2253.
            return;
        }
        Object objRole = roleComboBox.getSelectedItem();
        String role;
        if(objRole == null){
            role = "Employed";
        }else{
            role = objRole.toString();
        }
        BigDecimal debt = Money.of((double) debtSpinner.getValue());
        BigDecimal salary = Money.of((double) salarySpinner.getValue());
        try {
            if (role.equals("Student")) {
                DatabaseHelper.createNewUser(name, role, Money.ZERO, Money.ZERO);
                DatabaseHelper.addTransaction(salary, "Student Loan Payment",
                        "First student loan payment", LocalDateTime.now().toString(),
                        Objects.requireNonNull(DatabaseHelper.getProfile()).getId(), "Income");
            } else {
                DatabaseHelper.createNewUser(name, role, debt, salary);
            }
        }catch(IllegalSQLMethodException e){
            log.error("Failed to create profile for '{}'", name, e);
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

        JLabel nameLabel = new JLabel("Name:");
        nameLabel.setFont(formFont);

        nameField = new JTextField();
        nameField.setFont(formFont);
        nameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Enter your name");
        nameField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JLabel roleLabel = new JLabel("Status:");
        roleLabel.setFont(formFont);

        roleComboBox = new JComboBox<>(new String[]{"Employed", "Student"});
        roleComboBox.setFont(formFont);

        debtLabel = new JLabel("Debt:");
        debtLabel.setFont(formFont);

        debtSpinner = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000000.0, 1000.0));
        debtSpinner.setFont(formFont);

        salaryLabel = new JLabel("Annual Salary:");
        salaryLabel.setFont(formFont);

        salarySpinner = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000000.0, 1000.0));
        salarySpinner.setFont(formFont);

        form.add(nameLabel);
        form.add(nameField, "h 36!");
        form.add(roleLabel);
        form.add(roleComboBox, "h 36!");
        form.add(debtLabel);
        form.add(debtSpinner, "h 36!");
        form.add(salaryLabel);
        form.add(salarySpinner, "h 36!");

        return form;
    }

}
