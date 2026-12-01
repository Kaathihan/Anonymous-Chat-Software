/**
 * @author Ginthushan Kandasamy
 * @author Kaathihan Luxmachandran
 * @author Wenbo Zhang
 * @author Michael DeMelo
 * @version 2.0
 * @since 1.0
 */

package ca.ontariotechu.csci2020u_project;

import javax.net.ssl.SSLServerSocket;
import java.net.Socket;
import java.net.InetAddress;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Chat server. Every connection is TLS 1.3; the accept loop only accepts, and
 * each client's handshake, name check and messages run on its own thread.
 */
public class Server implements Runnable {
    static final List<User> usersList = new CopyOnWriteArrayList<>();
    // Resource limits: one host can't exhaust threads or sockets for everyone else
    static final int MAX_CLIENTS = 100;
    static final int MAX_CLIENTS_PER_IP = 5;
    private final AtomicInteger activeConnections = new AtomicInteger();
    private final ConcurrentHashMap<InetAddress, AtomicInteger> perIp = new ConcurrentHashMap<>();
    private final int port;

    public Server(int port) {
        this.port = port;
    }

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 6666;
        new Thread(new Server(port)).start();
    }

    /** Broadcast a message from currentUser to everyone in the room. */
    public void sendToAllUsers(User currentUser, String message) {
        for (User user : usersList) {
            user.send(currentUser.getUserName() + " : " + message);
        }
    }

    /** Add a user if the name is free. Returns false if it's taken. */
    synchronized boolean register(User user, String name) {
        for (User u : usersList) {
            if (u.getUserName().equalsIgnoreCase(name)) return false;
        }
        user.setUserName(name);
        usersList.add(user);
        return true;
    }

    public void deleteUser(User user) {
        usersList.remove(user);
    }

    /** Deliver a direct message. Returns false if nobody has that name. */
    public boolean sendPrivateMessage(String targetUser, User currentUser, String message) {
        for (User u : usersList) {
            if (u.getUserName().equals(targetUser)) {
                u.send(currentUser.getUserName() + " (private) : " + message);
                return true;
            }
        }
        return false;
    }

    @Override
    public void run() {
        try (SSLServerSocket server = TlsConfig.serverSocket(port)) {
            server.setReuseAddress(true);
            System.out.println("Listening on port " + port + " (TLS 1.3)");
            while (true) {
                Socket socket = server.accept();
                InetAddress addr = socket.getInetAddress();
                AtomicInteger fromIp = perIp.computeIfAbsent(addr, a -> new AtomicInteger());
                if (activeConnections.get() >= MAX_CLIENTS || fromIp.get() >= MAX_CLIENTS_PER_IP) {
                    SecurityLog.event("connection_refused", addr.getHostAddress(),
                            "active=" + activeConnections.get() + " fromIp=" + fromIp.get());
                    try { socket.close(); } catch (Exception ignored) { }
                    continue;
                }
                activeConnections.incrementAndGet();
                fromIp.incrementAndGet();
                new Thread(new ClientHandler(this, socket, () -> {
                    activeConnections.decrementAndGet();
                    if (fromIp.decrementAndGet() <= 0) perIp.remove(addr, fromIp);
                })).start();
            }
        } catch (Exception e) {
            System.err.println("Server stopped: " + e.getMessage());
        }
    }
}
