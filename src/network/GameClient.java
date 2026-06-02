package network;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.InetSocketAddress;
import message.Message;
import message.PlayerJoinMessage;

public class GameClient {
    public interface MessageListener {
        void onMessage(Message message);

        void onDisconnected();
    }

    private final String host;
    private final int port;
    private final String username;
    private final MessageListener listener;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread listenerThread;
    private volatile boolean running;

    public GameClient(String host, int port, String username, MessageListener listener) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.listener = listener;
    }

    public void connect() throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());

        running = true;
        sendMessage(new PlayerJoinMessage(username));

        listenerThread = new Thread(this::listenForMessages, "GameClient-Listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void listenForMessages() {
        try {
            while (running) {
                Object object = in.readObject();
                if (object instanceof Message && listener != null) {
                    listener.onMessage((Message) object);
                }
            }
        } catch (IOException | ClassNotFoundException ex) {
            if (running && listener != null) {
                listener.onDisconnected();
            }
        } finally {
            close();
        }
    }

    public synchronized void sendMessage(Message message) {
        try {
            if (out != null) {
                out.writeObject(message);
                out.flush();
                out.reset();
            }
        } catch (IOException ex) {
            close();
            if (listener != null) {
                listener.onDisconnected();
            }
        }
    }

    public void close() {
        running = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ex) {
            System.err.println("Error closing game client: " + ex.getMessage());
        }
    }

    public String getUsername() {
        return username;
    }
}
