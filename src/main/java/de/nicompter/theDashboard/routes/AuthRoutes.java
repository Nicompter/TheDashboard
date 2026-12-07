package de.nicompter.theDashboard.routes;

import de.nicompter.theDashboard.auth.AuthManager;
import de.nicompter.theDashboard.config.DashboardConfig;
import de.nicompter.theDashboard.http.Response;
import de.nicompter.theDashboard.http.Router;
import de.nicompter.theDashboard.server.ServerAccess;
import org.json.JSONObject;

public final class AuthRoutes {
    private AuthRoutes() {}

    public static void register(Router router, AuthManager auth, DashboardConfig config, ServerAccess server) {
        router.publicGet("/auth/status", req -> Response.json(new JSONObject()
                .put("language", config.getLanguage())
                .put("minPasswordLength", AuthManager.MIN_PASSWORD_LENGTH)));

        router.publicPost("/auth/login", req -> {
            String password = req.optString("password");
            AuthManager.Session s = auth.login(req.clientIp(), password == null ? "" : password);
            return Response.json(sessionJson(s));
        });

        router.post("/auth/logout", req -> {
            auth.logout(req.session());
            return Response.ok();
        });

        router.post("/auth/change-password", req -> {
            String language = req.optString("language");
            AuthManager.Session s = auth.changePassword(req.session(),
                    req.optString("currentPassword"), req.json().optString("newPassword", ""));
            if (language != null && !language.isBlank()) {
                server.sync(() -> {
                    config.setLanguage(language);
                    return null;
                });
            }
            return Response.json(sessionJson(s));
        });

        router.post("/settings/language", req -> {
            String language = req.requireString("language");
            server.sync(() -> {
                config.setLanguage(language);
                return null;
            });
            return Response.json(new JSONObject().put("language", config.getLanguage()));
        });
    }

    private static JSONObject sessionJson(AuthManager.Session s) {
        return new JSONObject().put("token", s.token()).put("mustChangePassword", s.mustChangePassword());
    }
}
