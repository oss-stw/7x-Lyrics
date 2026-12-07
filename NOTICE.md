# Notices

Dash Lyrics is a modified version of **7x Lyrics** by 7X Devs
(<https://github.com/c9hama/7x-Lyrics>, copyright © 2026 7X Devs), licensed under the
GNU General Public License, version 3. This fork is distributed under the same licence; the full
text is in [LICENSE](LICENSE). It comes with no warranty.

Dash Lyrics is not affiliated with, endorsed by or supported by 7X Devs.

## Changes from the original

Changes copyright © 2026 the Dash Lyrics contributors, starting from the original at commit
`c044c37`. The full history is in this repository's commits.

| Date | Change |
| --- | --- |
| 2026-12-06 | "Install for Android Auto" hands the install to ADB's shell (Shizuku, or a script from a computer) through a new read-only APK provider, so Android records the Play Store as installer. In-app updates point at this fork. |
| 2026-12-06 | Phone app rebuilt with a Material You interface drawn in code; the layout XML and the 7X colour theme were removed. |
| 2026-12-07 | Car screen: player controls rearranged to match Android Auto's media player; the Watch video button is hidden; a debug-only preview of the car screen was added. |
| 2026-12-07 | The media-card mode (lyrics in Android Auto's small panel) was switched back on as a separate car app. |
| 2026-12-07 | Phone app: Android Auto card moved to the top and shown as an error until done; explanatory text trimmed; karaoke highlight on by default. |
| 2026-12-07 | Renamed from 7x Lyrics to Dash Lyrics, with new icons and an About and licence screen. The 7X Devs name, logo mark and website link were removed from the app, apart from the credit to the original. |

## Third-party parts

| Part | Licence |
| --- | --- |
| [Shizuku API](https://github.com/RikkaApps/Shizuku-API) (`dev.rikka.shizuku:api`, `provider`) | Apache License 2.0 |
| [AndroidX](https://developer.android.com/jetpack/androidx) libraries (core, activity, lifecycle, media, car app, fragment) | Apache License 2.0 |
| [Kotlin](https://kotlinlang.org) standard library and kotlinx.coroutines | Apache License 2.0 |
| [Material Symbols](https://fonts.google.com/icons) icon shapes drawn on the car screen | Apache License 2.0 |
| Google's Android Auto SDK (`aauto.aar`) | Not open source and not in this repository; fetched at build time by `tools/fetch-aauto.sh` and used under its own terms |

The Apache License 2.0 is at <https://www.apache.org/licenses/LICENSE-2.0>.
