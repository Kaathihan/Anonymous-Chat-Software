#!/usr/bin/env bash
# End-to-end check of the server's security properties without the JavaFX UI.
# Needs: a JDK 17+, openssl, python3. Run from the repo root.
#   1. TLS 1.3 is negotiated
#   2. TLS 1.2 and plaintext connections are refused
#   3. Messages are relayed between two clients
#   4. Bad direct-message syntax gets an error reply instead of killing the thread
#   5. Oversized lines are rejected
#   6. A silent client can't block the accept loop
#   7. Per-IP connection cap and message flood limit
#   8. Client hostname verification (cert for localhost rejected at 127.0.0.2)
set -euo pipefail
PORT="${PORT:-7777}"
OUT="$(mktemp -d)"
trap 'kill $SERVER_PID 2>/dev/null || true; rm -rf "$OUT"' EXIT

[[ -f certs/server.p12 ]] || ./scripts/make-certs.sh >/dev/null
javac --release 17 -d "$OUT/classes" java/ca/ontariotechu/csci2020u_project/{TlsConfig,Protocol,User,Server,ClientHandler,SecurityLog}.java
java -cp "$OUT/classes" ca.ontariotechu.csci2020u_project.Server "$PORT" >"$OUT/server.log" 2>&1 &
SERVER_PID=$!
for _ in $(seq 1 50); do grep -q "Listening" "$OUT/server.log" 2>/dev/null && break; sleep 0.2; done

pass() { echo "PASS: $1"; }
fail() { echo "FAIL: $1"; cat "$OUT/server.log"; exit 1; }
client() { # client <name> <seconds to stay> <lines...>
  local name=$1 stay=$2; shift 2
  { printf '%s\n' "$name" "$@"; sleep "$stay"; } |
    openssl s_client -quiet -no_ign_eof -tls1_3 -CAfile certs/server.crt -verify_return_error \
      -connect "127.0.0.1:$PORT" -servername localhost 2>/dev/null || true
}

hs=$(echo | openssl s_client -tls1_3 -CAfile certs/server.crt -connect "127.0.0.1:$PORT" -servername localhost 2>/dev/null || true)
if [[ "$hs" == *"TLSv1.3"* && "$hs" == *"Verify return code: 0 (ok)"* ]]; then
  pass "TLS 1.3 negotiated with a verified certificate ($(grep -o 'Cipher is [A-Z0-9_]*' <<<"$hs" | head -1))"
else
  fail "TLS 1.3 handshake"
fi

if echo | openssl s_client -tls1_2 -connect "127.0.0.1:$PORT" >/dev/null 2>&1; then fail "TLS 1.2 was accepted"; else pass "TLS 1.2 refused"; fi

plain=$(python3 - "$PORT" <<'PY'
import socket, sys
s = socket.create_connection(("127.0.0.1", int(sys.argv[1])), timeout=3)
s.sendall(b"eve\nhello in plaintext\n")
data = b""
try:
    while len(data) < 4096:
        chunk = s.recv(1024)
        if not chunk:
            break
        data += chunk
except OSError:
    pass
print("relayed" if b"hello in plaintext" in data else "blocked")
PY
)
[[ "$plain" == blocked ]] && pass "plaintext client is refused" || fail "plaintext relayed"

# A client that connects and never speaks must not block anyone else
python3 -c "import socket,time,sys; s=socket.create_connection(('127.0.0.1',int(sys.argv[1]))); time.sleep(8)" "$PORT" &
IDLE_PID=$!
sleep 0.5
client bob 4 > "$OUT/bob.txt" &
BOB_PID=$!
sleep 1
client alice 2 "hi room" "@bob:secret" "@bob" "@nobody:hello" >"$OUT/alice.txt"
wait "$BOB_PID"
grep -q "alice : hi room" "$OUT/bob.txt" && pass "broadcast relayed over TLS while an idle client is connected" || fail "broadcast (idle client blocking?)"
kill "$IDLE_PID" 2>/dev/null || true
grep -q "alice (private) : secret" "$OUT/bob.txt" && pass "direct message delivered" || fail "direct message"
grep -q "direct messages look like" "$OUT/alice.txt" && pass "malformed @ handled with an error reply" || fail "malformed @"
grep -q "nobody called nobody" "$OUT/alice.txt" && pass "unknown DM target reported" || fail "unknown target"

client "bad name!" 1 >"$OUT/bad.txt"
grep -q "names are" "$OUT/bad.txt" && pass "invalid display name rejected" || fail "name validation"

big=$(head -c 5000 /dev/zero | tr '\0' 'a')
client mallory 1 "$big" >/dev/null
grep -q "line too long" "$OUT/server.log" && pass "oversized line rejected" || fail "line limit"

flood=()
for i in $(seq 1 25); do flood+=("spam $i"); done
client floody 2 "${flood[@]}" >"$OUT/flood.txt"
grep -q "disconnected for flooding" "$OUT/flood.txt" && pass "message flood disconnects the client" || fail "flood limit"

cap=$(python3 - "$PORT" <<'PY'
import socket, ssl, sys, time
port = int(sys.argv[1])
held = [socket.create_connection(("127.0.0.1", port)) for _ in range(5)]   # fill this IP's 5 slots
time.sleep(0.5)
ctx = ssl.create_default_context(cafile="certs/server.crt")
def tls_ok():
    try:
        with socket.create_connection(("127.0.0.1", port), timeout=3) as raw:
            with ctx.wrap_socket(raw, server_hostname="localhost"):
                return True
    except (OSError, ssl.SSLError):
        return False
sixth = tls_ok()
for h in held: h.close()
time.sleep(0.8)
print("refused" if not sixth else "accepted", "freed" if tls_ok() else "stuck")
PY
)
[[ "$cap" == "refused freed" ]] && pass "6th connection from one IP refused, and slots free up again" || fail "per-IP cap ($cap)"
grep -q '"event":"connection_refused"' "$OUT/server.log" && pass "refusals are written to the security log" || fail "security log"

javac -cp "$OUT/classes" -d "$OUT/classes" scripts/checks/HostCheck.java
hc=$(java -cp "$OUT/classes" HostCheck "$PORT" 2>/dev/null | grep -v "^Picked up")
[[ "$hc" == *"localhost: ACCEPTED"* && "$hc" == *"127.0.0.2: REJECTED"* ]] && pass "client verifies the server hostname, not just the certificate chain" || fail "hostname verification ($hc)"

kill -0 $SERVER_PID 2>/dev/null && pass "server still running after bad input" || fail "server died"
echo "ALL TLS SMOKE TESTS PASSED"
