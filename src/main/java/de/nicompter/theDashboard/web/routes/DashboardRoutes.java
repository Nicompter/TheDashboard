package de.nicompter.theDashboard.web.routes;

import de.nicompter.theDashboard.TheDashboard;
import de.nicompter.theDashboard.web.LogService;
import de.nicompter.theDashboard.web.http.RouteRegistry;

public final class DashboardRoutes {
    private DashboardRoutes() {}

    public static void registerAll(TheDashboard plugin, RouteRegistry routes, AuthState auth, LogService logService) {
        AuthRoutes.register(routes, auth);
        PlayersRoutes.register(routes, plugin);
        LogsRoutes.register(routes, logService);
        OperatorsRoutes.register(routes, plugin);
        AdminRoutes.register(routes, plugin, auth);
        WhitelistRoutes.register(routes, plugin);
        SystemRoutes.register(routes, plugin);
        MetricsRoutes.register(routes, plugin);
    }
}
