# Kotaro Watch — Implementation Plan

Kotaro Watch is a cozy, intimate Android streaming companion app wrapped in a soft lavender and deep violet aesthetic, designed around an existing `n.eko` watch-party instance (`https://watch.imrtl.dev`). When opened, it launches straight into the live room with zero dashboards, sign-up walls, or social clutter—delivering a fixed 16:9 video stage above an ergonomic mobile chat in portrait mode, and a YouTube/Twitch-style landscape fullscreen theater with a slide-in translucent chat side panel.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> All four core UX preferences from our clarification session are locked into this plan below. Review the visual layout, fullscreen chat behavior, and single-session WebView strategy before proceeding.

- **Confirmed Theme Default**: Starts following the **device system theme** (`Light` or `Dark`), with an instant **Dark Mode toggle** persisted across launches so you can switch between soft lavender daylight (`#F5F0FC`) and cozy dark violet (`#171322`) at any time.
- **Confirmed Portrait Header**: A **compact lavender top bar** with the Kotaro Watch title, live session indicator, Dark Mode toggle, reload button, and fullscreen trigger—keeping browser URL bars and clutter completely hidden.
- **Confirmed Portrait Proportions**: A **fixed 16:9 video player** pinned at the top with a **scrollable chat section** directly below it that smoothly resizes above the on-screen keyboard.
- **Confirmed Fullscreen Chat Style**: Tapping the **upper-right floating chat icon** in landscape fullscreen opens a **slide-in translucent side panel on the right** to read messages and reply without leaving the video; tapping outside the panel dismisses it.

---

## 1. Overview & Core Concept

- **What It Does**: Provides a mobile-first native Android shell around `https://watch.imrtl.dev` (`n.eko`), preserving its real WebRTC video/audio stream, remote shared browser controls, authentication, cookies, and live chat while reshaping the mobile viewport for comfortable portrait watching and immersive landscape fullscreen playback.
- **Target Audience / Persona**: Friends and movie-night groups using a shared `n.eko` virtual browser on phones, foldables, and tablets who want an effortless, cozy native companion rather than wrestling with desktop-sized web panels in a mobile browser.
- **Key Value**: One-tap launch straight into movie night with hardware-accelerated WebRTC streaming, keyboard-safe mobile chat, and distraction-free landscape fullscreen with an on-demand chat drawer.

---

## 2. User Experience & Visual Design

### Key User Flows

```
┌──────────────────────────────────────────────────────────────────────┐
│  App Launch -> Immediate WebView Load (https://watch.imrtl.dev)     │
└───────────────────────────────┬──────────────────────────────────────┘
                                │
        ┌───────────────────────┴───────────────────────┐
        ▼                                               ▼
  [Needs Room Auth]                              [Active Room Session]
  Native n.eko login                             Portrait Split Layout:
  renders cleanly inside                         1. Compact Lavender Header
  the rounded stage                              2. Fixed 16:9 Video Stage
        │                                        3. Chat Section Below
        └───────────────────────┬───────────────────────┘
                                │
                                ▼
              Tap Fullscreen (or Website Fullscreen)
                                │
                                ▼
        ┌───────────────────────────────────────────────┐
        │  Landscape Immersive Fullscreen               │
        │  - System bars hidden, auto-rotated landscape │
        │  - Video fills 100% of display edge-to-edge   │
        │  - Floating chat icon in upper-right corner   │
        │  - Subtle exit-fullscreen control             │
        └───────────────────────┬───────────────────────┘
                                │
                     Tap Floating Chat Icon
                                │
                                ▼
        ┌───────────────────────────────────────────────┐
        │  Slide-In Translucent Right Side Panel        │
        │  - Read live messages & send replies in-place │
        │  - Tap outside scrim or Back to close panel   │
        │  - Exit fullscreen restores Portrait + Split  │
        └───────────────────────────────────────────────┘
```

1. **Immediate Launch & Authentication**: Opening Kotaro Watch skips splash gates and homepages, immediately loading `https://watch.imrtl.dev`. Persistent cookies keep room logins intact across sessions; if authentication is needed, `n.eko`'s native login prompt appears directly inside the styled viewport.
2. **Portrait Movie Night View**:
   - **Compact Lavender Header**: Gently curved soft-purple header inspired by the reference aesthetic, displaying the Kotaro Watch emblem/title, a subtle connection status dot, a **Dark Mode moon/sun toggle**, a quick **Refresh** icon, and a **Fullscreen** icon.
   - **Top 16:9 Video Container**: Elevated rounded card (`20.dp` corners) holding the live `n.eko` stream and native player/remote-browser controls.
   - **Bottom Chat Container**: Elevated surface card (`20.dp` corners) directly beneath the video with comfortable spacing, scrollable chat history, and a pinned bottom message composer. When the Android keyboard opens, IME window insets smoothly shrink the chat region so the input bar stays visible without pushing the 16:9 video off-screen.
