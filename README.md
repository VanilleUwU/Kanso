# Kanso

Kanso is a minimal Android launcher built with Jetpack Compose and Material You.

## Features
- Dynamic color theming (Android 12+)
- Music widget
- Icon pack support

## Requirements
- Android 12+ (API 31+)

## Build
```/dev/null/bash#L1-2
./gradlew assembleDebug
./gradlew installDebug
```

## Project Structure
```/dev/null/tree#L1-12
app/src/main/java/com/vanilletee/minimallauncher/
├── MainActivity.kt
├── data/            # app data + repositories
├── ui/              # composables, screens, theme
├── viewmodel/       # state management
└── utils/           # helpers (icons, permissions, wallpaper)
```

## Permissions
- `QUERY_ALL_PACKAGES` to list installed apps
- Notification access for the music widget (optional)

### If something is not updateing
- Just press the back button or swipe from the side (automatic updates are WIP)

## License
Apache-2.0
