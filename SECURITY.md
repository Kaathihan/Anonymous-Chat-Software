# Security Policy: Anonymous Chat

## Reporting a vulnerability

Please **don't open a public issue** for security problems. Use GitHub's private reporting instead:
[**Report a vulnerability**](https://github.com/Kaathihan/Anonymous-Chat-Software/security/advisories/new).
I'll acknowledge within 5 business days and keep you updated until it's fixed. Credit is given unless you prefer otherwise.

## Supported versions

Only v2 on `master` (TLS 1.3 and the hardened protocol) is supported.

## Threat model (summary)

| Threat | Control |
| --- | --- |
| Eavesdropping / tampering on the network | TLS 1.3 only; clients verify the server certificate against a pinned truststore; TLS 1.2 and plaintext refused |
| Server impersonation | Clients trust only the server certificate in `certs/truststore.p12` **and** verify the hostname against its SAN (endpoint identification), so a valid certificate for a different host is rejected |
| Denial of service by a silent client | Accept loop never blocks; handshake and name check run per client with a 15 s timeout |
| Resource exhaustion | Max 100 clients total and 5 per IP; lines capped at 2,000 characters |
| Flooding | 20 messages per 10 s per client, then disconnect |
| Impersonation in the room | Display names validated (1–24 safe characters) and unique |
| Malformed input crashing handlers | Strict `@name:message` parser; errors answered, never thrown |
| Undetected abuse | Structured `type: security` log events for refusals, floods, bad names and oversized lines (message content is never logged) |

## Known limitations

- **Not end-to-end encrypted.** The server terminates TLS and can read messages. E2E encryption would need per-user keys.
- **Anonymity is display-name only.** The server sees client IP addresses.
- **No authentication.** Anyone who trusts the certificate and can reach the port can join. Mutual TLS (client certificates) is the next step for a closed group.
- `certs/server.p12` is the server's private key: keep it on the server, `chmod 600` (the script does this), and set `CHAT_STORE_PASSWORD` for anything beyond a local demo.

## Tests

`./scripts/tls-smoke-test.sh` runs 14 checks with `openssl`, Python and Java (TLS version, hostname verification, refusal of plaintext, DoS, flood and per-IP limits, parser robustness). It runs in CI with the Gradle build and CodeQL.

## Automated checks on this repository

- Secret scanning with push protection, plus private vulnerability reporting
- Dependabot alerts, malware alerts and security update PRs for Gradle and GitHub Actions
- CodeQL code scanning (Java and workflow files)
