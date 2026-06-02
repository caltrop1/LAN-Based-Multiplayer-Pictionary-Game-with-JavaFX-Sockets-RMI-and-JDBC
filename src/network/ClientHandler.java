package network;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import message.Message;
import message.PlayerJoinMessage;
import message.PlayerLeaveMessage;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final GameServer server;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Thread thread;
    private volatile boolean running = true;
    private String username = "Player";
    private boolean registered;

    public ClientHandler(Socket socket, GameServer server) throws IOException {
        this.socket = socket;
        this.server = server;
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
    }

    public void start() {
        thread = new Thread(this, "ClientHandler-" + socket.getInetAddress().getHostAddress());
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void run() {
        try {
            Object firstObject = in.readObject();
            if (!(firstObject instanceof PlayerJoinMessage)) {
                close();
                return;
            }

            PlayerJoinMessage joinMessage = (PlayerJoinMessage) firstObject;
            registered = server.registerClient(this, joinMessage.getUsername());
            if (!registered) {
                close();
                return;
            }

            while (running) {
                Object object = in.readObject();
                if (object instanceof Message) {
                    server.handleMessage(this, (Message) object);
                }
            }
        } catch (IOException | ClassNotFoundException ex) {
            if (running) {
                System.err.println("Client disconnected: " + username);
            }
        } finally {
            if (registered) {
                server.broadcast(new PlayerLeaveMessage(username));
                server.removeClient(this);
            }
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
        }
    }

    public void close() {
        running = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ex) {
            System.err.println("Error closing client socket: " + ex.getMessage());
        }
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
