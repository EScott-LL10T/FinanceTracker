package com.financetracker;


import com.financetracker.errors.IllegalSQLMethodException;
import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.swing.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;

public class EditProfilePanel extends JPanel {
    private static final Logger log = LoggerFactory.getLogger(EditProfilePanel.class);
    private final JFrame frame;
    private Profile profile;
    private JCheckBox deleteTransactionsCheckBox;
    private JTextField nameField;
    private JComboBox<String> newRoleComboBox;
    private JSpinner debtSpinner;
    private JSpinner salarySpinner;

    private JLabel debtLabel;
    private JLabel salaryLabel;

    public EditProfilePanel(JFrame frame, MainPanel mainPanel){
        this.frame = frame;
        try {
            this.profile = DatabaseHelper.getProfile();
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to load profile for editing", e);
            return;
        }

        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(24, 40, 30, 40));

        Font buttonFont = new Font("Arial", Font.PLAIN, 16);
        Font titleFont = new Font("Arial", Font.BOLD, 28);

        assert profile != null;
        JLabel title = new JLabel("Edit Profile - " + profile.getName());
        title.setFont(titleFont);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        JButton themeToggle = ThemeManager.createToggleButton(() -> {
            frame.setContentPane(new EditProfilePanel(frame, new MainPanel(frame)));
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
        JPanel centerWrapper = new JPanel(new MigLayout("fill, insets 0", "[grow, center]", "[grow, center]"));
        centerWrapper.add(form, "growx, wmin 420, wmax 620");
        add(BorderLayout.CENTER, centerWrapper);

        JButton cancelButton = new JButton("Cancel", FontIcon.of(MaterialDesignC.CLOSE, 18, ThemeManager.dangerColor()));
        cancelButton.setFont(buttonFont);
        cancelButton.setIconTextGap(8);

        JButton editProfileButton = new JButton("Save Profile", FontIcon.of(MaterialDesignC.CONTENT_SAVE, 18, ThemeManager.accentColor()));
        editProfileButton.setFont(buttonFont);
        editProfileButton.setIconTextGap(8);

        JPanel buttonRow = new JPanel(new GridLayout(1, 2, 24, 0));
        buttonRow.add(cancelButton);
        buttonRow.add(editProfileButton);

        JPanel buttonWrapper = new JPanel(new MigLayout("fillx, insets 0", "[grow, center]"));
        buttonWrapper.add(buttonRow, "growx, wmin 420, wmax 620, h 42!");

        newRoleComboBox.addActionListener(e ->{
            if (newRoleComboBox.getSelectedItem() == null || !newRoleComboBox.getSelectedItem().equals("Student")){
                salaryLabel.setVisible(true);
                debtLabel.setVisible(true);
                debtSpinner.setVisible(true);
                salaryLabel.setText("Annual Salary:");
            }else{
                salaryLabel.setText("Student finance payment:");
                debtLabel.setVisible(false);
                debtSpinner.setVisible(false);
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

        editProfileButton.addActionListener(e -> {
            String message = "Are you sure you want to update your profile?";
            boolean deleteTransactions = deleteTransactionsCheckBox.isSelected();
            String role = getRole();
            boolean employedToStudent = checkEmployedToStudent(role);
            boolean studentToEmployed = checkStudentToEmployed(role);

            if(employedToStudent){
                message = message + "\nAre you sure you want to move from employed to student.\nAll your transaction " +
                        "history will be deleted!";
            }else if(studentToEmployed){
                message = message + "\nAre you sure you want to move from student to employed.\nAll your transaction " +
                        "history will be deleted!";
            }
            else if(deleteTransactions){
                message = message + "\nAll your transaction history will be deleted!";
            }

            int result = JOptionPane.showConfirmDialog(
                    frame,
                    message,
                    "Confirm Profile Update",
                    JOptionPane.YES_NO_OPTION
            );

            if (result == JOptionPane.YES_OPTION) {

                editProfile();

                if (deleteTransactions || studentToEmployed || employedToStudent) {
                    try {
                        DatabaseHelper.deleteTransactions(profile.getId());
                    }catch(IllegalSQLMethodException ex){
                        log.error("Failed to delete transactions for profile id={}", profile.getId(), ex);
                        return;
                    }
                }
                MainPanel newPanel = new MainPanel(frame);
                frame.setContentPane(newPanel);
                frame.revalidate();
                frame.repaint();
            }
        });
    }

    private boolean checkStudentToEmployed(String role){
        return role.equals("Employed") && profile.getRole().equals("Student");
    }

    private boolean checkEmployedToStudent(String role){
        return role.equals("Student") && profile.getRole().equals("Employed");
    }

    private void editProfile(){
        int id = profile.getId();
        String name = nameField.getText().trim();
        if(name.isEmpty() || name.length() > 2253){ // longest name currently is 2253.
            return;
        }
        String role = getRole();

        BigDecimal debt = Money.of((double) debtSpinner.getValue());
        BigDecimal salary = Money.of((double) salarySpinner.getValue());

        try {
            DatabaseHelper.updateProfile(id,name, role, debt, salary);
        } catch (IllegalSQLMethodException e) {
            log.error("Failed to update profile id={}", id, e);
            return;
        }


        frame.setContentPane(new MainPanel(frame));
        frame.revalidate();
        frame.repaint();
    }

    private String getRole(){
        Object objRole = newRoleComboBox.getSelectedItem();
        String role;
        if(objRole == null){
            role = profile.getRole();
        }else{
            role = objRole.toString();
        }
        return role;
    }

    private JPanel getForm(){
        JPanel form = new JPanel(new MigLayout("wrap 2, fillx, hidemode 3, insets 28 32 28 32, gap 14 16", "[right, pref!][grow, fill]"));
        form.setBorder(BorderFactory.createLineBorder(ThemeManager.borderColor()));

        Font formFont = new Font("Arial", Font.PLAIN, 15);

        JLabel nameLabel = new JLabel("Name:");
        nameLabel.setFont(formFont);

        nameField = new JTextField(profile.getName());
        nameField.setFont(formFont);
        nameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Enter your name");
        nameField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JLabel statusLabel = new JLabel("Status:");
        statusLabel.setFont(formFont);

        if(profile.getRole().equals("Employed")){
            newRoleComboBox = new JComboBox<>(new String[]{"Employed", "Student"});
        }else {
            newRoleComboBox = new JComboBox<>(new String[]{"Student", "Employed"});
        }
        newRoleComboBox.setFont(formFont);

        debtLabel = new JLabel("Debt:");
        debtLabel.setFont(formFont);

        debtSpinner = new JSpinner(new SpinnerNumberModel(profile.getDebt().doubleValue(), 0.0, 10000000.0, 1000.0));
        debtSpinner.setFont(formFont);

        salaryLabel = new JLabel("Annual Salary:");
        salaryLabel.setFont(formFont);

        salarySpinner = new JSpinner(new SpinnerNumberModel(profile.getSalary().doubleValue(), 0.0, 10000000.0, 1000.0));
        salarySpinner.setFont(formFont);

        JLabel transactionsLabel = new JLabel("Transactions:");
        transactionsLabel.setFont(formFont);

        deleteTransactionsCheckBox = new JCheckBox("Delete all transactions");
        deleteTransactionsCheckBox.setFont(formFont);

        if(profile.getRole().equals("Student")){
            salaryLabel.setText("Student finance payment:");
            debtLabel.setVisible(false);
            debtSpinner.setVisible(false);
        }

        form.add(nameLabel);
        form.add(nameField, "h 36!");
        form.add(statusLabel);
        form.add(newRoleComboBox, "h 36!");
        form.add(debtLabel);
        form.add(debtSpinner, "h 36!");
        form.add(salaryLabel);
        form.add(salarySpinner, "h 36!");
        form.add(transactionsLabel);
        form.add(deleteTransactionsCheckBox, "h 32!");

        return form;
    }

}
