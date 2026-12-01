/**
 * @author Ginthushan Kandasamy
 * @author Kaathihan Luxmachandran
 * @author Wenbo Zhang
 * @author Michael DeMelo
 * @version 2.0
 * @since 1.0
 */

package ca.ontariotechu.csci2020u_project;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

/**
 * Builds TLS 1.3 sockets for the chat server and client.
 *
 * Keystores are PKCS#12 files created by scripts/make-certs.sh. Paths and the
 * store password come from environment variables so nothing secret is baked
 * into the code:
 *   CHAT_KEYSTORE       server key + certificate   (default certs/server.p12)
 *   CHAT_TRUSTSTORE     certificate clients trust  (default certs/truststore.p12)
 *   CHAT_STORE_PASSWORD password for both stores   (default "changeit", demo only)
 */
public final class TlsConfig {
    static final String[] PROTOCOLS = {"TLSv1.3"};

    private TlsConfig() { }

    public static SSLServerSocket serverSocket(int port) throws IOException, GeneralSecurityException {
        KeyStore ks = load(env("CHAT_KEYSTORE", "certs/server.p12"));
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, password());
        SSLContext ctx = SSLContext.getInstance("TLSv1.3");
        ctx.init(kmf.getKeyManagers(), null, null);
        SSLServerSocket server = (SSLServerSocket) ctx.getServerSocketFactory().createServerSocket(port);
        server.setEnabledProtocols(PROTOCOLS);
        return server;
    }

    public static SSLSocket clientSocket(String host, int port) throws IOException, GeneralSecurityException {
        KeyStore ts = load(env("CHAT_TRUSTSTORE", "certs/truststore.p12"));
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ts);
        SSLContext ctx = SSLContext.getInstance("TLSv1.3");
        ctx.init(null, tmf.getTrustManagers(), null);
        SSLSocket socket = (SSLSocket) ctx.getSocketFactory().createSocket(host, port);
        socket.setEnabledProtocols(PROTOCOLS);
        // SSLSocket only validates the certificate chain by default. Endpoint
        // identification also checks that the certificate was issued for the host
        // we dialled (its SAN), which stops a different trusted cert being replayed.
        SSLParameters params = socket.getSSLParameters();
        params.setEndpointIdentificationAlgorithm("HTTPS");
        socket.setSSLParameters(params);
        socket.startHandshake(); // fail fast if the certificate is untrusted or for another host
        return socket;
    }

    private static KeyStore load(String path) throws IOException, GeneralSecurityException {
        Path p = Path.of(path);
        if (!Files.isReadable(p)) {
            throw new IOException("Keystore not found: " + p.toAbsolutePath()
                    + " (run scripts/make-certs.sh first)");
        }
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(p)) {
            ks.load(in, password());
        }
        return ks;
    }

    private static char[] password() {
        return env("CHAT_STORE_PASSWORD", "changeit").toCharArray();
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }
}
