package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.config.DashboardConfig;
import de.nicompter.theDashboard.web.http.RequestUtils;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import fi.iki.elonen.NanoHTTPD;
import org.json.JSONObject;

public final class AuthRoutes {
    private AuthRoutes() {}

    public static void register(RouteRegistry routes, AuthState auth) {
        routes.put("/auth/status", session -> {
            JSONObject obj = new JSONObject();
            obj.put("default", auth.isDefaultPassword());
            obj.put("language", auth.getLanguage());
            return RouteHandler.HandlerResult.ok("application/json", obj.toString());
        });

        routes.put("/auth/set-password", session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED, "text/plain", "Method Not Allowed");
            }
            if (!auth.isDefaultPassword()) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.FORBIDDEN, "text/plain", "Not allowed");
            }

            String body = RequestUtils.readBody(session);
            String newPw = RequestUtils.extractField(body, session, "newPassword");
            String newLang = RequestUtils.extractField(body, session, "language");

            if (newPw == null || newPw.isBlank()) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Missing newPassword");
            }
            if (DashboardConfig.DEFAULT_PASSWORD.equals(newPw)) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "newPassword must not be default");
            }
            if (newLang != null && !newLang.isBlank()) {
                auth.setLanguage(newLang);
            }

            auth.setPassword(newPw);
            return RouteHandler.HandlerResult.ok("text/plain", "OK");
        });
    }
}
