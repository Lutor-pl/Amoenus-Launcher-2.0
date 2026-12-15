# Amoenus Launcher

🇩🇪 [Deutsche Version](README.de.md)

![Amoenus Launcher – home screen with New on Plex, weather and favorites bar](screenshots/01-home.jpg)

**Amoenus** (Latin for "lovely, graceful") is a lightweight, modern launcher for Android TV, written in Kotlin with Jetpack Compose for TV. Its main focus is **integration with your own Plex server**: Continue watching, new movies and new shows appear large on the home screen. Since **version 2.0** Amoenus comes with its own **media libraries and a built-in player** – your Plex libraries in the Amoenus look, without going through the Plex app. On top of that you get user profiles for the whole family, a customizable favorites bar, weather, your own wallpapers and calm dark windows with gold accents. The launcher is fast and light, and can fully replace the stock launcher if you want.

**Tested on:**
- **Philips UHD Android TV (2021/22), Android 11:** runs as the main launcher, with the stock launcher disabled (see [Disabling the stock launcher](#disabling-the-stock-launcher-philips-tv))
- Xiaomi Mi Box 4, Android 9

## Features

### Media libraries & player (new in 2.0)
- **Media libraries** as the first tile of the favorites bar: home, search, watchlist, history and all Plex libraries (movies, shows …)
- **Laid out like a detail page:** large preview image top right, title, details, tech info (4K, HDR, audio, languages) and description – the rows sit at the bottom, image and text follow your selection
- **Recommendation** for each library with an info button, followed by **Continue** and **Recently added**
- **Continue watching, Continue and Watchlist play right away** from where you left off (shows: the episode in progress or the next one); stop or back takes you to the detail page
- **Clean tiles** without captions, progress is shown as a bar above the row; titles only in the library grid
- **Library grid** with sorting, "Unwatched", categories and an **alphabet bar** on the right to jump
- **Detail page:** play/resume, from the start, watched/unwatched, watchlist, seasons and episodes, similar movies
- **Built-in player** (mpv and Media3): Direct Play first, audio passthrough to AV receivers (Dolby Digital, Dolby Digital+ incl. Atmos, DTS – depending on what the TV and receiver accept), chapters, skip intro, next episode (icon visible during the whole episode), aspect ratio and zoom, quality menu, data-flow display
- **Automatic decoder per device:** "Android player + time repair", "Chip with mpv" or "Software with mpv" is chosen to fit the TV and the file (e.g. Xvid/AVI, Dolby TrueHD). A manual choice can be remembered per movie, per show or per folder
- **Icons in the bar:** optional icons on the left above the progress bar for display mode, picture, data flow, test display and decoder (Settings → "Icons in the bar"); the data-flow window sits at the bottom right
- **Limited buffer:** at most one minute or 150 MB, whichever comes first – enough for demanding 4K films without filling the memory of small TV boxes
- **Profile in the side menu:** switch Plex Home profiles, **server** with CPU, memory, bandwidth and current streams, video and audio, remote access with speed test
- Dark windows, custom menu icons with small gold accents, tiles with the same glow as the favorites bar
- Separate process for libraries and player – the launcher stays light

### Plex integration
- Turn it on under Settings → Interface → Player → **Plex Player** ("New on Plex" and "Plex Continue watching")
- **Simple sign-in via plex.tv/link:** the TV shows a 4-digit code, you enter it on your phone or computer – no token copying. The access is stored encrypted on the device and never shared.
- Finds your server automatically: at home on your local network, away (e.g. at a holiday flat) over the internet
- Large hero banner on the home screen: **Continue watching**, **New on Plex (movies)** and **New on Plex (shows)**, browse with ◀ ▶
- Title, year, runtime, age rating, score, genres and synopsis right in the launcher
- "Continue watching" row with a progress bar above the row
- OK resumes the title right away in the built-in player (or opens it in the Plex app if that is selected as the player)
- Automatic refresh, a "Refresh" button and an image cache so the home screen shows up instantly

> 💡 **Tip for the best experience:** turn on automatic sign-in in the Plex app. Then OK takes you straight to your title, without the Plex user selection in between:
> 1. Open the **Plex app** on your TV and select **your user**.
> 2. Open **Settings**.
> 3. Go to **My account**.
> 4. Turn on **Sign in automatically**.
>
> The exact wording may differ slightly depending on the Plex app version and language.

### Home screen & favorites
- Time, date, network status, voice search and inputs in the status bar, each can be shown or hidden
- **Inputs** list only the real physical inputs (HDMI, antenna, …) – works on TVs of any brand
- **Favorites bar with 3 to 8 apps** plus an "All apps" tile; YouTube is in first place on first launch
- **Weather** for today and tomorrow: location by city or postcode, units °C · km/h or °F · mph, data from Deutscher Wetterdienst (Germany) and MET Norway (worldwide)

### User profiles
- **Several users** on one TV, each with their own background, favorites, language and Plex account
- First name and last name (optional), a **photo** from the TV storage or a USB stick, or initials with a color of your choice
- Optional **4-digit PIN** per user
- **"Who's watching?"** screen when the TV is switched on (can be turned off)
- Profile button in the top left corner of the home screen: switch user or sign out
- **Welcome screen** on first start: set up several users, or simply use one profile for everyone

### All apps
- All installed apps in a grid
- App menu with a long OK press or the Menu key: open, add to or remove from favorites, reorder, hide, app info, uninstall
- List of hidden apps to show them again

### Look & feel
- **Dark windows:** all windows (settings, inputs, all apps, wallpaper picker, dialogs) share a calm dark design with gold check marks and small gold accents on the icons. Works the same on every Android TV, including Android 9 to 11.
- **App design:** original app colors or **Monochrome apps** (white tiles, dark logos)
- **Magnifier:** app tiles bulge when selected
- **Wallpapers:** 8 built-in ones (Northern lights, Sunset, Ocean, Forest, Lavender, Midnight, Embers, Glacier) or **your own photos**: import, select and delete them from the TV's internal storage

### System
- **Languages:** German, English, Polish, Italian, French, Spanish, Dutch, Portuguese, Turkish, Czech – or **"Like TV"** to follow the TV's language
- **System and Home button** menu: Home button status (check mark) and quick access to the TV settings
- **Info page** (Settings → Info): what Amoenus can do. Amoenus is free and stays free.
- **Home button:** a dedicated accessibility service "Amoenus Home button" for devices without a launcher picker. If Amoenus is already the default launcher, the service ignores all keys; otherwise volume keys pass straight through, so holding Volume +/– changes the volume continuously
- Lightweight: the launcher itself is small; the APK (about 25 MB) is almost entirely the player core. Images are released 30 s after the launcher goes to the background; own photos are scaled down to 1920 × 1080 on import

## Interactive preview

**[Try it in your browser →](https://lutor-pl.github.io/Amoenus-Launcher-2.0/vorschau/)** – a small interactive preview of the launcher (home screen, settings, Kino Amoenus library, detail page and player). Arrow keys, Enter and Esc, or tap on a phone. Source: [`vorschau/index.html`](vorschau/index.html). All content is invented.

## Screenshots
The screenshots show the German interface (profile screens in English).

### Media libraries (2.0)
The library screenshots come from the automated tests – with placeholders instead of real movie posters.

| Recommendation | Continue |
|---|---|
| ![Recommendation](screenshots/v2/20-recommendation.jpg) | ![Continue](screenshots/v2/21-continue.jpg) |

| Recently added | Libraries home |
|---|---|
| ![Recently added](screenshots/v2/22-recently-added.jpg) | ![Home](screenshots/v2/29-media-home.jpg) |

| Show detail page | Movie detail page |
|---|---|
| ![Show](screenshots/v2/23-detail-show.jpg) | ![Movie](screenshots/v2/24-detail-movie.jpg) |

| Library with alphabet bar | Watchlist |
|---|---|
| ![Library](screenshots/v2/25-library-alphabet.jpg) | ![Watchlist](screenshots/v2/26-watchlist.jpg) |

| Server in the side menu | Launcher: Continue watching |
|---|---|
| ![Server](screenshots/v2/27-server.jpg) | ![Launcher](screenshots/v2/28-launcher-continue.jpg) |

### Settings
*All screenshots show invented titles and painted pictures.*

| Settings | Interface |
|---|---|
| ![Settings](screenshots/02-settings.jpg) | ![Interface](screenshots/03-interface.jpg) |

| Language | Status bar |
|---|---|
| ![Language](screenshots/04-language.jpg) | ![Status bar](screenshots/05-status-bar.jpg) |

| Plex channels | All apps |
|---|---|
| ![Plex channels](screenshots/06-plex-channels.jpg) | ![All apps](screenshots/07-all-apps.jpg) |

| Wallpaper | Info |
|---|---|
| ![Wallpaper](screenshots/08-wallpaper.jpg) | ![Info](screenshots/09-info.jpg) |

## Building
Requirements: JDK 17+, Android SDK (Platform 35).

```bash
./gradlew assembleRelease
```
The APK ends up in `app/build/outputs/apk/release/`. It is signed with your own key from `keystore.properties` in the project folder (not in Git). Without that file, the debug key is used (for testing only).

## Installing (Mi Box, Philips TV)
```bash
adb connect <device-IP>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Disabling the stock launcher (Philips TV)
> ⚠️ **Disclaimer: everything in this section is at your own risk.** I accept no responsibility and no liability for any damage, data loss, malfunction or other problems caused by disabling the stock launcher or by the commands below. Anyone who runs these commands does so voluntarily and on their own responsibility.
>
> Without the stock launcher you lose its recommendations and tiles. If Amoenus crashes or is uninstalled, the TV only shows a basic fallback screen. Keep ADB over network enabled so you can turn everything back on.

Tested on a Philips UHD Android TV (2021/22) with Android 11. Two packages are involved:

| Package | What it is |
|---|---|
| `com.google.android.tvlauncher` | Stock launcher (Google TV home screen) |
| `com.google.android.tvrecommendations` | Google recommendations, shown only by the stock launcher |

The packages are only disabled, not deleted. You can turn them back on at any time.

### Connect
```bash
adb connect <TV-IP>:5555
```

### Disable
```bash
# 1. Set Amoenus as the home screen
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity

# 2. Disable the stock launcher
adb shell pm disable-user --user 0 com.google.android.tvlauncher

# 3. Disable Google recommendations (optional)
adb shell pm disable-user --user 0 com.google.android.tvrecommendations
```

### Re-enable
```bash
# 1. Re-enable the stock launcher
adb shell pm enable com.google.android.tvlauncher

# 2. Re-enable Google recommendations
adb shell pm enable com.google.android.tvrecommendations

# 3. Set the stock launcher as the home screen again
adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
```

### Check
```bash
# Which launcher is active?
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME

# Which packages are currently disabled?
adb shell pm list packages -d | grep -e tvlauncher -e tvrecommendations
```
If Amoenus is active, the first command prints `app.amoenus.launcher/.MainActivity`.

## Setting up the Home button
Permanently via ADB (recommended):
```bash
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity
```
Or on the device: Settings → Device Preferences → Accessibility → turn on "Amoenus Home button".

## Developer
Amoenus Launcher is developed by **Lutor** – [github.com/Lutor-pl](https://github.com/Lutor-pl).
Copyright © 2026 Lutor.
