package network;

import java.util.ArrayList;
import java.util.List;
import message.Message;

public class NetworkSession {
    private static GameServer server;
    private static GameClient client;
    private static String username;
    private static String hostIp;
    private static int port;
    private static boolean host;
    private static GameClient.MessageListener uiListener;
    private static final List<Message> pendingMessages = new ArrayList<>();

    private NetworkSession() {
    }

    public static synchronized void startHost(GameServer gameServer, GameClient gameClient, String playerName, String ip, int serverPort) {
        server = gameServer;
        client = gameClient;
        username = playerName;
        hostIp = ip;
        port = serverPort;
        host = true;
    }

    public static synchronized void join(GameClient gameClient, String playerName, String ip, int serverPort) {
        client = gameClient;
        username = playerName;
        hostIp = ip;
        port = serverPort;
        host = false;
    }

    public static GameServer getServer() {
        return server;
    }

    public static GameClient getClient() {
        return client;
    }

    public static String getUsername() {
        return username;
    }

    public static String getHostIp() {
        return hostIp;
    }

    public static int getPort() {
        return port;
    }

    public static boolean isHost() {
        return host;
    }

    public static synchronized void close() {
        uiListener = null;
        pendingMessages.clear();
        if (client != null) {
            client.close();
        }
        if (server != null) {
            server.stop();
        }
        client = null;
        server = null;
        username = null;
        hostIp = null;
        port = 0;
        host = false;
    }

    public static GameClient.MessageListener forwardingListener() {
        return new GameClient.MessageListener() {
            @Override
            public void onMessage(Message message) {
                handleMessage(message);
            }

            @Override
            public void onDisconnected() {
                handleDisconnected();
            }
        };
    }

    public static synchronized void setUiListener(GameClient.MessageListener listener) {
        uiListener = listener;
        if (uiListener == null) {
            return;
        }

        List<Message> snapshot = new ArrayList<>(pendingMessages);
        pendingMessages.clear();
        for (Message message : snapshot) {
            uiListener.onMessage(message);
        }
    }

    private static synchronized void handleMessage(Message message) {
        if (uiListener != null) {
            uiListener.onMessage(message);
        } else {
            pendingMessages.add(message);
        }
    }

    private static synchronized void handleDisconnected() {
        if (uiListener != null) {
            uiListener.onDisconnected();
        }
    }
}
