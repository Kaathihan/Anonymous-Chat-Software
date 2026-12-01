# Anonymous Chat Software

[![build](https://github.com/Kaathihan/Anonymous-Chat-Software/actions/workflows/build.yml/badge.svg)](https://github.com/Kaathihan/Anonymous-Chat-Software/actions/workflows/build.yml)

A multi-client Java chat server and JavaFX client with a shared room and direct messages. It started as a team project for the Software Systems Development and Integration course at Ontario Tech University. I later came back to it with a security reviewer's eye and fixed what I found.

## What changed in v2

The original sent everything as plaintext over raw TCP, and a few protocol bugs let one client hurt everyone else. v2 fixes both and adds tests that check each fix.

| Problem in v1 | Impact | Fix in v2 |
| --- | --- | --- |
| Plaintext sockets | Anyone on the network path could read or alter every message | TLS 1.3 only (`SSLServerSocket` / `SSLSocket`), certificate checked by the client, TLS 1.2 and plaintext refused |
| The accept loop read each new client's name itself | One client that connects and stays silent blocks every later connection (simple DoS) | Accept loop only accepts. Handshake and name check run on the client's own thread with a 15 s timeout |
| `@name` without `:` threw an exception | Crashed that client's handler thread | Strict parser; malformed DMs get an error reply |
| Unbounded line reads | One huge line could exhaust server memory | Lines capped at 2,000 characters |
| No name rules, duplicates allowed | Impersonating another user was trivial | Names must be 1–24 of `A-Z a-z 0-9 _ . -` and unique (case-insensitive) |
| Shared `ArrayList`, users never removed on disconnect | Race conditions and messages sent to dead sockets | `CopyOnWriteArrayList`, removal on disconnect, synchronized sends |
| Client looped forever printing `null` after a disconnect; UI updated from a background thread | Frozen or flooded UI | Clean disconnect message; UI updates go through `Platform.runLater` |
| No connection or message limits | One host could exhaust threads or flood the room | Max 100 clients, 5 per IP, 20 messages per 10 s; refusals logged as structured security events |

```mermaid
sequenceDiagram
    participant C as JavaFX client
    participant S as Server (accept loop)
    participant H as ClientHandler thread
    C->>S: TCP connect
    S->>H: hand off socket, keep accepting
    C->>H: TLS 1.3 handshake (client verifies server cert)
    C->>H: display name (validated, unique)
    loop until EXIT or disconnect
        C->>H: message / @name:message
        H-->>C: relayed messages, or an error reply for bad input
    end
```

## Run it

You need JDK 17 or newer. Gradle and JavaFX download automatically through the bundled wrapper.

```bash
git clone https://github.com/Kaathihan/Anonymous-Chat-Software.git
cd Anonymous-Chat-Software

./scripts/make-certs.sh          # one-time: server key + client truststore in certs/
./gradlew runServer              # TLS server on port 6666
./gradlew run                    # start a client (repeat in more terminals)
```

On Windows, use `gradlew.bat` and run `make-certs.sh` from Git Bash or WSL.

**Chatting across machines:** run `./scripts/make-certs.sh <server-ip-or-hostname>` on the server so the certificate covers that address. Copy only `certs/truststore.p12` to each client machine, and keep `certs/server.p12` on the server. Set `CHAT_STORE_PASSWORD` before generating if you're not just demoing locally.

In the start window, enter a display name, the server address, and port `6666`. Use the private-message field to DM someone, and the save option to write the chat log to a file.

## Tests

```bash
./scripts/tls-smoke-test.sh
```

This starts the server headless and checks 14 things with `openssl` and Python:
- TLS 1.3 with a verified certificate
- TLS 1.2 and plaintext refused
- broadcast and DMs relayed, even while an idle client is connected
- malformed and unknown DMs answered with an error
- bad names rejected
- oversized lines rejected
- floods (more than 20 messages in 10 s) disconnected
- a 6th connection from one IP refused, with refusals written to the security log
- the client rejects a trusted certificate presented for the wrong hostname
- the server survives all of it

CI runs the Gradle build and this script on every push.

## Remaining limits

- **Anonymity is still display-name only.** The server sees client IP addresses and, as the TLS endpoint, every message. True end-to-end encryption between users would need per-user keys.
- **No accounts.** Anyone who trusts the certificate and can reach the port can join. Client certificates (mutual TLS) would be the next step for a closed group.
- **Self-signed certificate.** That's fine for a LAN or a lab. For anything public, use a certificate from a real CA.

## Demo

[Demo video of the original v1 UI](https://www.youtube.com/watch?v=gFXL_MmL9RY). The interface is unchanged in v2.

## Technologies

Java 17, JavaFX 21, JSSE (TLS 1.3), Gradle, GitHub Actions

## Contributors

- Kaathihan Luxmachandran
- Michael DeMelo
- Wenbo Zhang
- Ginthushan Kandasamy

## Contributing

1. Fork the repository.
2. Create a branch: `git checkout -b feature/YourFeature`
3. Commit your changes: `git commit -m "Add some feature"`
4. Push the branch and open a pull request.

## Security

How this project is secured, its known limits, and how to report a vulnerability privately: [SECURITY.md](SECURITY.md).
