# HayCast Relay

Cloudflare Worker + Durable Objects relay for HayCast remote pairing. The production Worker is deployed as `haycast-relay` under the `hayalos-relay.workers.dev` subdomain.

Endpoint: `https://haycast-relay.hayalos-relay.workers.dev/v1/{32-char-device-id}`

The TV client must establish the authenticated `role=tv` WebSocket using a locally generated 256-bit secret. Phones pair with short-lived codes approved on the TV, then reconnect with their issued token. Do not commit device secrets or phone tokens.

This source defines the relay protocol; the Android TV WebSocket bridge and browser transport still need to be integrated and tested before remote control is considered operational.
