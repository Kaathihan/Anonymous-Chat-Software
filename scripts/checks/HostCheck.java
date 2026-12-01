import ca.ontariotechu.csci2020u_project.TlsConfig;
// Used by tls-smoke-test.sh: the client must refuse a trusted certificate
// presented for a host name it was not issued for.
public class HostCheck {
    public static void main(String[] a) throws Exception {
        int port = Integer.parseInt(a[0]);
        for (String host : new String[]{"127.0.0.1", "localhost", "127.0.0.2"}) {
            try (var s = TlsConfig.clientSocket(host, port)) { System.out.println(host + ": ACCEPTED"); }
            catch (Exception e) { System.out.println(host + ": REJECTED (" + e.getClass().getSimpleName() + ")"); }
        }
    }
}
