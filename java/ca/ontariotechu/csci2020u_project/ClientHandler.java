/**
 * @author Ginthushan Kandasamy
 * @author Kaathihan Luxmachandran
 * @author Wenbo Zhang
 * @author Michael DeMelo
 * @version 2.0
 * @since 1.0
 */

package ca.ontariotechu.csci2020u_project;

import java.io.IOException;
import java.net.Socket;

/**
 * Handles one client: TLS handshake, name registration, then messages until
 * the client leaves or disconnects. Malformed input is answered, not thrown.
 */
public class ClientHandler implements Runnable {
    private static final int HANDSHAKE_TIMEOUT_MS = 15_000;
    // Flood control: at most 20 messages per 10 seconds per client
    static final int RATE_LIMIT_MESSAGES = 20;
    static final long RATE_LIMIT_WINDOW_MS = 10_000;

    private final Server server;
    private final Socket socket;
    private final Runnable onClose;
    private long windowStart = System.currentTimeMillis();
    private int sentInWindow = 0;

    public ClientHandler(Server server, Socket socket) {
        this(server, socket, () -> { });
    }

    public ClientHandler(Server server, Socket socket, Runnable onClose) {
        this.server = server;
        this.socket = socket;
        this.onClose = onClose;
    }

    /** Fixed-window rate limit. Returns false once the client exceeds its budget. */
    private boolean withinRateLimit() {
        long now = System.currentTimeMillis();
        if (now - windowStart >= RATE_LIMIT_WINDOW_MS) {
            windowStart = now;
            sentInWindow = 0;
        }
        return ++sentInWindow <= RATE_LIMIT_MESSAGES;
    }

    @Override
    public void run() {
        User user = null;
        try (socket) {
            // Don't let a silent client hold a thread forever before it says who it is
            socket.setSoTimeout(HANDSHAKE_TIMEOUT_MS);
            user = new User(socket);
            String name = Protocol.readLine(user.getReader());
            if (!Protocol.isValidName(name)) {
                SecurityLog.event("invalid_name", socket.getInetAddress().getHostAddress(), "");
                user.send("server : names are 1-" + Protocol.MAX_NAME + " letters, digits, _ . or -");
                return;
            }
            if (!server.register(user, name)) {
                user.send("server : the name " + name + " is already taken");
                user = null;
                return;
            }
            socket.setSoTimeout(0);
            System.out.println("Client joined from " + socket.getInetAddress().getHostAddress());

            String message;
            while ((message = Protocol.readLine(user.getReader())) != null) {
                if (!withinRateLimit()) {
                    user.send("server : slow down, you were disconnected for flooding");
                    SecurityLog.event("flood_disconnect", socket.getInetAddress().getHostAddress(), "user=" + name);
                    break;
                }
                if (message.equals(Protocol.EXIT)) {
                    break;
                } else if (message.startsWith("@")) {
                    String[] dm = Protocol.parseDirect(message);
                    if (dm == null) {
                        user.send("server : direct messages look like @name:message");
                    } else if (!server.sendPrivateMessage(dm[0], user, dm[1])) {
                        user.send("server : nobody called " + dm[0] + " is online");
                    }
                } else if (!message.isBlank()) {
                    server.sendToAllUsers(user, message);
                }
            }
        } catch (IOException e) {
            // Handshake failure, timeout, oversized line or dropped connection
            System.out.println("Client disconnected: " + e.getMessage());
            if (String.valueOf(e.getMessage()).contains("line too long")) {
                SecurityLog.event("oversized_line", socket.getInetAddress().getHostAddress(), "");
            }
        } finally {
            if (user != null) server.deleteUser(user);
            onClose.run();
        }
    }
}
