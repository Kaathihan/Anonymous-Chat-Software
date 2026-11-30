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
import java.io.Reader;
import java.util.regex.Pattern;

/**
 * Wire-format rules shared by the server and its handlers.
 *
 * Line-based protocol over TLS:
 *   first line      the display name
 *   "@name:text"    direct message
 *   EXIT            leave the room
 *   anything else   message to everyone
 */
public final class Protocol {
    public static final String EXIT = "U%s^E7*r(E&x%^I754t36";
    public static final int MAX_LINE = 2000;
    public static final int MAX_NAME = 24;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_.-]{1," + MAX_NAME + "}");

    private Protocol() { }

    public static boolean isValidName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    /** Parsed "@name:text" message, or null if the line isn't a well-formed DM. */
    public static String[] parseDirect(String line) {
        if (line == null || !line.startsWith("@")) return null;
        int colon = line.indexOf(':');
        if (colon < 2) return null;
        String target = line.substring(1, colon).trim();
        String text = line.substring(colon + 1);
        return isValidName(target) ? new String[]{target, text} : null;
    }

    /**
     * Reads one line of at most MAX_LINE chars. Longer lines are an error rather
     * than an unbounded buffer, so one client can't exhaust server memory.
     * Returns null at end of stream.
     */
    public static String readLine(Reader in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') return stripCr(sb);
            if (sb.length() >= MAX_LINE) throw new IOException("line too long");
            sb.append((char) c);
        }
        return sb.length() == 0 ? null : stripCr(sb);
    }

    private static String stripCr(StringBuilder sb) {
        int n = sb.length();
        return n > 0 && sb.charAt(n - 1) == '\r' ? sb.substring(0, n - 1) : sb.toString();
    }
}
