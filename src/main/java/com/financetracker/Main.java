package com.financetracker;


import com.financetracker.errors.IllegalSQLMethodException;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.net.URL;


public class Main{
    public static void main(String[] args) {
        // Apply modern FlatLaf look and feel before creating any Swing components
        FlatLightLaf.setup();
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);

        // Initialize SQLite Database
        if(!DatabaseHelper.initializeDatabase()){
            return;
        }

        // Open Swing GUI safely on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame();
            frame.setTitle("Finance Tracker");
            frame.setSize(700, 700);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);

            URL iconURL = Main.class.getResource("/icon.png");
            if (iconURL != null) {
                ImageIcon imageIcon = new ImageIcon(iconURL);
                frame.setIconImage(imageIcon.getImage());
            }

            try {
                if(DatabaseHelper.newUser()){
                    CreateProfilePanel profilePanel = new CreateProfilePanel(frame);
                    frame.setContentPane(profilePanel);
                }else{
                    MainPanel mainPanel = new MainPanel(frame);
                    frame.setContentPane(mainPanel);
                }
                frame.setVisible(true);
            } catch (IllegalSQLMethodException e) {
                e.printMessage();
            }
        });
    }
}
