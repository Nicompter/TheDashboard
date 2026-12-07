package de.nicompter.theDashboard.routes;

import de.nicompter.theDashboard.http.Response;
import de.nicompter.theDashboard.http.Router;
import de.nicompter.theDashboard.logs.LogService;
import de.nicompter.theDashboard.server.ServerAccess;
import io.papermc.paper.ban.BanListType;
import org.bukkit.BanEntry;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Comparator;
import java.util.Date;

/**
 * Lesende Endpunkte. /state liefert alles für das Dashboard in einer Anfrage
 * (ein einziger Sprung auf den Main-Thread statt fünf getrennter Abfragen).
 */
public final class StateRoutes {
    private StateRoutes() {}

    public static void register(Router router, ServerAccess server, LogService logs) {
        router.get("/state", req -> Response.json(server.sync(StateRoutes::collectState)));

        router.get("/logs", req -> {
            long since;
            try {
                since = Long.parseLong(req.query().getOrDefault("since", "0"));
            } catch (NumberFormatException e) {
                since = 0;
            }
            LogService.Snapshot snap = logs.since(since);
            JSONArray lines = new JSONArray();
            for (LogService.Line l : snap.lines()) lines.put(l.text());
            return Response.json(new JSONObject()
                    .put("lines", lines)
                    .put("last", snap.last())
                    .put("reset", snap.reset()));
        });
    }

    private static JSONObject collectState() {
        JSONObject o = new JSONObject();

        JSONArray players = new JSONArray();
        Bukkit.getOnlinePlayers().stream()
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .forEach(p -> players.put(new JSONObject().put("name", p.getName()).put("op", p.isOp())));
        o.put("players", players);
        o.put("maxPlayers", Bukkit.getMaxPlayers());

        JSONArray banned = new JSONArray();
        for (BanEntry<?> be : Bukkit.getBanList(BanListType.PROFILE).getEntries()) {
            if (!(be.getBanTarget() instanceof com.destroystokyo.paper.profile.PlayerProfile target)) continue;
            String name = target.getName() != null ? target.getName()
                    : (target.getId() != null ? target.getId().toString() : "?");
            Date expires = be.getExpiration();
            banned.put(new JSONObject()
                    .put("name", name)
                    .put("reason", be.getReason() == null ? JSONObject.NULL : be.getReason())
                    .put("source", be.getSource())
                    .put("created", be.getCreated().getTime())
                    .put("expires", expires == null ? JSONObject.NULL : expires.getTime()));
        }
        o.put("banned", banned);

        o.put("ops", names(Bukkit.getOperators()));

        boolean wl = Bukkit.hasWhitelist();
        JSONObject whitelist = new JSONObject().put("enabled", wl);
        whitelist.put("players", wl ? names(Bukkit.getWhitelistedPlayers()) : new JSONArray());
        o.put("whitelist", whitelist);

        double[] tps = Bukkit.getTPS();
        o.put("tps", tps != null && tps.length > 0 ? Math.min(20.0, tps[0]) : JSONObject.NULL);
        o.put("version", Bukkit.getMinecraftVersion());
        return o;
    }

    private static JSONArray names(Iterable<? extends OfflinePlayer> players) {
        JSONArray arr = new JSONArray();
        java.util.List<String> list = new java.util.ArrayList<>();
        for (OfflinePlayer p : players) {
            if (p.getName() != null && !p.getName().isEmpty()) list.add(p.getName());
        }
        list.sort(String.CASE_INSENSITIVE_ORDER);
        list.forEach(arr::put);
        return arr;
    }
}
