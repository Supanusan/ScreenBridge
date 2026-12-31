# ScreenBridge

**ScreenBridge** is a local Wi-Fi Android phone-to-Google TV screen mirroring system built with Kotlin, Jetpack Compose, MVVM, Android NSD/mDNS, WebSocket signaling, and WebRTC.

> **Current status:** Phase 2 – TV Discovery (Complete)  
> Both **ScreenBridge Mobile** and **ScreenBridge TV** build cleanly with `minSdk = 24` (Android 7.0 Nougat) and `targetSdk = 35` (Android 15). Local NSD/mDNS discovery (`_screenbridge._tcp.`) and manual IP fallback are implemented. WebSocket signaling, WebRTC streaming, and MediaProjection capture will be added in Phases 3–5.

## Applications

1. **ScreenBridge Mobile** (`:mobile`, `com.screenbridge.mobile`) – Installed on an Android phone. Will discover TV receivers, capture the screen using `MediaProjection`, and stream video via WebRTC.
2. **ScreenBridge TV** (`:tv`, `com.screenbridge.tv`) – Installed on Google TV / Android TV. Advertises itself on the local network, hosts the local WebSocket signaling server, and renders incoming WebRTC video with TV remote (D-pad) navigation.
3. **Shared Module** (`:shared`, `com.screenbridge.shared`) – Shared protocol constants, connection models, local network utilities, and consistent Jetpack Compose design system/logo.

## Technology Stack

- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose (Material 3)
- **Architecture:** MVVM with Coroutines & `StateFlow`
- **Build System:** Gradle Kotlin DSL (Gradle 8.11.1, AGP 8.7.3)
- **Minimum SDK:** API 24 (Android 7.0 Nougat)
- **Target / Compile SDK:** API 35 (Android 15)
- **Planned Streaming Stack:** Android NSD / mDNS (Phase 2), WebSocket signaling (Phase 3), WebRTC video-only (Phase 4), MediaProjection + foreground service (Phase 5)

## Project Structure

```text
ScreenBridge/
├── mobile/                  # Phone app (com.screenbridge.mobile)
│   └── src/main/java/com/screenbridge/mobile/
│       ├── ui/              # Jetpack Compose screens & ViewModel
│       ├── discovery/       # (Phase 2) NSD / mDNS discovery & manual IP
│       ├── signaling/       # (Phase 3) WebSocket signaling client
│       ├── streaming/       # (Phase 4) WebRTC sender pipeline
│       ├── capture/         # (Phase 5) MediaProjection screen capture
│       └── service/         # (Phase 5) Foreground capture service
├── tv/                      # Google TV / Android TV app (com.screenbridge.tv)
│   └── src/main/java/com/screenbridge/tv/
│       ├── ui/              # TV Compose UI & D-pad focus support
│       ├── discovery/       # (Phase 2) NSD / mDNS advertiser
│       ├── signaling/       # (Phase 3) Local WebSocket signaling server
│       ├── streaming/       # (Phase 4) WebRTC receiver & renderer
│       └── receiver/        # (Phase 3–6) Session lifecycle management
├── shared/                  # Shared library (com.screenbridge.shared)
│   └── src/main/java/com/screenbridge/shared/
│       ├── common/          # Protocol constants
│       ├── models/          # ConnectionState, ReceiverDevice
│       ├── network/         # Local IPv4 helpers (API 24+)
│       └── ui/              # Shared dark theme & ScreenBridgeLogo
├── docs/
│   └── architecture.md      # Architecture & compatibility overview
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Permissions (Phase 2)

| Module | Permission | Purpose |
|---|---|---|
| `:mobile`, `:tv` | `INTERNET` | Local Wi-Fi networking for signaling and WebRTC |
| `:mobile`, `:tv` | `ACCESS_NETWORK_STATE` | Detecting network connectivity and Wi-Fi changes |
| `:mobile`, `:tv` | `ACCESS_WIFI_STATE` | Local Wi-Fi state checks |
| `:mobile`, `:tv` | `CHANGE_WIFI_MULTICAST_STATE` | Acquiring a `MulticastLock` during NSD/mDNS discovery and advertising |

Additional permissions (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `POST_NOTIFICATIONS`) will be added in Phase 5 when screen capture is implemented.

## Build Instructions

Requires **JDK 17 or 21** (Android Studio's bundled JBR works) and **Android SDK API 35**.

```powershell
# Windows PowerShell
.\gradlew.bat :shared:testDebugUnitTest :mobile:assembleDebug :tv:assembleDebug
```

Output APKs:
- Mobile: `mobile/build/outputs/apk/debug/mobile-debug.apk`
- TV: `tv/build/outputs/apk/debug/tv-debug.apk`

## Development Roadmap

- [x] **Phase 1:** Project setup, Gradle configuration, manifests, basic mobile & TV launch screens
- [x] **Phase 2:** TV discovery (NSD / mDNS advertising & discovery + manual IP fallback)
- [ ] **Phase 3:** WebSocket signaling server (TV), client (mobile), and pairing
- [ ] **Phase 4:** WebRTC PeerConnection (SDP/ICE exchange + video test stream)
- [ ] **Phase 5:** MediaProjection screen capture & foreground service
- [ ] **Phase 6:** Stability, lifecycle recovery, UX polish, and documentation

## Known Limitations

- Audio mirroring is out of scope for the initial MVP (video only).
- Protected/DRM apps using `FLAG_SECURE` may display a black screen when captured; ScreenBridge does not bypass DRM or platform security restrictions.
- Physical Android 7.0 (API 24) and Google TV hardware verification has not yet been performed during Phase 1 setup.
