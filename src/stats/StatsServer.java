package stats;

import java.rmi.AlreadyBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public final class StatsServer {
    public static final int RMI_PORT = 1099;
    public static final String SERVICE_NAME = "PictomaniaStats";

    private static StatsService service;
    private static Registry registry;

    private StatsServer() {
    }

    public static synchronized void start(String hostIp) throws Exception {
        if (service != null) {
            return;
        }

        System.setProperty("java.rmi.server.hostname", hostIp);
        try {
            registry = LocateRegistry.createRegistry(RMI_PORT);
        } catch (RemoteException ex) {
            registry = LocateRegistry.getRegistry(RMI_PORT);
        }

        service = new StatsServiceImpl();
        try {
            registry.bind(SERVICE_NAME, service);
        } catch (AlreadyBoundException ex) {
            registry.rebind(SERVICE_NAME, service);
        }
    }
}
