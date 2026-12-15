# Amoenus Launcher

🇬🇧 [English version](README.md)

![Amoenus Launcher – Startseite mit Neu bei Plex, Wetter und Favoritenleiste](screenshots/01-home.jpg)

**Amoenus** (lateinisch für „lieblich, anmutig“) ist ein schlanker, moderner Launcher für Android TV, geschrieben in Kotlin mit Jetpack Compose for TV. Der Schwerpunkt liegt auf der **Integration mit deinem eigenen Plex-Server**: Weiterschauen, neue Filme und neue Serien erscheinen groß auf der Startseite. Seit **Version 2.0** bringt Amoenus eigene **Mediatheken mit eingebautem Player** mit – deine Plex-Bibliotheken im Amoenus-Design, ohne Umweg über die Plex-App. Dazu kommen Benutzerprofile für die ganze Familie, eine frei einstellbare Favoritenleiste, Wetter, eigene Hintergrundbilder und ruhige dunkle Fenster mit Gold-Akzenten. Der Launcher ist schnell und sparsam und ersetzt auf Wunsch den Original-Launcher komplett.

**Getestet auf:**
- **Philips UHD Android TV (2021/22), Android 11:** läuft dort als Haupt-Launcher, ganz ohne den Original-Launcher (siehe [Original-Launcher deaktivieren](#original-launcher-deaktivieren-philips-tv))
- Xiaomi Mi Box 4, Android 9

## Funktionen

### Mediatheken & Player (neu in 2.0)
- **Mediatheken** als erste Kachel der Favoritenleiste: Startseite, Suche, Watchlist, Verlauf und alle Plex-Bibliotheken (Filme, Serien …)
- **Aufbau wie eine Detailseite:** großes Vorschaubild oben rechts, darunter Titel, Angaben, Technik (4K, HDR, Ton, Sprachen) und Beschreibung – die Reihen stehen unten, Bild und Text wechseln beim Wischen
- **Empfehlung** jeder Mediathek mit Info-Knopf, darunter **Fortsetzen** und **Zuletzt hinzugefügt**
- **Weiterschauen, Fortsetzen und Watchlist spielen sofort** an der gemerkten Stelle weiter (Serien: angefangene bzw. nächste Folge); nach Stopp oder Zurück landet man auf der Detailseite
- **Nackte Kacheln** ohne Beschriftung, der Fortschritt steht als Balken über der Reihe; Titel nur im Mediathek-Raster
- **Mediathek-Raster** mit Sortierung, „Ungesehen“, Kategorien und **Buchstaben-Leiste** rechts zum Springen
- **Detailseite:** Abspielen/Fortsetzen, Von vorne, Gesehen/Ungesehen, Watchlist, Staffeln und Folgen, ähnliche Filme
- **Eingebauter Player** (mpv und Media3): Direct Play zuerst, Ton durchreichen an AV-Receiver (Dolby Digital, Dolby Digital+ mit Atmos, DTS – je nachdem, was Fernseher und Receiver annehmen), Kapitel, Vorspann überspringen, nächste Folge (Symbol die ganze Folge sichtbar), Bildformat und Zoom, Qualitätsmenü, Anzeige des Datenflusses
- **Automatischer Decoder je Gerät:** „Android-Player + Zeitreparatur“, „Chip mit mpv“ oder „Software mit mpv“ wird passend zu Fernseher und Datei gewählt (z. B. Xvid/AVI, Dolby TrueHD). Eine eigene Wahl lässt sich je Film, Serie oder Ordner merken
- **Symbole in der Leiste:** wählbare Symbole links über dem Fortschritt für Anzeigemodus, Bild, Datenfluss, Testanzeige und Decoder (Einstellungen → „Symbole in der Leiste“); das Datenfluss-Fenster sitzt unten rechts
- **Begrenzter Puffer:** höchstens eine Minute oder 150 MB, je nachdem, was zuerst erreicht wird – genug für anspruchsvolle 4K-Filme, ohne den Speicher kleiner TV-Boxen zu füllen
- **Profil im Seitenmenü:** Plex-Home-Profil wechseln, **Server** mit CPU, Arbeitsspeicher, Bandbreite und laufenden Wiedergaben, Video und Audio, Fernzugriff mit Messung
- Dunkle Fenster, eigene Menü-Symbole mit kleinen Gold-Akzenten, Kacheln mit Glühen wie in der Favoritenleiste
- Eigener Prozess für Mediatheken und Player – der Launcher bleibt schlank

### Plex-Integration
- Einschalten unter Einstellungen → Interface → Player → **Plex Player** („Neu bei Plex“ und „Plex Weiterschauen“)
- **Einfache Anmeldung über plex.tv/link:** Der Fernseher zeigt einen 4-stelligen Code, den du am Handy oder Computer eingibst – kein Token-Kopieren. Der Zugang wird verschlüsselt auf dem Gerät gespeichert und nicht weitergegeben.
- Der Server wird automatisch gefunden: zu Hause im Heimnetz, unterwegs (z. B. in der Ferienwohnung) über das Internet
- Großes Titelbild auf der Startseite: **Weiterschauen**, **neu bei Plex (Filme)** und **neu bei Plex (Serien)**, mit ◀ ▶ zum Blättern
- Titel, Jahr, Laufzeit, FSK, Bewertung, Genres und Beschreibung direkt im Launcher
- Reihe „Weiterschauen“ mit Fortschrittsbalken über der Reihe
- OK spielt den Titel sofort im eingebauten Player weiter (oder öffnet ihn in der Plex-App, wenn sie als Player gewählt ist)
- Automatische Aktualisierung, Knopf „Aktualisieren“ und Bild-Cache, damit die Startseite sofort da ist

> 💡 **Tipp für das beste Erlebnis:** In der Plex-App die automatische Anmeldung einschalten. Dann bringt dich OK direkt zu deinem Titel, ohne dass die Plex-Benutzerauswahl dazwischenkommt:
> 1. Öffne die **Plex-App** auf dem Fernseher und wähle **deinen Benutzer**.
> 2. Öffne die **Einstellungen**.
> 3. Gehe auf **Mein Benutzerkonto**.
> 4. Schalte **Automatisch anmelden** ein.
>
> Je nach Version und Sprache der Plex-App kann die Bezeichnung leicht abweichen.

### Startseite & Favoriten
- Uhrzeit, Datum, Netzwerkanzeige, Sprachsuche und Eingänge in der Statusleiste, alles einzeln ein- und ausblendbar
- **Eingänge** zeigen nur die echten Anschlüsse (HDMI, Antenne, …) – funktioniert auf Fernsehern jeder Marke
- **Favoritenleiste mit 3 bis 8 Apps** plus Kachel „Alle Apps“, beim ersten Start liegt YouTube auf Platz 1
- **Wetter** für heute und morgen: Ort per Stadt oder Postleitzahl, Einheit °C · km/h oder °F · mph, Daten vom Deutschen Wetterdienst bzw. MET Norway

### Benutzerprofile
- **Mehrere Benutzer** auf einem Fernseher, jeder mit eigenem Hintergrund, eigenen Favoriten, eigener Sprache und eigenem Plex-Konto
- Vorname und Nachname (optional), **Foto** aus dem TV-Speicher oder vom USB-Stick oder Anfangsbuchstaben in einer Wunschfarbe
- Optionale **4-stellige PIN** pro Benutzer
- **„Wer schaut gerade?“** beim Einschalten des Fernsehers (abschaltbar)
- Profil-Knopf oben links auf der Startseite: Benutzer wechseln oder abmelden
- **Willkommensbildschirm** beim ersten Start: mehrere Benutzer einrichten oder einfach ein Profil für alle nutzen

### Alle Apps
- Alle installierten Apps als Raster
- App-Menü per langem OK-Druck oder Menü-Taste: öffnen, zu Favoriten hinzufügen oder entfernen, neu anordnen, ausblenden, App-Info, deinstallieren
- Liste der ausgeblendeten Apps zum Wiedereinblenden

### Aussehen
- **Dunkle Fenster:** Alle Fenster (Einstellungen, Eingänge, Alle Apps, Hintergrundbild-Auswahl, Dialoge) haben ein ruhiges dunkles Design mit goldenen Häkchen und kleinen Gold-Akzenten an den Symbolen. Sieht auf jedem Android TV gleich aus, auch mit Android 9 bis 11.
- **Apps-Design:** originale App-Farben oder **Monochrome Apps** (weiße Kacheln, dunkle Logos)
- **Lupe:** App-Kacheln wölben sich beim Auswählen
- **Hintergrundbilder:** 8 eingebaute (Nordlicht, Sonnenuntergang, Ozean, Wald, Lavendel, Mitternacht, Glut, Gletscher) oder **eigene Fotos** aus dem internen Speicher des Fernsehers importieren, auswählen und löschen

### System
- **Sprachen:** Deutsch, Englisch, Polnisch, Italienisch, Französisch, Spanisch, Niederländisch, Portugiesisch, Türkisch, Tschechisch – oder **„Wie Fernseher“**, dann folgt Amoenus der Sprache des Fernsehers
- Menü **„System und Home-Taste“**: Stand der Home-Taste (Häkchen) und direkter Weg zu den TV-Einstellungen
- **Info-Seite** (Einstellungen → Info): was Amoenus kann. Amoenus ist kostenlos und bleibt es auch.
- **Home-Taste:** eigene Bedienungshilfe „Amoenus Home-Taste“ für Geräte ohne Launcher-Auswahl. Ist Amoenus schon Standard-Launcher, beachtet der Dienst keine Tasten; sonst gehen die Lautstärketasten direkt durch, Gedrückthalten von Lauter/Leiser regelt also fortlaufend
- Sparsam: der Launcher selbst ist klein; die APK (etwa 25 MB) besteht fast nur aus dem Player-Kern. Bilder werden 30 s nach dem Wechsel in den Hintergrund freigegeben, eigene Fotos beim Import auf 1920 × 1080 verkleinert

## Vorschau zum Ausprobieren

**[Direkt im Browser ausprobieren →](https://lutor-pl.github.io/Amoenus-Launcher-2.0/vorschau/)** – eine kleine bedienbare Vorschau des Launchers (Startseite, Einstellungen, Kino-Amoenus-Mediathek, Detailseite und Player). Pfeiltasten, Enter und Esc, am Handy antippen. Quelle: [`vorschau/index.html`](vorschau/index.html). Alle Inhalte sind erfunden.

## Screenshots
Die Screenshots zeigen die deutsche Oberfläche (Profilseiten auf Englisch).

### Mediatheken (2.0)
Die Bilder der Mediatheken stammen aus den automatischen Tests – mit Platzhaltern statt echter Filmplakate.

| Empfehlung | Fortsetzen |
|---|---|
| ![Empfehlung](screenshots/v2/20-recommendation.jpg) | ![Fortsetzen](screenshots/v2/21-continue.jpg) |

| Zuletzt hinzugefügt | Startseite der Mediatheken |
|---|---|
| ![Zuletzt hinzugefügt](screenshots/v2/22-recently-added.jpg) | ![Startseite](screenshots/v2/29-media-home.jpg) |

| Detailseite Serie | Detailseite Film |
|---|---|
| ![Serie](screenshots/v2/23-detail-show.jpg) | ![Film](screenshots/v2/24-detail-movie.jpg) |

| Mediathek mit Buchstaben-Leiste | Watchlist |
|---|---|
| ![Mediathek](screenshots/v2/25-library-alphabet.jpg) | ![Watchlist](screenshots/v2/26-watchlist.jpg) |

| Server im Seitenmenü | Launcher: Weiterschauen |
|---|---|
| ![Server](screenshots/v2/27-server.jpg) | ![Launcher](screenshots/v2/28-launcher-continue.jpg) |

### Einstellungen
*Alle Screenshots zeigen erfundene Titel und gemalte Bilder.*

| Einstellungen | Oberfläche |
|---|---|
| ![Einstellungen](screenshots/02-settings.jpg) | ![Oberfläche](screenshots/03-interface.jpg) |

| Sprache | Statusleiste |
|---|---|
| ![Sprache](screenshots/04-language.jpg) | ![Statusleiste](screenshots/05-status-bar.jpg) |

| Plex-Kanäle | Alle Apps |
|---|---|
| ![Plex-Kanäle](screenshots/06-plex-channels.jpg) | ![Alle Apps](screenshots/07-all-apps.jpg) |

| Hintergrundbild | Info |
|---|---|
| ![Hintergrundbild](screenshots/08-wallpaper.jpg) | ![Info](screenshots/09-info.jpg) |

## Bauen
Voraussetzungen: JDK 17+, Android SDK (Platform 35).

```bash
./gradlew assembleRelease
```
Die APK liegt danach unter `app/build/outputs/apk/release/`. Signiert wird mit dem eigenen Schlüssel aus `keystore.properties` im Projektordner (nicht im Git). Fehlt die Datei, wird mit dem Debug-Schlüssel signiert (nur zum Testen).

## Installieren (Mi Box, Philips TV)
```bash
adb connect <IP-des-Geräts>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Original-Launcher deaktivieren (Philips TV)
> ⚠️ **Haftungsausschluss: Alles in diesem Abschnitt geschieht auf eigene Gefahr.** Ich übernehme keine Verantwortung und keine Haftung für Schäden, Datenverlust, Fehlfunktionen oder sonstige Probleme, die durch das Deaktivieren des Original-Launchers oder durch die folgenden Befehle entstehen. Wer die Befehle ausführt, tut das freiwillig und in eigener Verantwortung.
>
> Ohne Original-Launcher fehlen dessen Empfehlungen und Kacheln. Stürzt Amoenus ab oder wird es deinstalliert, zeigt der Fernseher nur noch einen einfachen Ersatz-Bildschirm. Lass ADB über das Netzwerk eingeschaltet, damit du alles wieder aktivieren kannst.

Getestet auf einem Philips UHD Android TV (2021/22) mit Android 11. Betroffen sind zwei Pakete:

| Paket | Was es ist |
|---|---|
| `com.google.android.tvlauncher` | Original-Launcher (Google-TV-Startseite) |
| `com.google.android.tvrecommendations` | Google-Empfehlungen, die nur der Original-Launcher anzeigt |

Die Pakete werden nur deaktiviert, nicht gelöscht. Du kannst sie jederzeit wieder einschalten.

### Verbinden
```bash
adb connect <IP-des-TVs>:5555
```

### Deaktivieren
```bash
# 1. Amoenus als Startbildschirm festlegen
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity

# 2. Original-Launcher deaktivieren
adb shell pm disable-user --user 0 com.google.android.tvlauncher

# 3. Google-Empfehlungen deaktivieren (optional)
adb shell pm disable-user --user 0 com.google.android.tvrecommendations
```

### Wieder aktivieren
```bash
# 1. Original-Launcher wieder aktivieren
adb shell pm enable com.google.android.tvlauncher

# 2. Google-Empfehlungen wieder aktivieren
adb shell pm enable com.google.android.tvrecommendations

# 3. Original-Launcher wieder als Startbildschirm festlegen
adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
```

### Prüfen
```bash
# Welcher Launcher ist aktiv?
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME

# Welche Pakete sind gerade deaktiviert?
adb shell pm list packages -d | grep -e tvlauncher -e tvrecommendations
```
Bei aktivem Amoenus steht beim ersten Befehl `app.amoenus.launcher/.MainActivity`.

## Home-Taste einrichten
Dauerhaft per ADB (empfohlen):
```bash
adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity
```
Oder auf der Box: Einstellungen → Geräteeinstellungen → Bedienungshilfen → „Amoenus Home-Taste“ einschalten.

## Entwickler
Amoenus Launcher wird von **Lutor** entwickelt – [github.com/Lutor-pl](https://github.com/Lutor-pl).
Copyright © 2026 Lutor.
