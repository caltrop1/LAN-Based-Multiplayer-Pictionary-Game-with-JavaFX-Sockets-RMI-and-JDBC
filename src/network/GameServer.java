package network;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import message.ChatMessage;
import message.ClearCanvasMessage;
import message.DrawMessage;
import message.GameStateMessage;
import message.Message;
import message.PlayerJoinMessage;
import message.PlayerListMessage;
import message.ServerInfoMessage;
import message.WordOptionsMessage;
import message.WordSelectedMessage;

public class GameServer {
    public static final int MAX_PLAYERS = 4;

    private final int port;
    private final List<ClientHandler> clients = new ArrayList<>();
    private ServerSocket serverSocket;
    private Thread acceptThread;
    private Thread timerThread;
    private volatile boolean running;
    private String hostIp;
    private String hostUsername;
    private boolean gameStarted;
    private boolean waitingForWord;
    private boolean roundActive;
    private int currentDrawerIndex = -1;
    private int roundNumber;
    private int secondsLeft;
    private int correctGuessRank;
    private String activeWord = "";
    private final Map<String, Integer> scores = new LinkedHashMap<>();
    private final Set<String> correctGuessers = new LinkedHashSet<>();
    private final Random random = new Random();
    private static final int ROUND_SECONDS = 60;
    private static final int DRAWER_CORRECT_GUESS_BONUS = 3;
    private static final List<String> WORDS = Arrays.asList(
            "apple", "banana", "castle", "rocket", "pencil", "guitar", "camera", "dragon",
            "island", "planet", "bridge", "pirate", "window", "flower", "ladder", "cookie",
            "school", "market", "forest", "pillow", "wizard", "tunnel", "button", "bottle",
            "soccer", "circus", "doctor", "garden", "jacket", "monkey");

    public GameServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        hostIp = findLocalIPv4Address();
        running = true;

