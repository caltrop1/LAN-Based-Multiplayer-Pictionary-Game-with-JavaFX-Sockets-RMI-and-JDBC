package message;

public class ServerInfoMessage extends Message {
    private static final long serialVersionUID = 1L;

    private final String hostIp;
    private final int port;

    public ServerInfoMessage(String hostIp, int port) {
        this.hostIp = hostIp;
        this.port = port;
    }

    public String getHostIp() {
        return hostIp;
    }

    public int getPort() {
        return port;
    }
}