3. **Landscape Fullscreen Theater**:
   - Triggering fullscreen (via either the app's fullscreen button or `n.eko`'s built-in fullscreen button) locks orientation to landscape, hides Android system bars, and expands the video edge-to-edge.
   - A **floating translucent lavender chat pill/button** rests in the upper-right safe area.
   - Tapping it slides in a **translucent right-side chat panel** (`AnimatedVisibility` from the right) over the edge of the video so users can follow reactions and send messages without pausing or exiting fullscreen. Tapping the video area outside the panel dismisses it smoothly.
4. **Back Navigation & Tablet/Foldable Responsiveness**:
   - Android Back follows a natural priority chain: close fullscreen chat drawer -> exit landscape fullscreen -> step back in WebView history (if applicable) -> exit app.
   - On wider medium/expanded screens in portrait/tabletop posture, content respects adaptive `WindowSizeClass` spacing and safe cutout insets (`WindowInsets.safeDrawing`).

### Visual Identity & Theme

- **Aesthetic Direction**: Cozy, intimate private-cinema atmosphere blending plush lavender surfaces, gentle ambient purple elevation shadows, and smooth spring transitions (`< 300ms`).
- **Color Palette & Light/Dark Posture**:

| Token | Light Mode (Lavender Day) | Dark Mode (Cozy Violet Night) |
| :--- | :--- | :--- |
| `--background` | `#F5F0FC` (Soft Lavender Mist) | `#171322` (Deep Midnight Plum) |
| `--surface` | `#FFFFFF` (Crisp Card Surface) | `#221C35` (Elevated Velvet Plum) |
| `--surface-variant` | `#ECE3FA` (Tinted Lavender Card) | `#2D2545` (Soft Violet Container) |
| `--primary` | `#7651B8` (Royal Lavender) | `#A779E8` (Luminous Soft Violet) |
| `--primary-deep` | `#493078` (Deep Purple) | `#7651B8` (Rich Violet) |
| `--secondary` | `#B9A3E8` (Soft Lavender) | `#B9A3E8` (Soft Lavender) |
| `--accent` | `#A779E8` (Glowing Violet Accent) | `#C7A6F7` (Gentle Iris Highlight) |

- **Typography & Hierarchy**: Bundled local Google Fonts—**Plus Jakarta Sans** for clean, friendly UI headers, toggles, and labels paired with **Inter** for crisp chat legibility at comfortable mobile `sp` scales.
- **App Icon & Branding**: A custom adaptive launcher icon featuring a glowing soft-lavender cinema screen/cat-ear silhouette motif on a deep `#493078` purple backdrop, replacing the default launcher icon.
- **Interactive Feedback & Motion**: Spring-animated slide-in/out right chat drawer, smooth crossfade between light/dark themes, Material 3 touch ripples on all `>= 48.dp` targets, and a cozy pulsing lavender loading/reconnecting state with retry action if the network drops.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1: Single-Session `WebView` Architecture vs. Dual WebViews**
  - *Chosen Approach*: Maintain a **single** persistent `WebView` instance connected to `https://watch.imrtl.dev`, paired with an adaptive CSS/DOM layout coordinator and JavaScript chat bridge (`@JavascriptInterface`) for portrait split framing and fullscreen chat overlay.
  - *Why*: `n.eko` uses live WebRTC video/audio and WebSocket room state. Running two WebViews (one for video, one for chat) would create duplicate room participants, double bandwidth usage, and desynchronized login states. A single WebView preserves 100% of existing auth, cookies, WebRTC streams, and shared browser controls.
  - *Alternatives Considered*: Separate video & chat WebViews (rejected due to duplicate sessions/auth) or replacing `n.eko`'s UI with a custom WebSocket client (rejected because it breaks remote browser controls and violates keeping `watch.imrtl.dev` responsible for streaming and chat).

