package com.financetracker;


import com.financetracker.errors.IllegalSQLMethodException;
import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;

public class EditProfilePanel extends JPanel {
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
            e.printMessage();
            return;
        }

        setLayout(new BorderLayout(0, 20));
        setBorder(BorderFactory.createEmptyBorder(25, 40, 25, 40));

        Font buttonFont = new Font("Arial", Font.PLAIN, 16);
        Font titleFont = new Font("Arial", Font.BOLD, 30);

        assert profile != null;
        JLabel title = new JLabel("Edit Profile " + profile.getName());
        title.setFont(titleFont);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        add(BorderLayout.NORTH, title);

        JPanel form = getForm();
        add(BorderLayout.CENTER, form);

        JButton cancelButton = new JButton("Cancel", FontIcon.of(MaterialDesignC.CLOSE, 18, new Color(180, 50, 50)));
        cancelButton.setFont(buttonFont);
        cancelButton.setIconTextGap(8);

        JButton editProfileButton = new JButton("Save Profile", FontIcon.of(MaterialDesignC.CONTENT_SAVE, 18, new Color(25, 118, 210)));
        editProfileButton.setFont(buttonFont);
        editProfileButton.setIconTextGap(8);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 40, 0));
        buttonPanel.add(cancelButton);
        buttonPanel.add(editProfileButton);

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

        add(buttonPanel, BorderLayout.SOUTH);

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
                        ex.printMessage();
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
            e.printMessage();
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
        JPanel form = new JPanel(new MigLayout("wrap 2, fillx, hidemode 3, insets 25 30 25 30, gap 12 14", "[right][grow, fill]"));
        form.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        Font formFont = new Font("Arial", Font.PLAIN, 14);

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
        form.add(nameField);
        form.add(statusLabel);
        form.add(newRoleComboBox);
        form.add(debtLabel);
        form.add(debtSpinner);
        form.add(salaryLabel);
        form.add(salarySpinner);
        form.add(transactionsLabel);
        form.add(deleteTransactionsCheckBox);

        return form;
    }

}
