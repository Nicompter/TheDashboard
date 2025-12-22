package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.TheDashboard;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import org.bukkit.Bukkit;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.logging.Level;

public final class PlayersRoutes {
    private PlayersRoutes() {}

    public static void register(RouteRegistry routes, TheDashboard plugin) {
        routes.put("/players", session -> {
            JSONArray players = new JSONArray();
            Bukkit.getOnlinePlayers().forEach(p -> {
                JSONObject obj = new JSONObject();
                obj.put("name", p.getName());
                obj.put("op", p.isOp());
                players.put(obj);
            });
            return RouteHandler.HandlerResult.ok("application/json", players.toString());
        });

        routes.put("/banned", session -> {
            @SuppressWarnings("deprecation")
            org.bukkit.BanList<?> banList = Bukkit.getBanList(org.bukkit.BanList.Type.PROFILE);
            JSONArray arr = new JSONArray();
            try {
                for (org.bukkit.BanEntry<?> be : banList.getEntries()) {
                    JSONObject o = new JSONObject();
                    Object target = be.getBanTarget();
                    String tName;
                    if (target instanceof com.destroystokyo.paper.profile.PlayerProfile pp) tName = pp.getName();
                    else tName = String.valueOf(target);

                    o.put("name", tName == null ? JSONObject.NULL : tName);
                    try {
                        java.util.Date created = be.getCreated();
                        o.put("created", created.getTime());
                    } catch (Exception ignored) {
                        o.put("created", JSONObject.NULL);
                    }
                    try {
                        java.util.Date exp = be.getExpiration();
                        if (exp != null) o.put("expires", exp.getTime());
                        else o.put("expires", JSONObject.NULL);
                    } catch (Exception ignored) {
                        o.put("expires", JSONObject.NULL);
                    }

                    o.put("reason", be.getReason() == null ? JSONObject.NULL : be.getReason());
                    o.put("source", be.getSource());
                    arr.put(o);
                }
            } catch (Exception ignored) {
                plugin.getLogger().log(Level.WARNING, "Error while reading ban list", ignored);
            }
            return RouteHandler.HandlerResult.ok("application/json", arr.toString());
        });
    }
}
