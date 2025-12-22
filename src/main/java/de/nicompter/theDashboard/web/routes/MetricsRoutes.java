package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.TheDashboard;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import org.json.JSONObject;

public final class MetricsRoutes {
    private MetricsRoutes() {
    }

    public static void register(RouteRegistry routes, TheDashboard plugin) {
        routes.put("/tps", session -> {
            JSONObject obj = new JSONObject();
            try {
                double[] tps = plugin.getServer().getTPS();
                double t1 = tps != null && tps.length > 0 ? tps[0] : Double.NaN;
                double t5 = tps != null && tps.length > 1 ? tps[1] : Double.NaN;
                double t15 = tps != null && tps.length > 2 ? tps[2] : Double.NaN;
                obj.put("tps1m", t1);
                obj.put("tps5m", t5);
                obj.put("tps15m", t15);
            } catch (Throwable t) {
                obj.put("tps1m", JSONObject.NULL);
                obj.put("tps5m", JSONObject.NULL);
                obj.put("tps15m", JSONObject.NULL);
            }
            return RouteHandler.HandlerResult.ok("application/json", obj.toString());
        });
    }
}
