# EngineX Remote Pro (Prime 4 / EngineX OS Companion Mod + Android App)

> **Wireless 4-Deck Booth Controller, Unified USB + Streaming AutoMix DJ Queue, and Authentic Denon Engine OS Booth Screen Lock** for [EngineX OS 5.4.0+](https://github.com/Cd1s/EngineX-OS).

---

## Downloads (Latest Release — v1.3.1 / APK v4.0.1)

- **Android Companion App (APK):** [`EngineX-Remote-v4.0.1.apk`](https://github.com/JaviLabarumDJ/EngineX-Remote-Pro/releases/latest)
- **EngineX OS Mod — 32-bit `armhf` (14 models):** [`enginex-remote-pro-1.3.1-armhf.tar.gz`](https://github.com/JaviLabarumDJ/EngineX-Remote-Pro/releases/latest)
  - Gen-1: PRIME 4, PRIME 4+, PRIME 2, PRIME GO, SC5000, SC5000M, SC6000, SC6000M
  - Gen-2 (`armhf`): SC LIVE 4, SC LIVE 2, Mixstream Pro, Mixstream Pro+, Mixstream Pro Go, PRIME GO+
- **EngineX OS Mod — 64-bit `arm64` (2 models):** [`enginex-remote-pro-1.3.1-arm64.tar.gz`](https://github.com/JaviLabarumDJ/EngineX-Remote-Pro/releases/latest)
  - Gen-2 (`aarch64`): PRIME 4 G2, RANE SYSTEM ONE

> **Hardware verification note:** Physically tested end-to-end on a **Denon PRIME 4 (`JC11`, EngineX OS 5.4.0.5)**. Other EngineX OS 5.4.0+ models share the same QML/bridge architecture and matching `armhf`/`arm64` binaries, though smaller screens or 2-deck units have not yet been physically verified on hardware.

---

## Features

### 1. Android Companion App (`EngineX Remote v4.0.1` — Kotlin + Jetpack Compose)
- **Automatic Session Re-Login**: Seamlessly re-authenticates with your deck after a reboot or Wi-Fi drop (`HTTP 401` / WebSocket recovery) without requiring a manual disconnect/reconnect.
- **Denon Prime 4 Hardware Aesthetic + 120 FPS Fluid Liquid Navigation**: curved Bezier liquid bottom bar synced live with horizontal swipe gestures (`HorizontalPager`) and reactive top ambient lighting matching the active deck's layer LED color.
- **Stage, A/B, 4-Deck & Pro Mixer Modes**:
  - Rotating 33⅓ RPM **Denon Jog Platter** with radial track progress arc, live BPM, Key, and remaining time LCD.
  - Circular illuminated **CUE** & **PLAY/PAUSE** hardware rings, BeatJump, Loop controls, live VU meters, and interactive waveform scrubbing.
  - **4-Part Illuminated Stems Matrix** (tap to mute/unmute, long-press to SOLO).
  - **Real Rotary DJ Potentiometer Knobs** (vertical drag + double-tap reset to `0 dB`) for Channel `HIGH / MID / LOW / FILTER` and **Output EQ**.
  - **4-Channel Vertical Aluminum Fader Console** + Master Crossfader.
- **Unified Music Browser & Smart AutoMix DJ Queue**:
  - Browse **local USB/SSD Engine DJ playlists (`m.db`, strictly read-only)** AND **Streaming services** logged into EngineX (`TIDAL`, `Deezer`, `Spotify`, `SoundCloud`, `Beatport`, `Apple Music`, `NetEase`, `Offline`, `NAS`).
  - Queue local + streaming songs together, reorder/shuffle/save setlists, configure `2/4/8/16`-bar transitions (`Sync BPM`, `Glide`, `Loop`), and trigger **Mix Now** using EngineX's native `/v1/enginex/automix/fade` hook.
- **Booth Screen Lock Control**:
  - 1-tap `LOCK` pill in the top bar + interactive **Slide-to-Lock** bar with miniature deck preview, custom on-screen message, OLED Dim Mode, and customizable 4-digit local emergency PIN.
- **Integrated Web Console & RMX Studio**:
  - Built-in cookie-synced WebView switching between EngineX Web Console (`:8080`) and **RMX Studio LPD8 (`:17840`)**.

### 2. EngineX OS Mod (`enginex-remote-pro` v1.3.1)
- **Authentic Denon Engine OS Booth Screen Lock (`ScreenLockOverlay.qml`)**:
  - Modal QtQuick.Controls `Popup` on `Overlay.overlay` (`z: 25000`, `Popup.NoAutoClose`) so touches always reach the PIN button cleanly even when locked directly from Engine OS's modal Control Center drawer.
  - Automatic **Day Mode (Light) / Night Mode (Dark)** theme adaptation using native `UIKit.Style` tokens, anti-aliased `Canvas` vector padlock, rotating Platter LCD, live Now Playing / Next Up bar, and reliable on-screen 4-digit PIN unlock.
  - **1-Tap `Bloquear Pantalla` Control Center Tile (`LockTile.qml`)** right next to the `Remote Pro` tile.
- **Zero-impact Safety Design**:
  - Pure Go static daemon (`CGO_ENABLED=0`, HTTP+WebSocket `:17910`, UDP LAN auto-discovery `:17911`).
  - **Never touches Engine's real-time audio thread** (uses EngineX's own `/v1/enginex/automix/fade` hook; immediately yields AutoMix fades if the DJ physically touches a jog/fader/EQ).
  - **Strictly read-only SQLite** (`mode=ro&_pragma=query_only(1)`) on `Engine Library/Database2/m.db`.
  - Always boots unlocked after a power cycle/restart.

---

## Quick Install

1. Open your deck's **EngineX Web Console** (`http://<DECK_IP>:8080`) → **Mods** → Upload the matching archive for your deck (`enginex-remote-pro-1.3.1-armhf.tar.gz` or `enginex-remote-pro-1.3.1-arm64.tar.gz`) → Enable **EngineX Remote Pro** → Restart Engine once.
2. Install `EngineX-Remote-v4.0.1.apk` on your Android phone (Android 8.0+).
3. Open **EngineX Remote** → tap **BUSCAR** (auto-discovers your deck over Wi-Fi UDP `:17911`) → enter your EngineX Console Access Code (`XXXX-XXXX`).

Or install both in one command from Linux/macOS:
```bash
./install_on_prime4_and_phone.sh <DECK_IP> <ACCESS_CODE>
```

---

## Build from Source

### Mod Helper (Go 1.26+)
```bash
cd mod
./build.sh
```

### Android App (Android SDK 35 + JDK 17)
```bash
cd android-app
./gradlew assembleRelease
```

---

## License

GPL-3.0-or-later. Unofficial community project for [EngineX OS](https://github.com/Cd1s/EngineX-OS), not affiliated with or endorsed by inMusic or Denon DJ.
