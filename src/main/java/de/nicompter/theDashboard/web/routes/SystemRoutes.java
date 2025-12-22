package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.TheDashboard;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import fi.iki.elonen.NanoHTTPD;
import org.bukkit.Bukkit;

public final class SystemRoutes {
    private SystemRoutes() {
    }

    public static void register(RouteRegistry routes, TheDashboard plugin) {
        routes.put("/stop", session -> {
            Bukkit.shutdown();
            return RouteHandler.HandlerResult.ok("text/plain", "Server is shutting down...");
        });

        routes.put("/restart", session -> {
            try {
                Bukkit.restart();
                return RouteHandler.HandlerResult.ok("text/plain", "Server is restarting...");
            } catch (Throwable t) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.INTERNAL_ERROR, "text/plain",
                        "Restart failed: " + t.getMessage());
            }
        });
    }
}
