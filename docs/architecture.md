# ScreenBridge Architecture (Phase 1 Overview)

## Goals

ScreenBridge mirrors an Android phone screen (API 24+) to a Google TV / Android TV receiver over the same local Wi-Fi network without Google Cast or paid cloud streaming services.

## High-Level Data Flow (Target Architecture)

```text
Phone Screen
  └─> MediaProjection (single-use consent per session)
        └─> VirtualDisplay / Video Capture (foreground service)
              └─> WebRTC VideoEncoder (hardware preferred)
                    └─> WebRTC PeerConnection (encrypted media, host ICE candidates)
                          └─> Local Wi-Fi
                                └─> Google TV WebRTC Receiver
                                      └─> SurfaceViewRenderer (full-screen TV UI)
```

## Control & Discovery Plane

- **Discovery (Phase 2):** NSD / mDNS using service type `_screenbridge._tcp.` with manual IP fallback.
- **Signaling (Phase 3):** The TV receiver hosts a local WebSocket signaling server (default port `8765`). The mobile app connects as a client to exchange SDP offer/answer and ICE candidates after pairing verification.
- **Security (Phase 3+):** Pairing PIN/token validation on the TV signaling server and WebRTC encrypted media transport (DTLS-SRTP).

## Android Version Compatibility Strategy

- `minSdk = 24` (Android 7.0 Nougat)
- `compileSdk = 35` / `targetSdk = 35` (Android 15)
- Version-gated API usage (`Build.VERSION.SDK_INT`) for notification permissions (API 33+), foreground service types (API 29+/34+), and MediaProjection single-use session rules (API 34+).
- All Phase 1 dependencies (`core-ktx 1.13.1`, `lifecycle 2.8.7`, `activity-compose 1.9.3`, `compose-bom 2024.12.01`, `coroutines 1.9.0`) support `minSdk 24`.

## DRM & Protected Content

ScreenBridge uses standard Android `MediaProjection`. Content protected by DRM or `FLAG_SECURE` may appear black or refuse capture. No attempt is made to bypass platform protections.