- **Decision 2: Dual Fullscreen Handling (App Trigger + Native HTML5 `onShowCustomView`)**
  - *Chosen Approach*: Support both the app's native Fullscreen toggle and `WebChromeClient.onShowCustomView` (when tapping `n.eko`'s built-in fullscreen button). When native HTML5 `customView` covers the WebView, the slide-in right Compose chat panel reads live messages and dispatches replies through the underlying WebView's active `n.eko` DOM session; when using the app's landscape layout mode, `n.eko`'s video fills 100% of the WebView and the right-side drawer surfaces live chat seamlessly.
  - *Why*: Users naturally tap either the app's fullscreen button or the website's own fullscreen button—both paths must deliver identical YouTube/Twitch-like landscape playback with the upper-right floating chat drawer.
  - *Alternatives Considered*: Disabling HTML5 `onShowCustomView` (rejected because users expect the website's native controls to work).

- **Decision 3: Theme Preference Storage**
  - *Chosen Approach*: Store the user's theme preference (`System`, `Light`, `Dark`) locally using Jetpack `DataStore` Preferences, defaulting to `System` on first launch.
  - *Why*: Lightweight, asynchronous, and durable across app restarts without requiring accounts or a database.
  - *Alternatives Considered*: In-memory state only (rejected because the dark mode toggle would reset on every movie night launch) or Room/Firestore (overkill for a single boolean/enum preference).

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Diagram

```
┌────────────────────────────────────────────────────────────────────┐
│  MainActivity (Edge-to-Edge, Orientation & System Bars Controller) │
└───────────────────────────────┬────────────────────────────────────┘
                                │
                                ▼
┌────────────────────────────────────────────────────────────────────┐
│  KotaroWatchViewModel (StateFlow)                                  │
│  - themeMode: System / Light / Dark  <──>  ThemePreferencesRepo    │
│  - isFullscreen: Boolean                    (DataStore)            │
│  - isFullscreenChatOpen: Boolean                                   │
│  - loadState: Loading / Ready / Error                              │
│  - liveChatMessages + sendChatMessage()                            │
└───────────────────────────────┬────────────────────────────────────┘
                                │
        ┌───────────────────────┴───────────────────────┐
        ▼                                               ▼
┌──────────────────────────────┐     ┌───────────────────────────────┐
│  Portrait Theater Layout     │     │  Fullscreen Landscape Theater │
│  - Compact Lavender Top Bar  │     │  - Full-Bleed Video /         │
│    (Title, Theme, Reload, FS)│     │    WebChrome CustomView       │
│  - Single WebView Host       │     │  - Upper-Right Floating       │
│    * Top 16:9 Video Frame    │     │    Chat Icon + Exit FS        │
│    * Bottom Chat Section     │     │  - Tap-Outside Scrim          │
│    * IME-Aware Resizing      │     │  - Slide-In Translucent Right │
└──────────────┬───────────────┘     │    Chat Side Panel            │
               │                     └───────────────┬───────────────┘
               └──────────────────┬──────────────────┘
                                  ▼
┌────────────────────────────────────────────────────────────────────┐
│  NekoWebViewController & JS Bridge                                 │
│  - Persistent CookieManager + WebRTC Permissions + Media Autoplay  │
│  - Safe Viewport/CSS Layout Coordinator (Login-Aware & Adaptive)   │
│  - MutationObserver Chat Sync -> Native Fullscreen Side Panel      │
└────────────────────────────────────────────────────────────────────┘
```

### Data Model & State

- **ThemePreference (`SYSTEM`, `LIGHT`, `DARK`)**: Persisted in `DataStore<Preferences>`. Combined with `isSystemInDarkTheme()` to resolve the active `KotaroWatchTheme`.
- **PlayerUiState**: Tracks `isFullscreen`, `isFullscreenChatOpen`, `hasCustomVideoView`, `pageTitle`, `loadProgress`, `connectionError`, and `canGoBack`.
- **ChatMessageItem**: Lightweight immutable snapshot (`id`, `author`, `text`, `timestamp`) synced from `n.eko`'s live chat feed for seamless rendering inside the native translucent right-side fullscreen drawer when `customView` overlays the WebView.

### Interactive Component & State Mapping

- **Dark Mode Toggle (Top Bar)**: Cycles/toggles between Light Lavender and Dark Violet (`ThemePreferencesRepo`), immediately updating both Compose Material 3 tokens and subtle injected CSS surface variables inside the WebView.
- **Portrait Video + Chat Split**: Keeps the single `WebView` mounted across orientation changes (`android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"` in manifest) so the WebRTC stream never disconnects or reloads when rotating between portrait and landscape fullscreen.
- **Fullscreen Transition**:
  - Entering fullscreen updates `isFullscreen = true`, requests `SCREEN_ORIENTATION_SENSOR_LANDSCAPE`, hides status/navigation bars via `WindowInsetsControllerCompat`, and hides the portrait top bar.
  - Tapping the **upper-right floating chat button** toggles `isFullscreenChatOpen = true`, sliding in the translucent right-side chat panel.
  - Tapping the **outside scrim** or pressing **Back** sets `isFullscreenChatOpen = false` first; pressing **Back** again (or tapping Exit Fullscreen) restores `SCREEN_ORIENTATION_UNSPECIFIED` / portrait and returns seamlessly to the 16:9 + chat layout without dropping the video stream.
- **WebView Runtime & Media Configuration**:
  - Enables `javaScriptEnabled`, `domStorageEnabled`, `mediaPlaybackRequiresUserGesture = false`, third-party & persistent cookies via `CookieManager`, and hardware acceleration.
  - Handles `WebChromeClient.onPermissionRequest` gracefully (only requesting Android `RECORD_AUDIO` runtime permission if the user explicitly activates microphone broadcasting inside `n.eko`; otherwise granting WebRTC media playback seamlessly).
  - Handles `onRenderProcessGone` and network errors with a lavender recovery card and instant Reconnect button.