        acceptThread = new Thread(this::acceptClients, "GameServer-Accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptClients() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket, this);
                handler.start();
            } catch (IOException ex) {
                if (running) {
                    System.err.println("Server accept error: " + ex.getMessage());
                }
            }
        }
    }

    boolean registerClient(ClientHandler handler, String requestedUsername) {
        synchronized (clients) {
            if (clients.size() >= MAX_PLAYERS) {
                handler.sendMessage(new ChatMessage("Server", "Room is full. Maximum 4 players allowed."));
                return false;
            }

            handler.setUsername(makeUniqueUsername(requestedUsername));
            if (hostUsername == null) {
                hostUsername = handler.getUsername();
            }
            clients.add(handler);
            scores.put(handler.getUsername(), scores.getOrDefault(handler.getUsername(), 0));
            handler.sendMessage(new ServerInfoMessage(hostIp, port));
            broadcast(new PlayerJoinMessage(handler.getUsername()));
            broadcastPlayerList();
            sendStateToAll();
            return true;
        }
    }

    void removeClient(ClientHandler handler) {
        synchronized (clients) {
            boolean wasCurrentDrawer = handler.getUsername().equals(getCurrentDrawer());
            if (clients.remove(handler)) {
                scores.remove(handler.getUsername());
                correctGuessers.remove(handler.getUsername());
                if (handler.getUsername().equals(hostUsername)) {
                    hostUsername = clients.isEmpty() ? null : clients.get(0).getUsername();
                    if (hostUsername != null) {
                        for (ClientHandler client : clients) {
                            if (client.getUsername().equals(hostUsername)) {
                                client.sendMessage(
                                        new ChatMessage("Server", "You are now the host. Click Start Game to begin."));
                                break;
                            }
                        }
                    }
                }
                if (clients.isEmpty()) {
                    stopTimer();
                    gameStarted = false;
                    roundActive = false;
                    waitingForWord = false;
                    currentDrawerIndex = -1;
                } else if (wasCurrentDrawer) {
                    endRound("Drawer left the room.");
                }
                broadcastPlayerList();
                sendStateToAll();
            }
        }
    }

    void handleMessage(ClientHandler sender, Message message) {
        synchronized (clients) {
            if (message instanceof GameStateMessage
                    && GameStateMessage.START_GAME.equals(((GameStateMessage) message).getState())) {
                if (sender.getUsername().equals(hostUsername)) {
                    startGame();
                }
            } else if (message instanceof WordSelectedMessage) {
                selectWord(sender, ((WordSelectedMessage) message).getWord());
            } else if (message instanceof DrawMessage || message instanceof ClearCanvasMessage) {
                if (roundActive && sender.getUsername().equals(getCurrentDrawer())) {
                    broadcast(message);
                }
            } else if (message instanceof ChatMessage) {
                handleGuess(sender, ((ChatMessage) message).getText());
            }
        }
    }

    public void broadcast(Message message) {
        List<ClientHandler> snapshot;
        synchronized (clients) {
            snapshot = new ArrayList<>(clients);
        }

        for (ClientHandler client : snapshot) {
            client.sendMessage(message);
        }
    }

    private void broadcastPlayerList() {
        broadcast(new PlayerListMessage(getPlayerNames()));
    }

    private List<String> getPlayerNames() {
        List<String> names = new ArrayList<>();
        for (ClientHandler client : clients) {
            names.add(client.getUsername());
        }
        return names;
    }

    private String makeUniqueUsername(String requestedUsername) {
        String base = requestedUsername == null || requestedUsername.trim().isEmpty()
                ? "Player"
                : requestedUsername.trim();
        String candidate = base;
        int suffix = 2;
        while (nameExists(candidate)) {
            candidate = base + " " + suffix;
            suffix++;
        }
        return candidate;
    }

    private boolean nameExists(String username) {
        for (ClientHandler client : clients) {
            if (client.getUsername().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    private void startGame() {
        if (gameStarted || clients.isEmpty()) {
            return;
        }
        gameStarted = true;
        roundNumber = 0;
        currentDrawerIndex = -1;
        broadcast(new GameStateMessage(GameStateMessage.GAME_STARTED));
        startNextRound();
    }

    private void startNextRound() {
        if (!gameStarted || clients.isEmpty()) {
            return;
        }

        stopTimer();
        roundNumber++;
        currentDrawerIndex = (currentDrawerIndex + 1) % clients.size();
        activeWord = "";
        secondsLeft = ROUND_SECONDS;
        correctGuessRank = 0;
        correctGuessers.clear();
        waitingForWord = true;
        roundActive = false;

        broadcast(new ClearCanvasMessage());
        sendStateToAll(getCurrentDrawer() + " is choosing a word.");
        getCurrentDrawerHandler().sendMessage(new WordOptionsMessage(selectRandomWords()));
    }

    private void selectWord(ClientHandler sender, String word) {
        if (!waitingForWord || !sender.getUsername().equals(getCurrentDrawer()) || word == null
                || word.trim().isEmpty()) {
            return;
        }

        activeWord = word.trim();
        waitingForWord = false;
        roundActive = true;
        secondsLeft = ROUND_SECONDS;
        sendStateToAll("Round started. Guess the word.");
        startTimer();
    }

    private void handleGuess(ClientHandler sender, String guess) {
        String username = sender.getUsername();
        if (!roundActive || username.equals(getCurrentDrawer()) || correctGuessers.contains(username)) {
            return;
        }

        if (guess != null && guess.trim().equalsIgnoreCase(activeWord)) {
            correctGuessRank++;
            int points = pointsForRank(correctGuessRank);
            scores.put(username, scores.getOrDefault(username, 0) + points);
            String drawer = getCurrentDrawer();
            scores.put(drawer, scores.getOrDefault(drawer, 0) + DRAWER_CORRECT_GUESS_BONUS);
            correctGuessers.add(username);
            broadcast(new ChatMessage("Server", username + " guessed correctly and earned " + points + " points."));
            sendStateToAll(username + " guessed correctly.");

            if (correctGuessers.size() >= Math.max(0, clients.size() - 1)) {
                endRound("Everyone guessed the word.");
            }
        } else {
            broadcast(new ChatMessage(username, guess));
        }
    }

    private int pointsForRank(int rank) {
        if (rank == 1) {
            return 10;
        }
        if (rank == 2) {
            return 7;
        }
        if (rank == 3) {
            return 5;
        }
        return 2;
    }

    private void endRound(String reason) {
        if (!gameStarted || (!roundActive && !waitingForWord)) {
            return;
        }

        stopTimer();
        roundActive = false;
        waitingForWord = false;
        String drawer = getCurrentDrawer();
        for (ClientHandler client : clients) {
            String player = client.getUsername();
            if (!player.equals(drawer) && !correctGuessers.contains(player)) {
                scores.put(player, scores.getOrDefault(player, 0) + 2);
            }
        }

        sendStateToAll(reason + " Word: " + activeWord);
        Thread nextRoundThread = new Thread(() -> {
            try {
                Thread.sleep(4000);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            synchronized (clients) {
                if (running && gameStarted && !clients.isEmpty()) {
                    startNextRound();
                }
            }
        }, "GameServer-NextRound");
        nextRoundThread.setDaemon(true);
        nextRoundThread.start();
    }

    private void startTimer() {
        stopTimer();
        timerThread = new Thread(() -> {
            while (running && roundActive && secondsLeft > 0) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
                synchronized (clients) {
                    if (!roundActive) {
                        return;
                    }
                    secondsLeft--;
                    sendStateToAll();
                    if (secondsLeft <= 0) {
                        endRound("Time is up.");
                    }
                }
            }
        }, "GameServer-RoundTimer");
        timerThread.setDaemon(true);
        timerThread.start();
    }

    private void stopTimer() {
        if (timerThread != null) {
            timerThread.interrupt();
            timerThread = null;
        }
    }

    private List<String> selectRandomWords() {
        List<String> shuffled = new ArrayList<>(WORDS);
        Collections.shuffle(shuffled, random);
        return shuffled.subList(0, Math.min(3, shuffled.size()));
    }

    private ClientHandler getCurrentDrawerHandler() {
        if (clients.isEmpty() || currentDrawerIndex < 0) {
            return null;
        }
        if (currentDrawerIndex >= clients.size()) {
            currentDrawerIndex = 0;
        }
        return clients.get(currentDrawerIndex);
    }

    private String getCurrentDrawer() {
        ClientHandler drawer = getCurrentDrawerHandler();
        return drawer == null ? "" : drawer.getUsername();
    }

    private String getWordDisplay() {
        if (activeWord == null || activeWord.isEmpty()) {
            return "";
        }
        StringBuilder display = new StringBuilder();
        for (int i = 0; i < activeWord.length(); i++) {
            char ch = activeWord.charAt(i);
            if (Character.isWhitespace(ch)) {
                display.append("  ");
            } else {
                display.append("_ ");
            }
        }
        return display.toString().trim();
    }

    private void sendStateToAll() {
        sendStateToAll("");
    }

    private void sendStateToAll(String statusOverride) {
        String state = gameStarted ? GameStateMessage.ROUND_ENDED : "LOBBY";
        if (waitingForWord) {
            state = GameStateMessage.CHOOSING_WORD;
        } else if (roundActive) {
            state = GameStateMessage.ROUND_ACTIVE;
        }
        String status = statusOverride == null || statusOverride.isEmpty() ? defaultStatus(state) : statusOverride;
        broadcast(new GameStateMessage(state, getCurrentDrawer(), status, getWordDisplay(), secondsLeft, roundNumber,
                scores));
    }

    private String defaultStatus(String state) {
        if (GameStateMessage.CHOOSING_WORD.equals(state)) {
            return getCurrentDrawer() + " is choosing a word.";
        }
        if (GameStateMessage.ROUND_ACTIVE.equals(state)) {
            return "Round " + roundNumber + " is active.";
        }
        if (gameStarted) {
            return "Waiting for the next round.";
        }
        return "Waiting in lobby.";
    }

    public void stop() {
        running = false;
        stopTimer();
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ex) {
            System.err.println("Error closing server socket: " + ex.getMessage());
        }

        List<ClientHandler> snapshot;
        synchronized (clients) {
            snapshot = new ArrayList<>(clients);
            clients.clear();
        }

        for (ClientHandler client : snapshot) {
            client.close();
        }
    }

    public String getHostIp() {
        return hostIp;
    }

    public int getPort() {
        return port;
    }

    public static String findLocalIPv4Address() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback() || networkInterface.isVirtual()) {
                    continue;
                }

                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("Could not find LAN IPv4 address: " + ex.getMessage());
        }
        return "127.0.0.1";
    }
}
