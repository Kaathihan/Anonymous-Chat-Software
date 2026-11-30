/**
 * @author Ginthushan Kandasamy
 * @author Kaathihan Luxmachandran
 * @author Wenbo Zhang
 * @author Michael DeMelo
 * @version 2.0
 * @since 1.0
 */

package ca.ontariotechu.csci2020u_project;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * One connected client. The reader and writer are created once per socket so
 * no buffered bytes are lost between reading the name and reading messages.
 */
public class User {
    private final PrintWriter writer;
    private final BufferedReader reader;
    private final Socket socket;
    private String userName;

    public User(Socket socket) throws IOException {
        this.socket = socket;
        this.writer = new PrintWriter(new java.io.OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    public PrintWriter getWriter() { return writer; }

    public BufferedReader getReader() { return reader; }

    public Socket getSocket() { return socket; }

    public String getUserName() { return userName; }

    void setUserName(String userName) { this.userName = userName; }

    /** Send one line; synchronized so concurrent broadcasts don't interleave. */
    public synchronized void send(String line) { writer.println(line); }
}
