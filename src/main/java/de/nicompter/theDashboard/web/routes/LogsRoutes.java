package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.web.LogService;
import de.nicompter.theDashboard.web.http.RouteHandler;
import de.nicompter.theDashboard.web.http.RouteRegistry;
import org.json.JSONArray;
import org.json.JSONObject;

public final class LogsRoutes {
    private LogsRoutes() {}

    public static void register(RouteRegistry routes, LogService logService) {
        routes.put("/logs", session -> {
            JSONArray lines = new JSONArray();
            for (String s : logService.getLogLinesSnapshot()) lines.put(s);
            JSONObject obj = new JSONObject();
            obj.put("lines", lines);
            return RouteHandler.HandlerResult.ok("application/json", obj.toString());
        });
    }
}
