package stats;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public final class StatsClient {
    private static String host = "127.0.0.1";

    private StatsClient() {
    }

    public static void setHost(String statsHost) {
        if (statsHost != null && !statsHost.trim().isEmpty()) {
            host = statsHost.trim();
        }
    }

    public static String getHost() {
        return host;
    }

    public static StatsService getService() throws Exception {
        Registry registry = LocateRegistry.getRegistry(host, StatsServer.RMI_PORT);
        return (StatsService) registry.lookup(StatsServer.SERVICE_NAME);
    }
}
