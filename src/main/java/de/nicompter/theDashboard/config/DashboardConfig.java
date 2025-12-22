package de.nicompter.theDashboard.config;

import de.nicompter.theDashboard.TheDashboard;

import java.util.logging.Level;

public final class DashboardConfig {
    public static final int DEFAULT_PORT = 4646;
    public static final String DEFAULT_PASSWORD = "YOUR_SECURE_PASSWORD";
    public static final String DEFAULT_LANGUAGE = "de";

    private static final String KEY_PORT = "webserver.port";
    private static final String KEY_PASSWORD = "webserver.password";
    private static final String KEY_LANGUAGE = "webserver.language";

    private final TheDashboard plugin;

    public DashboardConfig(TheDashboard plugin) {
        this.plugin = plugin;
    }

    public int getPort() {
        return plugin.getConfig().getInt(KEY_PORT, DEFAULT_PORT);
    }

    public String getPassword() {
        return plugin.getConfig().getString(KEY_PASSWORD, DEFAULT_PASSWORD);
    }

    public boolean isDefaultPassword(String password) {
        return DEFAULT_PASSWORD.equals(password);
    }

    public synchronized void setPassword(String newPassword) {
        try {
            plugin.getConfig().set(KEY_PASSWORD, newPassword);
            plugin.saveConfig();
            plugin.getLogger().info("Dashboard password updated and saved.");
        } catch (Exception ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not persist new password", ex);
        }
    }

    public String getLanguage() {
        String lang;
        try {
            lang = plugin.getConfig().getString(KEY_LANGUAGE, DEFAULT_LANGUAGE);
        } catch (Exception ex) {
            lang = DEFAULT_LANGUAGE;
        }
        return normalizeLanguage(lang);
    }

    public synchronized void setLanguage(String lang) {
        String normalized = normalizeLanguage(lang);
        try {
            plugin.getConfig().set(KEY_LANGUAGE, normalized);
            plugin.saveConfig();
            plugin.getLogger().info("Dashboard language updated to " + normalized + ".");
        } catch (Exception ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not persist new language", ex);
        }
    }

    public static String normalizeLanguage(String lang) {
        return ("en".equalsIgnoreCase(lang)) ? "en" : "de";
    }
}
