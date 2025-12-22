package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.config.DashboardConfig;
import fi.iki.elonen.NanoHTTPD;

public final class AuthState {
    private final DashboardConfig config;
    private volatile String password;

    public AuthState(DashboardConfig config) {
        this.config = config;
        this.password = config.getPassword();
    }

    public boolean isDefaultPassword() {
        return config.isDefaultPassword(password);
    }

    public String getLanguage() {
        return config.getLanguage();
    }

    public void setLanguage(String lang) {
        config.setLanguage(lang);
    }

    public synchronized void setPassword(String newPassword) {
        password = newPassword;
        config.setPassword(newPassword);
    }

    public boolean isAuthorized(NanoHTTPD.IHTTPSession session) {
        String authHeader = session.getHeaders().get("authorization");
        return authHeader != null && authHeader.equals("Bearer " + password);
    }
}
