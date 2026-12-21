# MegaCode Mobile (starter)

Minimal Android client for MegaCode's `mobile-serve` bridge (OpenCode-2-compatible `/api`).

This is a **remote control app**: MegaCode runs on your computer/server/Termux; the app connects to it.

## What this starter includes

- Connect screen (manual URL + password; QR JSON payload parser)
- Bridge API client (`/api/info`, sessions, messages, prompt, interrupt)
- SSE event listener (`/api/global/event` / `server.connected` format)
- Basic sessions + chat UI (Jetpack Compose)

## Host setup (MegaCode side)

On the machine running MegaCode:

```bash
# local/LAN
megacode mobile-serve --host 0.0.0.0 --port 19750 --password <password>

# or generate URL/password/QR flow
megacode device-connect --url https://<your-tunnel> --port 19750
```

`device-connect` QR payload format:

```json
{"urls":["https://..."],"password":"..."}
```

## Build

Open this folder in Android Studio (Giraffe+), let it sync Gradle, then run `app`.

CLI build (after Gradle wrapper is added by Android Studio or `gradle wrapper`):

```bash
./gradlew assembleDebug
```

## Security notes

- Bridge auth uses Basic auth (`opencode:<password>`).
- Keep host loopback by default; only expose remotely via a trusted tunnel/VPN.
- Do not log secrets. Store host credentials in encrypted storage (Keystore-backed) before production use.

## Next implementation steps

- Add QR camera scanner (ML Kit / ZXing) and parse `device-connect` payload.
- Persist multiple host profiles with Android Keystore.
- Add approval/form handling endpoints (`/api/permission`, `/api/form`).
- Add reconnect/backoff and foreground lifecycle SSE handling.
- Add model/agent selection and command palette.
- Harden TLS/cert validation and remove cleartext traffic for production.
