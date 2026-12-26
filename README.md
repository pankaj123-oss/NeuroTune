# NeuroTune 🎵

NeuroTune is a modern, feature-rich local music player for Android. Built with Kotlin, Jetpack Compose, and Material 3, it provides a gorgeous vinyl-inspired playback experience with fluid gestures, smooth animations, and robust background audio support powered by AndroidX Media3 ExoPlayer.

---

## ✨ Key Features

- **🎬 Animated Splash Screen**: A sleek gradient splash screen featuring an animated app logo, glowing aura, title typography, and dynamic equalizer sound waves.
- **📀 Draggable Up & Down Music Player Sheet**: Expandable bottom player sheet with real-time gesture dragging, fling velocity detection, backdrop scrim dimming, and system back-gesture support.
- **✨ Morphing Vinyl Disc Animation**: As you swipe down, the large spinning vinyl album art smoothly shrinks, translates, and docks into the mini player on the bottom-left — and expands back to the center on swipe up!
- **🎵 Floating Mini Player**: Persistent mini player featuring album art rotation, play/pause controls, and live progress tracking.
- **🎧 Equalizer & Audio Effects**: Built-in equalizer dialog powered by `AudioEffectsManager` to fine-tune your audio playback.
- **❤️ Favorites & Custom Playlists**: Mark songs as favorites and organize custom music playlists with Room database persistence.
- **🎛️ Media3 Background Playback**: Foreground service media session playback with notification controls and state restoration across app launches.

---

## 📱 App UI Showcase

| Splash Screen | Home & Mini Player | Vinyl Player |
| :---: | :---: | :---: |
| ![Splash Screen](screenshots/splash.png) | ![Home & Mini Player](screenshots/home.png) | ![Vinyl Player](screenshots/player.png) |

---

## 🛠️ Tech Stack

- **Language**: Kotlin
- **UI Toolkit**: Jetpack Compose & Material 3
- **Audio Playback**: AndroidX Media3 ExoPlayer & MediaSessionService
- **Local Persistence**: Room Database (Favorites & Playlists)
- **Preferences**: Preferences DataStore (Playback state & modes)
- **Dependency Injection**: Hilt
- **Image Loading**: Coil

---

## 📂 Project Structure

```text
app/src/main/java/com/pro/neurotune/
├── data/          # Room database, DAOs, entities, and preferences
├── di/            # Dependency injection modules
├── domain/        # App models and repository contracts
├── service/       # MediaSessionService, playback, and audio effects
├── ui/            # Compose screens, view models, and theme
│   ├── views/     # Home view, playlists, and song screen / draggable sheet
│   └── theme/     # Color schemes and typography
└── utils/         # Shared utilities and UI state types
```

---

## 🚀 Requirements & Build

### Requirements
- **Android Studio** (Koala or newer recommended)
- **Android SDK 35** (Compile & Target SDK)
- **Android 8.0 (API 26)** or newer device/emulator

### Build and Run

1. Clone this repository and open the project in Android Studio.
2. Let Android Studio sync the Gradle project dependencies.
3. Connect an Android device or start an emulator running API 26+.
4. Run the `app` configuration.
5. Grant audio file permissions when prompted so NeuroTune can scan and play local music.

To build a debug APK from the terminal:

```bash
# Linux / macOS
./gradlew assembleDebug

# Windows PowerShell
.\gradlew.bat assembleDebug
```

---

## 📄 License

All rights are reserved. Built with passion for Android development.
