package com.financetracker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Resolves fixed per-user storage paths for the SQLite database and log files so the
 * application works regardless of the working directory it is launched from.
 */
public final class AppPaths {

    private static final String APP_DIR_NAME = "FinanceTracker";

    private AppPaths() {
    }

    /** Returns the per-user application data directory, creating it if needed. */
    public static Path getDataDir() {
        Path baseDir = resolveBaseDir();
        Path appDir = baseDir.resolve(APP_DIR_NAME);
        try {
            Files.createDirectories(appDir);
        } catch (IOException e) {
            // Fall back to the user's home directory if the platform data dir is not writable
            Path fallback = Path.of(System.getProperty("user.home", "."), APP_DIR_NAME);
            try {
                Files.createDirectories(fallback);
            } catch (IOException ignored) {
                // Handled when database/log files are opened
            }
            return fallback;
        }
        return appDir;
    }

    public static Path getDatabasePath() {
        return getDataDir().resolve("finance.db");
    }

    public static String getDatabaseUrl() {
        return "jdbc:sqlite:" + getDatabasePath().toAbsolutePath();
    }

    public static Path getLogsDir() {
        Path logsDir = getDataDir().resolve("logs");
        try {
            Files.createDirectories(logsDir);
        } catch (IOException ignored) {
            // Logback will attempt creation if needed
        }
        return logsDir;
    }

    private static Path resolveBaseDir() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            String localAppData = System.getenv("LOCALAPPDATA");
            if (localAppData != null && !localAppData.isBlank()) {
                return Path.of(localAppData);
            }
        } else if (os.contains("mac")) {
            return Path.of(System.getProperty("user.home"), "Library", "Application Support");
        } else {
            String xdgData = System.getenv("XDG_DATA_HOME");
            if (xdgData != null && !xdgData.isBlank()) {
                return Path.of(xdgData);
            }
            return Path.of(System.getProperty("user.home"), ".local", "share");
        }
        return Path.of(System.getProperty("user.home", "."));
    }
}
