/**
 * @author Kaathihan Luxmachandran
 * @version 2.0
 * @since 2.0
 */

package ca.ontariotechu.csci2020u_project;

import java.time.Instant;

/**
 * One structured line per security-relevant event, so refusals and abuse
 * show up in the server log and can be alerted on. Never logs message content.
 */
public final class SecurityLog {
    private SecurityLog() { }

    public static void event(String event, String remoteAddress, String detail) {
        System.out.println("{\"type\":\"security\",\"event\":\"" + event
                + "\",\"at\":\"" + Instant.now() + "\",\"remote\":\"" + remoteAddress
                + "\",\"detail\":\"" + detail.replace("\"", "'") + "\"}");
    }
}
