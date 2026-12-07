package de.nicompter.theDashboard.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Typisierter Zugriff auf die config.yml.
 * Werte, die sich zur Laufzeit ändern (Passwort-Hash, Sprache), werden gespeichert;
 * schreibende Methoden müssen auf dem Main-Thread aufgerufen werden.
 */
public final class DashboardConfig {
    public static final String LEGACY_DEFAULT_PASSWORD = "YOUR_SECURE_PASSWORD";

    private static final String KEY_PORT = "webserver.port";
    private static final String KEY_BIND = "webserver.bind";
    private static final String KEY_TRUST_PROXY = "webserver.trust-proxy";
    private static final String KEY_PASSWORD = "webserver.password";
    private static final String KEY_PASSWORD_HASH = "webserver.password-hash";
    private static final String KEY_MUST_CHANGE = "webserver.must-change-password";
    private static final String KEY_SESSION_HOURS = "webserver.session-hours";
    private static final String KEY_LANGUAGE = "webserver.language";
    private static final String KEY_LOG_FILE = "webserver.log-file";

    private final JavaPlugin plugin;
    private volatile String language;

    public DashboardConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        this.language = normalizeLanguage(cfg().getString(KEY_LANGUAGE, "de"));
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    public int getPort() {
        return cfg().getInt(KEY_PORT, 4646);
    }

    public String getBindAddress() {
        String b = cfg().getString(KEY_BIND, "0.0.0.0");
        return (b == null || b.isBlank()) ? "0.0.0.0" : b.trim();
    }

    public boolean isTrustProxy() {
        return cfg().getBoolean(KEY_TRUST_PROXY, false);
    }

    public long getSessionMillis() {
        int hours = Math.max(1, cfg().getInt(KEY_SESSION_HOURS, 12));
        return hours * 3_600_000L;
    }

    public String getLogFileOverride() {
        String s = cfg().getString(KEY_LOG_FILE, "");
        return s == null ? "" : s.trim();
    }

    /** Klartext-Passwort aus der Config (zum Setzen/Migrieren), sonst leer. */
    public String getPlainPassword() {
        String s = cfg().getString(KEY_PASSWORD, "");
        if (s == null || s.isBlank() || LEGACY_DEFAULT_PASSWORD.equals(s)) return "";
        return s;
    }

    public String getPasswordHash() {
        String s = cfg().getString(KEY_PASSWORD_HASH, "");
        return s == null ? "" : s;
    }

    public boolean isMustChangePassword() {
        return cfg().getBoolean(KEY_MUST_CHANGE, false);
    }

    public void storePassword(String hash, boolean mustChange) {
        cfg().set(KEY_PASSWORD, "");
        cfg().set(KEY_PASSWORD_HASH, hash);
        cfg().set(KEY_MUST_CHANGE, mustChange);
        plugin.saveConfig();
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String lang) {
        this.language = normalizeLanguage(lang);
        cfg().set(KEY_LANGUAGE, this.language);
        plugin.saveConfig();
    }

    public static String normalizeLanguage(String lang) {
        return "en".equalsIgnoreCase(lang == null ? "" : lang.trim()) ? "en" : "de";
    }
}
