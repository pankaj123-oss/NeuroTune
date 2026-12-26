# NeuroTune

NeuroTune is an Android music player for browsing and playing audio stored on your device. It is built with Kotlin and Jetpack Compose, with Media3 ExoPlayer handling playback.

## Features

- Browse and search the device's audio library
- Play songs with a queue, previous/next controls, shuffle, and repeat-one
- Continue playback through a media notification and Android media controls
- Save and restore the last played song, playback position, and playback modes
- Mark songs as favorites
- Create playlists and add or remove songs
- View song details and album artwork when available
- Adjust audio effects with the equalizer screen

## Requirements

- Android Studio
- Android SDK 35
- Android 8.0 (API 26) or newer for running the app

## Build and run

1. Clone this repository and open the project in Android Studio.
2. Let Android Studio sync the Gradle project.
3. Connect an Android device or start an emulator running API 26 or newer.
4. Run the `app` configuration.
5. Grant audio access when prompted so NeuroTune can find music on the device.

You can also build a debug APK from the project directory:

```bash
./gradlew assembleDebug
```

On Windows PowerShell, use:

```powershell
.\gradlew.bat assembleDebug
```

## Tech stack

- Kotlin
- Jetpack Compose and Material 3
- AndroidX Media3 ExoPlayer and MediaSession
- Room for favorites and playlists
- Preferences DataStore for playback settings and resume state
- Hilt for dependency injection
- Coil for image loading

## Project structure

```text
app/src/main/java/com/pro/neurotune/
├── data/          # Room database, DAOs, entities, and preferences
├── di/            # Dependency injection modules
├── domain/        # App models and repository contracts
├── service/       # MediaSessionService, playback, and audio effects
├── ui/            # Compose screens, view models, and theme
└── utils/         # Shared utilities and UI state types
```

## Permissions

NeuroTune requests access to audio files so it can show and play your local music. It also uses foreground media playback and notification permissions to support playback controls outside the app. Permission prompts and availability vary by Android version.

## License

No license has been added yet. All rights are reserved unless a license is added to this repository.
