# HayCast Cloudflare HTTPS Relay

HayCast uses a Cloudflare Worker with one Durable Object room per TV device. The Worker serves the mobile/tablet control page over HTTPS and forwards allowlisted API requests over an authenticated TV-initiated WebSocket. The TV never exposes its LAN port to the public internet.

## Deployed endpoint

- Worker: `haycast-relay`
- Origin: `https://haycast-relay.hayalos-relay.workers.dev`
- Device endpoint: `/v1/{32-character-tv-device-id}/`
- Health: `/health`

The Android TV app generates a persistent 128-bit device ID and 256-bit secret. The secret is stored in Android encrypted preferences backed by Android Keystore. The TV connects to the Worker using WSS and opens a short-lived pairing code. A phone/tablet opens the HTTPS QR URL, requests pairing, and waits for explicit TV approval. Each approved device receives its own 256-bit token and independent scopes. Approved device records are restored from the Durable Object when the TV reconnects after an app restart; TV-side permission changes update only that device; revocation invalidates only that device.

## Request flow

1. TV connects to `wss://.../v1/{deviceId}/?role=tv` with its secret in the Authorization header.
2. TV opens a ten-minute pairing code using `POST /pair/open`.
3. Phone opens `https://.../v1/{deviceId}/?pairCode=...`; the Worker serves the bundled HayCast PWA and creates one pending pairing request.
4. TV approves/rejects that request with per-device scopes. Permissions can later be edited or revoked independently for each paired phone/tablet.
5. PWA exchanges the pairing code for a scoped token.
6. PWA HTTP requests are authenticated and scope-checked by the Durable Object, then forwarded over WSS to the TV. The TV bridges each request into its existing local HayCast API using a separate per-device cookie session.

## Scope mapping

- `remote`: remote commands, text, touch and swipe
- `screen`: TV screen preview
- `apps`: app actions
- `player`: Player status and controls
- `content`: TV content catalogue and playback selection
- `media`: casting and file transfer APIs

The relay rejects unknown routes, unsupported methods, oversized request bodies, missing scopes, expired tokens, and revoked devices. It does not provide a general-purpose URL proxy.

## Limits and test status

- Phone-to-TV uploads use bounded chunks. TV-to-phone downloads stream in bounded WebSocket chunks, with backpressure on the TV client; long transfers still depend on the mobile network and Cloudflare runtime limits.
- A gamepad connected to the phone/tablet can use the browser Gamepad API to send mapped remote buttons. A gamepad connected directly to the TV remains subject to Android and individual game support.
- MediaProjection recording, microphone capture and Android playback capture remain subject to Android runtime consent, app capture policy, DRM and secure-window restrictions.
- BLE discovery still depends on compatible TV hardware and a browser supporting Web Bluetooth in a secure context.
- The Cloudflare Worker deployment and source are updated through the connected account. Physical TV/phone interoperability, mobile-network failover, long-duration reconnects and large-file transfer still require real-device testing.

## Optional TURN relay for WebRTC

The screen-streaming path always includes the public STUN fallback. If a TURN server is provisioned, the Worker can issue short-lived coturn REST credentials (HMAC-SHA1, five-minute expiry) independently to the TV and paired phone. The shared secret is never returned to either client. Without both settings, the clients continue with STUN only.

Configure the TURN service's shared-secret authentication, then set these Worker secrets (comma-separated URLs are supported):

```sh
npx wrangler secret put HAYCAST_TURN_URL
npx wrangler secret put HAYCAST_TURN_SECRET
```

Example URL value: `turn:turn.example.net:3478?transport=udp,turns:turn.example.net:5349?transport=tcp`. Replace the example host with the TURN service you operate. Do not commit the shared secret or TURN credentials to this repository. After configuring the secrets, deploy the Worker; TV and phone clients request fresh ICE configuration at connection time. If TURN is not configured or returns no valid URLs, STUN fallback remains enabled.


## Live stream quality and diagnostics

The paired-phone viewer offers four bitrate profiles for the TV-to-phone WebRTC video track:

- Auto: 1.5 Mbit/s, up to 24 FPS
- Low: 450 kbit/s, up to 15 FPS
- Medium: 1 Mbit/s, up to 20 FPS
- High: 2.5 Mbit/s, up to 24 FPS

The selected profile is sent as a bounded signaling control message over the already-authenticated phone socket and the existing `screen` scope. The TV applies the bitrate and frame-rate limits to the active video sender; it does not change capture resolution. The viewer also reports received resolution, measured frame rate, estimated incoming bitrate and selected ICE-pair round-trip time when the browser exposes those WebRTC statistics. These values are diagnostics, not guaranteed network throughput. Profile changes require an active live stream. Physical-device and constrained-network testing is still required.

## Deploy

From this folder, run `npx wrangler deploy` after authenticating Wrangler to the Cloudflare account. The Durable Object SQLite migration is declared in `wrangler.jsonc` for a fresh environment. Existing deployments must retain the already-applied migration rather than replaying it.
