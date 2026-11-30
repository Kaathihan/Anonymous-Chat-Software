#!/usr/bin/env bash
# Creates a self-signed TLS certificate for the chat server and a truststore
# for clients. Run from the repo root:
#   ./scripts/make-certs.sh                 # localhost / 127.0.0.1 only
#   ./scripts/make-certs.sh 192.168.1.20    # also valid for this IP or hostname
#
# Output (git-ignored):
#   certs/server.p12      private key + cert -> keep on the server only
#   certs/truststore.p12  public cert only   -> copy to every client machine
#   certs/server.crt      same cert as PEM, handy for openssl checks
set -euo pipefail

PASS="${CHAT_STORE_PASSWORD:-changeit}"
DIR="certs"
SAN="dns:localhost,ip:127.0.0.1"
for host in "$@"; do
  if [[ "$host" =~ ^[0-9.]+$ ]]; then SAN="$SAN,ip:$host"; else SAN="$SAN,dns:$host"; fi
done

command -v keytool >/dev/null || { echo "keytool not found: install a JDK 17+" >&2; exit 1; }
mkdir -p "$DIR"
rm -f "$DIR/server.p12" "$DIR/truststore.p12" "$DIR/server.crt"

keytool -genkeypair -alias chat-server -keyalg EC -groupname secp256r1 \
  -sigalg SHA256withECDSA -validity 365 -dname "CN=anonymous-chat" \
  -ext "SAN=$SAN" -storetype PKCS12 -keystore "$DIR/server.p12" \
  -storepass "$PASS" -keypass "$PASS" >/dev/null

keytool -exportcert -rfc -alias chat-server -keystore "$DIR/server.p12" \
  -storepass "$PASS" -file "$DIR/server.crt" >/dev/null

keytool -importcert -noprompt -alias chat-server -file "$DIR/server.crt" \
  -storetype PKCS12 -keystore "$DIR/truststore.p12" -storepass "$PASS" >/dev/null

chmod 600 "$DIR/server.p12"
echo "Created $DIR/server.p12 and $DIR/truststore.p12 (SAN: $SAN)"
if [[ "$PASS" == "changeit" ]]; then
  echo "Note: using the demo password 'changeit'. Set CHAT_STORE_PASSWORD for anything beyond a local demo."
fi
