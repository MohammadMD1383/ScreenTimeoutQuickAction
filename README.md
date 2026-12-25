# Screen Timeout Quick Action

Change how long your screen stays on, from Quick Settings or from the app.

| | | |
|---|---|---|
| ![The app in light theme](docs/home-light.png) | ![Keep awake in dark theme](docs/keep-awake-dark.png) | ![Choosing what the tile does](docs/tiles.png) |

## What it does

- **Screen timeout tile**: a tap moves on to the next of the timeouts you picked, or opens a list to choose from.
- **Keep awake tile**: keeps the screen on for 15 minutes to 2 hours, or until you stop it, then puts your old timeout back. A notification shows the time left.
- **Custom timeouts**: anything from 10 seconds to 24 hours, next to the built-in ones.
- **Material 3 Expressive**: shapes that change with the timeout, light and dark themes, and your wallpaper colors on Android 12 and higher.

Works on Android 8.0 and higher.

## Setting up

1. Open the app and tap **Allow**, so that it may change the screen timeout.
2. Go to **Quick Settings tiles** and tap **Add to Quick Settings**. On Android 12 and lower, edit your Quick Settings and drag the tiles in.

Long-press a tile to open the app.

## Building

You need JDK 17 or higher and the Android 17 SDK (37.2).

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```
