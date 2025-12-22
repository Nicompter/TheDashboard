package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.TheDashboard;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import org.bukkit.Bukkit;
import org.json.JSONArray;

import java.util.logging.Level;

public final class OperatorsRoutes {
    private OperatorsRoutes() {}

    public static void register(RouteRegistry routes, TheDashboard plugin) {
        routes.put("/ops", session -> {
            JSONArray arr = new JSONArray();
            try {
                for (org.bukkit.OfflinePlayer op : Bukkit.getOperators()) {
                    String name = op.getName();
                    if (name != null && !name.isEmpty()) arr.put(name);
                }
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Error while reading operators", ex);
            }
            return RouteHandler.HandlerResult.ok("application/json", arr.toString());
        });
    }
}
