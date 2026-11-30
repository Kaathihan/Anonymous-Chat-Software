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
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Chat server. Every connection is TLS 1.3; the accept loop only accepts, and
 * each client's handshake, name check and messages run on its own thread.
 */
public class Server implements Runnable {
    static final List<User> usersList = new CopyOnWriteArrayList<>();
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
                new Thread(new ClientHandler(this, socket)).start();
            }
        } catch (Exception e) {
            System.err.println("Server stopped: " + e.getMessage());
        }
    }
}
