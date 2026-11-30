package com.financetracker;


import com.financetracker.errors.IllegalSQLMethodException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.net.URL;


public class Main{
    static {
        // Configure Logback's log directory before any logger initializes
        System.setProperty("financetracker.log.dir", AppPaths.getLogsDir().toAbsolutePath().toString());
    }

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        // Apply FlatLaf matching the user's OS light/dark setting before creating Swing components
        ThemeManager.applySystemDefault();

        // Initialize SQLite Database
        if(!DatabaseHelper.initializeDatabase()){
            return;
        }

        // Open Swing GUI safely on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame();
            frame.setTitle("Finance Tracker");
            frame.setSize(960, 680);
            frame.setMinimumSize(new Dimension(720, 540));
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);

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
                log.error("Failed to determine initial screen on startup", e);
            }
        });
    }
}
