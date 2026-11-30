package com.financetracker;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.extras.FlatAnimatedLafChange;
import org.kordamp.ikonli.materialdesign2.MaterialDesignW;
import org.kordamp.ikonli.swing.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;

/**
 * Manages Light/Dark FlatLaf themes, including detecting the OS default theme at launch
 * and providing theme-aware colors and a reusable toggle button.
 */
public final class ThemeManager {
    private static final Logger log = LoggerFactory.getLogger(ThemeManager.class);

    private ThemeManager() {
    }

    /** Detects the OS appearance setting and applies the matching FlatLaf theme. */
    public static void applySystemDefault() {
        applyTheme(isSystemDarkMode(), false);
    }

    public static boolean isDark() {
        return FlatLaf.isLafDark();
    }

    /** Switches between Light and Dark mode with an optional smooth FlatLaf animation. */
    public static void applyTheme(boolean dark, boolean animate) {
        if (animate) {
            FlatAnimatedLafChange.showSnapshot();
        }

        if (dark) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        applyGlobalDefaults();

        if (animate) {
            FlatLaf.updateUI();
            FlatAnimatedLafChange.hideSnapshotWithAnimation();
        }
    }

    public static void toggle(Runnable afterToggle) {
        applyTheme(!isDark(), true);
        if (afterToggle != null) {
            afterToggle.run();
        }
    }

    /** Creates a button that toggles between Light and Dark mode and refreshes the active view. */
    public static JButton createToggleButton(Runnable afterToggle) {
        JButton button = new JButton();
        button.setFocusPainted(false);
        updateToggleButton(button);
        button.addActionListener(e -> {
            toggle(afterToggle);
            updateToggleButton(button);
        });
        return button;
    }

    public static void updateToggleButton(JButton button) {
        boolean dark = isDark();
        button.setText(dark ? "Light Mode" : "Dark Mode");
        button.setToolTipText(dark ? "Switch to Light Mode" : "Switch to Dark Mode");
        button.setIcon(FontIcon.of(
                dark ? MaterialDesignW.WEATHER_SUNNY : MaterialDesignW.WEATHER_NIGHT,
                16,
                dark ? new Color(255, 202, 40) : new Color(63, 81, 181)
        ));
        button.setIconTextGap(6);
    }

    public static Color iconColor() {
        Color fg = UIManager.getColor("Label.foreground");
        return fg != null ? fg : (isDark() ? Color.LIGHT_GRAY : new Color(60, 63, 65));
    }

    public static Color accentColor() {
        return isDark() ? new Color(100, 181, 246) : new Color(25, 118, 210);
    }

    public static Color dangerColor() {
        return isDark() ? new Color(239, 83, 80) : new Color(180, 50, 50);
    }

    public static Color borderColor() {
        Color border = UIManager.getColor("Component.borderColor");
        return border != null ? border : (isDark() ? new Color(78, 82, 84) : Color.LIGHT_GRAY);
    }

    private static void applyGlobalDefaults() {
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);
    }

    /**
     * Checks the current OS dark-mode preference (Windows registry, macOS defaults, or GNOME gsettings).
     * Falls back to light mode (false) if detection is unavailable.
     */
    static boolean isSystemDarkMode() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (os.contains("win")) {
                String out = runCommand(
                        "reg", "query",
                        "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                        "/v", "AppsUseLightTheme"
                );
                return out.contains("0x0");
            } else if (os.contains("mac")) {
                String out = runCommand("defaults", "read", "-g", "AppleInterfaceStyle");
                return out.toLowerCase(Locale.ROOT).contains("dark");
            } else if (os.contains("nix") || os.contains("nux")) {
                String out = runCommand("settings", "get", "org.gnome.desktop.interface", "color-scheme");
                return out.toLowerCase(Locale.ROOT).contains("dark");
            }
        } catch (Exception e) {
            log.debug("Could not detect OS dark mode preference; falling back to light mode", e);
        }
        return false;
    }

    private static String runCommand(String... command) throws Exception {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
            }
        }
        process.waitFor();
        return output.toString();
    }
}
