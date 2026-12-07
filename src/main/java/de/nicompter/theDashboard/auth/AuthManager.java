package de.nicompter.theDashboard.auth;

import de.nicompter.theDashboard.config.DashboardConfig;
import de.nicompter.theDashboard.http.HttpError;
import de.nicompter.theDashboard.server.ServerAccess;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Anmeldung mit Passwort (gespeichert als PBKDF2-Hash), danach zufällige Sitzungs-Tokens mit Ablaufzeit.
 * Fehlversuche werden pro IP gezählt; nach 5 Fehlversuchen wird die IP zunehmend länger gesperrt.
 */
public final class AuthManager {
    public static final int MIN_PASSWORD_LENGTH = 8;
    private static final int FREE_ATTEMPTS = 5;
    private static final long BASE_LOCK_MS = 30_000;
    private static final long MAX_LOCK_MS = 15 * 60_000;
    private static final int MAX_SESSIONS = 50;

    public static final class Session {
        private final String token;
        private volatile long expiresAt;
        private volatile boolean mustChangePassword;

        Session(String token, long expiresAt, boolean mustChangePassword) {
            this.token = token;
            this.expiresAt = expiresAt;
            this.mustChangePassword = mustChangePassword;
        }

        public String token() { return token; }
        public boolean mustChangePassword() { return mustChangePassword; }
    }

    private static final class Attempts {
        int failures;
        long lockedUntil;
        long lastFailure;
    }

    private final DashboardConfig config;
    private final ServerAccess server;
    private final Logger log;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private volatile String passwordHash;
    private volatile boolean mustChange;

    public AuthManager(DashboardConfig config, ServerAccess server, Logger log) {
        this.config = config;
        this.server = server;
        this.log = log;
    }

    /**
     * Beim Start auf dem Main-Thread aufrufen. Übernimmt ein Klartext-Passwort aus der Config als Hash
     * oder erzeugt beim ersten Start ein zufälliges Passwort.
     * @return das neu erzeugte Passwort, falls eins erzeugt wurde, sonst null
     */
    public String initialize() {
        String plain = config.getPlainPassword();
        if (!plain.isEmpty()) {
            config.storePassword(PasswordHasher.hash(plain), false);
            log.info("Passwort aus der config.yml übernommen und als Hash gespeichert.");
        } else if (config.getPasswordHash().isEmpty()) {
            String generated = PasswordHasher.randomPassword(16);
            config.storePassword(PasswordHasher.hash(generated), true);
            load();
            return generated;
        }
        load();
        return null;
    }

    private void load() {
        this.passwordHash = config.getPasswordHash();
        this.mustChange = config.isMustChangePassword();
    }

    /** Neues Zufallspasswort (Konsolenbefehl). Meldet alle Sitzungen ab. Main-Thread. */
    public String resetPassword() {
        String generated = PasswordHasher.randomPassword(16);
        config.storePassword(PasswordHasher.hash(generated), true);
        load();
        sessions.clear();
        attempts.clear();
        return generated;
    }

    public Session login(String ip, String password) throws HttpError {
        long now = System.currentTimeMillis();
        if (attempts.size() > 10_000) purgeExpired();
        Attempts a = attempts.computeIfAbsent(ip, k -> new Attempts());
        synchronized (a) {
            if (a.lockedUntil > now) {
                int secs = (int) Math.ceil((a.lockedUntil - now) / 1000.0);
                throw new HttpError(429, "rate_limited", "Zu viele Fehlversuche, bitte " + secs + " s warten", secs);
            }
            if (!PasswordHasher.verify(password, passwordHash)) {
                a.failures++;
                a.lastFailure = now;
                if (a.failures >= FREE_ATTEMPTS) {
                    int over = a.failures - FREE_ATTEMPTS;
                    a.lockedUntil = now + Math.min(MAX_LOCK_MS, BASE_LOCK_MS << Math.min(over, 10));
                    log.warning("Dashboard: " + a.failures + " fehlgeschlagene Logins von " + ip + ", IP vorübergehend gesperrt.");
                }
                throw new HttpError(401, "wrong_password", "Falsches Passwort");
            }
            attempts.remove(ip);
        }
        return createSession(mustChange);
    }

    private Session createSession(boolean mustChangePassword) {
        purgeExpired();
        if (sessions.size() >= MAX_SESSIONS) {
            sessions.values().stream()
                    .min((x, y) -> Long.compare(x.expiresAt, y.expiresAt))
                    .ifPresent(s -> sessions.remove(s.token));
        }
        Session s = new Session(PasswordHasher.randomToken(),
                System.currentTimeMillis() + config.getSessionMillis(), mustChangePassword);
        sessions.put(s.token, s);
        return s;
    }

    /** Prüft den Authorization-Header ("Bearer <token>") und verlängert die Sitzung. */
    public Session authenticate(String header) {
        if (header == null || !header.startsWith("Bearer ")) return null;
        Session s = sessions.get(header.substring(7).trim());
        if (s == null) return null;
        long now = System.currentTimeMillis();
        if (s.expiresAt < now) {
            sessions.remove(s.token);
            return null;
        }
        s.expiresAt = now + config.getSessionMillis();
        return s;
    }

    public void logout(Session s) {
        if (s != null) sessions.remove(s.token);
    }

    /**
     * Ändert das Passwort. Das aktuelle Passwort ist nötig, außer bei der Pflichtänderung nach dem ersten Login.
     * Alle anderen Sitzungen werden abgemeldet; zurück kommt eine neue Sitzung.
     */
    public Session changePassword(Session current, String currentPassword, String newPassword) throws Exception {
        if (!current.mustChangePassword && !PasswordHasher.verify(currentPassword == null ? "" : currentPassword, passwordHash)) {
            throw new HttpError(403, "wrong_password", "Aktuelles Passwort ist falsch");
        }
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new HttpError(400, "password_too_short", "Mindestens " + MIN_PASSWORD_LENGTH + " Zeichen");
        }
        if (PasswordHasher.verify(newPassword, passwordHash)) {
            throw new HttpError(400, "password_unchanged", "Das neue Passwort muss sich vom alten unterscheiden");
        }
        String hash = PasswordHasher.hash(newPassword);
        server.sync(() -> {
            config.storePassword(hash, false);
            return null;
        });
        load();
        sessions.clear();
        log.info("Dashboard-Passwort wurde über die Weboberfläche geändert.");
        return createSession(false);
    }

    private void purgeExpired() {
        long now = System.currentTimeMillis();
        sessions.values().removeIf(s -> s.expiresAt < now);
        // Fehlversuche verfallen eine Stunde nach dem letzten Versuch
        attempts.values().removeIf(a -> a.lockedUntil < now && a.lastFailure < now - 3_600_000L);
    }
}
