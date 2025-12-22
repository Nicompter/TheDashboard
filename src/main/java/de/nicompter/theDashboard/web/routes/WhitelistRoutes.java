package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.TheDashboard;
import de.nicompter.theDashboard.web.http.RequestUtils;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import fi.iki.elonen.NanoHTTPD;
import org.bukkit.Bukkit;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.logging.Level;

public final class WhitelistRoutes {
    private WhitelistRoutes() {
    }

    public static void register(RouteRegistry routes, TheDashboard plugin) {
        routes.put("/whitelist/status", session -> {
            boolean enabled;
            try {
                enabled = plugin.getServer().hasWhitelist();
            } catch (Throwable t) {
                enabled = false;
            }
            JSONObject obj = new JSONObject();
            obj.put("enabled", enabled);
            return RouteHandler.HandlerResult.ok("application/json", obj.toString());
        });

        routes.put("/whitelist/enable", session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED, "text/plain",
                        "Method Not Allowed");
            }
            String body = RequestUtils.readBody(session);
            String enabledStr = RequestUtils.extractField(body, session, "enabled");
            if (enabledStr == null) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain",
                        "Missing enabled");
            }
            boolean enabled = "true".equalsIgnoreCase(enabledStr) || "1".equals(enabledStr);
            Bukkit.getScheduler().runTask(plugin, () -> {
                try {
                    plugin.getServer().setWhitelist(enabled);
                } catch (Exception ex) {
                    plugin.getLogger().log(Level.WARNING, "Set whitelist failed for " + enabled, ex);
                }
            });
            return RouteHandler.HandlerResult.ok("text/plain", "OK");
        });

        routes.put("/whitelist/list", session -> {
            JSONArray arr = new JSONArray();
            try {
                for (org.bukkit.OfflinePlayer p : plugin.getServer().getWhitelistedPlayers()) {
                    String name = p.getName();
                    if (name != null && !name.isEmpty())
                        arr.put(name);
                }
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Error while reading whitelist", ex);
            }
            return RouteHandler.HandlerResult.ok("application/json", arr.toString());
        });

        routes.put("/whitelist/add",
                namePostRoute(plugin, "Whitelist add", name -> Bukkit.getOfflinePlayer(name).setWhitelisted(true)));
        routes.put("/whitelist/remove",
                namePostRoute(plugin, "Whitelist remove", name -> Bukkit.getOfflinePlayer(name).setWhitelisted(false)));
    }

    private static RouteHandler namePostRoute(TheDashboard plugin, String actionName,
            java.util.function.Consumer<String> action) {
        return session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED, "text/plain",
                        "Method Not Allowed");
            }
            String body = RequestUtils.readBody(session);
            String name = RequestUtils.extractField(body, session, "name");
            if (name == null || name.isEmpty()) {
                return new RouteHandler.HandlerResult(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain",
                        "Missing name");
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                try {
                    action.accept(name);
                } catch (Exception ex) {
                    plugin.getLogger().log(Level.WARNING, actionName + " failed for " + name, ex);
                }
            });
            return RouteHandler.HandlerResult.ok("text/plain", "OK");
        };
    }
}
