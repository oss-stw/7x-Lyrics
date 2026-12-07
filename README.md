<p align="center"><img src="docs/brand/dash-lyrics-icon.svg" width="96" alt="Dash Lyrics icon"></p>

<h1 align="center">Dash Lyrics</h1>
<p align="center"><b>A modified version of <a href="https://github.com/c9hama/7x-Lyrics">7x Lyrics</a> by <a href="https://7xdevs.com">7X Devs</a></b></p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-6A4DF5" alt="License: GPL-3.0"></a>
  <img src="https://img.shields.io/badge/Android%20Auto-ready-6A4DF5" alt="Android Auto">
</p>

> **This is a fork, not the original.** Dash Lyrics is 7x Lyrics with changes made in
> December 2026 (listed in [NOTICE.md](NOTICE.md)). It is not affiliated with or supported by
> 7X Devs: please report problems with this version [here](../../issues), not to them. The
> screenshots below are from the original and show its old name, icon and player layout.

**Full-screen, time-synced lyrics for YouTube Music on your Android Auto car screen.**
See lyrics in your car while you drive: an Android Auto lyrics app that follows YouTube Music,
with karaoke-style highlighting and Arabic and Kurdish (right-to-left) support.

The line being sung is big and bright, the lines around it fade into the colours of the album
cover, and the whole thing scrolls in time with the song. Touch a line to jump there.

![Dash Lyrics on an 800×480 head unit](docs/screenshots/demo.gif)

