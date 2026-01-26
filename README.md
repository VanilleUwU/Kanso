# Kanso

Kanso is a minimal Android launcher built with Jetpack Compose and Material You 3 Expressive design.

## Features
- **Dynamic color theming** (Android 12+)
- **Music widget** with notification listener integration
- **Icon pack support** with custom icon loading
- **Customizable clock** with variable font settings (weight, width, slant, grad, rond)
- **Honeycomb app grid** on home screen (up to 7 favorites)
- **Widget support** with drag-to-place and resize capabilities
- **App drawer** with search and alphabetical categorization
- **Real-time app updates** - automatically detects app installations/uninstalls
- **Haptic feedback** for interactions
- **Settings** for grid columns, icon size, labels, and more
- **Material You 3 Expressive** design language throughout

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

## Known Issues
- Widget grid may occasionally show phantom collisions - try adjusting widget position slightly

## License
Apache-2.0
