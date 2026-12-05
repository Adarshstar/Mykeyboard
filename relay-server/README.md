# TASP Zero-Trust Cloud Relay

A minimal, blind-routing **end-to-end encrypted** relay server written in Kotlin + Ktor (`3.2.0`, latest stable).

## Why this is a moat

The relay is a **dumb mailbox**. It never sees plaintext, never holds or derives keys, and only ever routes **opaque ciphertext** (AES-GCM-256, encrypted on-device) plus routing metadata (`fromDeviceId`, `toDeviceId`, `timestamp`).

> If the relay is fully compromised, an attacker learns only **WHO** messaged **WHOM** and **WHEN** — never **WHAT**. This is architecturally impossible for ad-driven Big Tech, whose models depend on reading content.

## How it works

```
[Device A] --AES-GCM-256--> [ciphertext] --> [Relay: blind mailbox] --> [ciphertext] --> [Device B]
  encrypts locally                                    decrypts locally
```

- Payloads are encrypted on the device (Android `CryptoManager` / desktop client) before transmission.
- The relay stores messages for **24h TTL**, capped at 200/inbox.
- **Destructive reads** — messages are delivered at most once.

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| GET | `/health` | Liveness |
| POST | `/relay/advertise` | Drop ciphertext into a recipient's inbox |
| GET | `/relay/inbox/{deviceId}` | Poll + drain inbox |
| POST | `/relay/ack` | Acknowledge/delete a message |

## Run

```bash
./gradlew :relay-server:run
# or build a self-contained jar
./gradlew :relay-server:fatJar
java -jar build/libs/tasp-relay-server-all.jar
PORT=8080 java -jar build/libs/tasp-relay-server-all.jar
```

## Test

```bash
./gradlew :relay-server:test
```

## Security notes

- No request/response bodies are ever logged.
- No plaintext is ever stored or processed server-side.
- Rate-limited (60 req/min/IP) to mitigate abuse.
- For multi-node HA, swap `MailboxStore` for Redis — it only ever stores the same opaque fields.