> Screenshots and the animation use made-up demo songs and generated cover art (the app's debug-only demo mode),
> so no real lyrics or artwork live in this repository.

---

## Features

### Made for the car screen
- **Lyrics first.** The lyrics take the left 70% at full height; the album art, title and artist
  sit in the right 30%. On wide screens Android Auto puts Dash Lyrics next to your map
  ([why](#wide-screens-lyrics-next-to-your-map)), and the layout adapts to the panel it gets.
- **Smooth, readable scrolling.** The current line is large and bright, neighbours shrink and
  fade, and lines ease into place instead of jumping.
- **Colours from every cover.** The play button, progress wave and lyric tint pick up the album's
  main colour, behind a soft blurred (optionally slowly drifting) copy of the cover.
- **The same player as YouTube Music in Android Auto.** Play/pause pill at the left with previous
  and next beside it; like, shuffle, repeat (off / all / one) and dislike at the right, in the
  order YouTube Music lists them. They press YouTube Music's own buttons, so likes and modes are
  saved there.
- **Wavy progress bar** with the elapsed and total time at its end; tap anywhere on it to seek.

### Touch the lyrics
- **Drag** to read ahead or back (flick to glide); the view returns to the sung line after a few seconds.
- **Tap any line** to jump the song to it.

### Right-to-left songs
Arabic, Kurdish and other right-to-left lyrics align to the right and the optional karaoke
highlight fills from the right.

![Right-to-left lyrics](docs/screenshots/rtl-arabic.png)

### Lyrics from four places, best first
1. **Your own synced lyrics** (see tap-to-sync below), always used first.
2. **YouTube Music's own synced lyrics**, timed to the exact recording you're playing.
3. **[LRCLIB](https://lrclib.net)**, the open lyrics database.
4. **[LyricsTranslate](https://lyricstranslate.com)** as a last resort for unsynced text, strong
   for Kurdish songs (found via public artist pages only).

The next 5 songs in your queue are fetched ahead, so lyrics keep working in tunnels and dead zones.

### Fix timing in seconds
- **Tap-to-sync** (phone app): for songs nobody has synced lyrics for. The text is pre-filled when
  any source has it (or paste a LyricsTranslate link); press Start and tap once as each line begins.
  A **Music break** button marks instrumental parts. Saved on the phone for good.
- **Per-song nudge** (car screen): lyrics a beat early or late? Shift them in half-second steps;
  remembered for that song. A warning appears when the playing version's length doesn't match the
  lyrics' timing.

![Timing warning](docs/screenshots/timing-adjust.png)

### Watch the video (hidden)
The **Watch video** button is hidden in this fork, so the player matches YouTube Music's. The
code is still there: set `SHOW_VIDEO_BUTTON` in `LyricsRenderer.kt` to bring it back.

### Dash Browser (experimental)
The same install adds a second app to your Android Auto screen: **Dash Browser**, a full web browser
for the car.
- Home page with shortcuts (YouTube ad-free when possible, Google, Wikipedia) and your recent sites.
- Ad and tracker domains blocked on every site.
- Three ways to type, since the phone's keyboard can't appear on the car screen:
  - **Car keyboard** with English, Arabic and Kurdish layouts. It also types into text boxes on
    web pages, such as YouTube's search box.
  - **Voice search** through the car's microphone (allow the microphone on the phone the first time).
  - **Type on your phone**: a notification with a reply box; what you send opens on the car.

### Little things
- **Loading, not paused.** While a song loads, or the internet drops, the play button spins and shows
  *Loading…* or *Waiting for internet…* (YouTube Music itself only reports "paused").
- **Updates inside the app.** A daily check for new releases, a phone notification, and one-tap
  update (see [Install](#install)).
- ♪ during intros and instrumental breaks, detected automatically when the lyrics don't mark them.
- **Karaoke highlight** that sweeps across the current line (on by default; switch it off in the phone app).
- Lyrics size and moving/still background, set from the phone app.
- Keeps working with the phone locked; respects Android's "Remove animations".

---

## Install

1. **Build** the APK (see [Build](#build)) and install it on your phone. This fork has no
   published releases yet.
2. Open **Dash Lyrics** and tap **Grant notification access** (used only to see what YouTube Music is playing).
3. **Important:** install for Android Auto, then tap **Update** on Android's screen. Do this after
   every install or update, otherwise your car hides the app. Either:
   - **From a computer:** connect the phone with USB debugging on and run
     `tools/install-for-android-auto.ps1` (Windows) or `tools/install-for-android-auto.sh`.
     Give it the APK's path to install and fix the record in one go.
   - **On the phone:** start [Shizuku](https://shizuku.rikka.app/), then scroll down in Dash Lyrics
     and tap **Install for Android Auto**. With Shizuku running, in-app updates do it for you.

   The line under the button says what Android recorded and whether the car will show the app.
4. Android Auto settings → tap **Version** about 10 times → ⋮ → **Developer settings** → turn on **Unknown sources**.
5. Reconnect to the car and open **Dash Lyrics** (or **Dash Browser**) from the app grid.

From version 0.0.7 on, the app checks GitHub for new releases (once a day, and from **Check now**
in the phone app) and notifies you. **Update** downloads the new version and installs it; tap **Update** on Android's
screen to finish. With Shizuku running it installs the same way as "Install for Android Auto", so
the car keeps showing the app. Without Shizuku, run step 3 again afterwards.

This fork's builds are signed with a different key from the original Dash Lyrics, so uninstall the
original before installing one.

## How it works

- **Now playing:** reads YouTube Music's media session (title, artist, position, controls)
  through notification access.
- **Car screen:** real cars hide sideloaded Car App Library apps, so the car screen runs as a legacy
  Android Auto projection app using the unreleased Android Auto SDK (the same approach as
  [Fermata Auto](https://github.com/AndreyPavlenko/Fermata)), drawing every frame itself on a surface.
- **"Install for Android Auto"** makes Android's install record say "Play Store", which is what
  Android Auto checks. On Android 11+ it reads the *initiating* package, and for Google's package
  installer the *installing* package. An app that starts the installer itself and asks for the
  Play Store tag (the AAAD method) has the tag dropped on recent Android, and the record names the
  package installer. The tag is kept when ADB's shell starts the installer. So the app offers its
  APK through a read-only provider (shell and system installer only), and the shell, through
  Shizuku or a computer, starts Google's package installer on it:

  ```
  adb shell am start --user 0 -a android.intent.action.INSTALL_PACKAGE \
    -d content://com.aalyrics.view.handoff/apk -t application/vnd.android.package-archive \
    -p com.google.android.packageinstaller \
    --es android.intent.extra.INSTALLER_PACKAGE_NAME com.android.vending \
    --ez android.intent.extra.NOT_UNKNOWN_SOURCE true
  ```

  The record then reads installer `com.android.vending`, initiator
  `com.google.android.packageinstaller`. A plain `adb install` afterwards overwrites it.

## Wide screens: lyrics next to your map

On a wide car screen, Dash Lyrics opens in a large panel with your navigation app (Waze, Google
Maps) in a smaller panel beside it, so you can follow the road and the song at the same time.

### How it works

This is Android Auto's own wide-screen layout, not something Dash Lyrics draws. When the screen
is wide enough, Android Auto splits it: the app you open gets the main panel, and a column beside
it keeps a card from your **navigation app** (and sometimes the media player). Dash Lyrics only
receives the main panel's size and lays itself out to fit:

- a panel clearly wider than tall gets **lyrics on the left, cover and song details on the right**;
- a panel close to square gets the **stacked layout**: song details on top, lyrics in the middle,
  controls underneath. The controls shrink a little before any button is dropped; when one has
  to go, dislike goes first and like last.

Measured with Google's Desktop Head Unit:

| Screen | Typical cars | Dash Lyrics opens | Its area | Layout |
| --- | --- | --- | --- | --- |
| 800×480 | older 6–7" units | full screen | 800×400 | lyrics + cover |
| 1024×600 | 7" aftermarket | full screen | 1024×520 | lyrics + cover |
| 1280×480 | wide budget units | split, next to the map | 770×460 | lyrics + cover |
| 1280×720 | 7–9" factory screens | split | 770×700 | stacked |
| 1920×720 | 10–12" wide (e.g. 2024–25 Toyota Corolla) | split | wide panel | lyrics + cover |
| 1920×1080 | 10"+ full HD | split | 1155×1050 | stacked |

Portrait screens and 2560×1080 couldn't be tested: the Desktop Head Unit either doesn't offer
them or doesn't accept touches in portrait.

### Lyrics in the small panel: Dash Lyrics Card

To keep the map in the big panel and have the lyrics in the small one, open **Dash Lyrics Card**
from the car's app list instead of Dash Lyrics. Android Auto only lets a media app fill that side
panel, and it draws the card itself, so Dash Lyrics Card is a media app that mirrors YouTube Music:

- the cover becomes a small lyrics picture (previous, current and next line over the blurred cover);
- the title is the line being sung, with song and artist under it;
- play, pause, skip and seek are passed on to YouTube Music.

Android Auto shows the card for whichever media app you opened last, so open Dash Lyrics Card once
after the music starts. While the full Dash Lyrics screen is open the card shows the plain cover,
song and artist. The card has no like, shuffle or repeat buttons.

### Why Waze can be full screen and Dash Lyrics can't

Android Auto treats **navigation apps** specially. A navigation app such as Waze or Google Maps
owns the map: Android Auto can show it full screen, or shrink it into the side card while you use
another app. Every other kind of app (music, messaging, and Dash Lyrics) gets the main panel, with
the navigation card beside it on wide screens. The small panel only ever holds Android Auto's own
navigation or media card, which is why the lyrics get there through Dash Lyrics Card (above). Android Auto decides this from the app's category,
and apps can't ask for more space.

Dash Lyrics could only get the navigation treatment by declaring itself a navigation app, which it
doesn't do on purpose:

- The legacy projection app type that real cars allow for sideloaded apps (see above) has no
  navigation category. The Car App Library's navigation category exists, but real cars hide
  sideloaded Car App Library apps.
- Android Auto keeps one active navigation app. As a navigation app, Dash Lyrics would compete with
  Waze or Google Maps instead of sitting next to them.

So on wide screens you get both at once: lyrics in the big panel, your map beside it. On narrower
screens (about 1024 pixels wide or less) Android Auto shows one app at a time, so Dash Lyrics fills
the screen.

## Build

```sh
tools/fetch-aauto.sh        # downloads the Android Auto SDK (aauto.aar), not stored in git
./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk
```

Test without a car using Google's Desktop Head Unit at the car's resolution:

```sh
adb forward tcp:5277 tcp:5277
~/Library/Android/sdk/extras/google/auto/desktop-head-unit -c tools/dhu/car_800x480.ini
```

Other screen shapes are in `tools/dhu/`: `car_1280x720.ini`, `car_1280x500.ini`,
`car_1920x720.ini` (wide, like the Corolla) and `car_1920x1080.ini`.

The DHU allows sideloaded apps that real cars hide, so always confirm in the car.

### Code map

| Path | What |
| --- | --- |
| `source/` | Follows the player's media session, queue and custom actions |
| `lyrics/` | Sources (YouTube Music, LRCLIB, LyricsTranslate), matching, LRC parsing, caching, break detection |
| `LyricsEngine.kt` | Picks the current line, per-song timing, download-ahead |
| `car/LyricsRenderer.kt` | Draws the whole car screen |
| `car/legacy/` | Legacy Android Auto entry point used in real cars; Watch video (`AdFreeVideo.kt`: Invidious, ad skipper) |
| `car/browser/` | Dash Browser: car screen, keyboard, phone typing |
| `update/` | Release check, notification and one-tap update |
| `SyncEditorActivity.kt` | Tap-to-sync editor |
| `car/DemoMode.kt` | Debug-only demo songs for screenshots |

---

## Contributing

Bug reports, missing-lyrics reports and ideas are welcome in [Issues](../../issues) and
[Discussions](../../discussions). Pull requests too; please open an issue first for bigger changes.

## License

Dash Lyrics is free software under the [GNU General Public License, version 3](LICENSE), the
licence of the original project. You may share and change it under that licence; it comes with
no warranty.

- Original work: 7x Lyrics, copyright © 2026 7X Devs, <https://github.com/c9hama/7x-Lyrics>.
- Changes in this fork: copyright © 2026 the Dash Lyrics contributors. What was changed, and when, is in
  [NOTICE.md](NOTICE.md), along with the third-party parts and their licences.
- The source of every build is this repository. The Android Auto SDK (`aauto.aar`) is not part
  of it and keeps its own terms.

The same notices are in the app under **About and licence**.

---

Original app by **[7X Devs](https://7xdevs.com)**. This fork is maintained separately.

Not affiliated with Google, YouTube or any lyrics provider. YouTube Music
lyrics come from an unofficial API and the Android Auto SDK is unreleased, so updates on their
side can break either.
