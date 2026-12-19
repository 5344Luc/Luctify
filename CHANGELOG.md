# Changelog

All notable changes to **Luctify** are documented in this file.

---

## [26.14.1219] - 2026-12-19

- **Up next.** See the next song and its assigned singers at the bottom of the Karaoke player. Tap the preview in portrait or fullscreen to sing now, change singers, add a duet partner or remove that turn with Undo.
- **Fullscreen Karaoke.** Playback controls now sit below the video so the lyrics stay clear. Adjust key and speed, open the queue or seek with the wavy progress bar.
- **Playback gestures.** Double-tap the left or right side to skip back or ahead 10 seconds. Swipe vertically on the left for brightness or on the right for volume.

---

## [4.3.8] - 2026-12-19

- **Karaoke playback.** Karaoke now requires video and keeps the stream active when you minimize and reopen the player. If video is unavailable, playback no longer switches to audio only.
- **Karaoke player.** Adjust key and speed, open the queue and see who sings next from the portrait player.
- **Singer queue.** See singer and duet names on each turn. Tap a queued song to sing now, move it up next or remove it without losing other singers' reservations.
- **Karaoke header.** The blur now fades out above the genre filters so For You, OPM and other choices stay clear.
- **Cache cleanup.** Clearing the cache during playback keeps the current song readable and prevents cleared tracks from returning after a legacy import.

---

## [4.3.7] - 2026-12-18

- **Singing stats.** Explore your streaks, most-sung songs, favorite artists and milestones over a preset or custom date range. Share a summary, queue your top songs or save them to a songbook.
- **Karaoke completion tracking.** Cover 80% of a song to count it as completed. Repeating a section counts only once toward completion. You can pause tracking in Privacy.
- **Karaoke navigation.** Find your activity in the same layout as Music Mode, with matching translucent top and bottom bars.
- **Your Artists.** Browse beyond the first 24 suggestions, load more search results and select as many artists as you like.
- **Listening history.** Review your weekly summary, filter recent plays and explore daily listening charts and top songs in Insights.
- **Search and Local Music.** Reach song recognition, recent searches and genre shortcuts faster. Play or shuffle local tracks and see filenames when titles are missing.

---

## [4.3.6] - 2026-12-17

- **Luctify Pulse.** Instant Mix now shows layered cover art and separate buttons to play your mix or identify a song. Pulse colors follow your theme.
- **Song recognition.** Animated rings and a live waveform respond to the music. When a match appears, tap Play, mark it as a favorite, add it to a playlist, or listen again.
- **Home and Your Library.** Category filters now share the same layout, spacing, and colors.
- **Karaoke navigation.** Karaoke now uses the same navigation layout as Music Mode, with a live queue count and space for the mini-player above the bar.

---

## [4.3.5] - 2026-12-16

- **Your Library.** Browse saved playlists, artists, albums, podcasts, and recently added music in separate sections. Use the filters at the top to explore each category.
- **Quick access.** Reorder or hide shortcuts, check live counts, and pin favorite items to your library.
- **Your Artists.** Tap + to discover, search for, and add several artists without leaving your library.
- **Your Playlists.** Create playlists from the section header and swipe through covers with smoother animations that snap into place.
- **Home icon.** Fixed a bug that showed the library icon when Home was selected.

---

## [4.3.4] - 2026-12-15

- **Cloud Sync.** The profile drawer shows when you're offline, when Discord or Facebook sign-in is in progress, and when a sign-in attempt fails.
- **Account controls.** Check your last sync time, sync now, or open your account controls to sign out. Builds without Cloud Sync configured explain why sign-in is unavailable.

---

## [4.3.3] - 2026-12-14

- **Karaoke navigation.** Sing, Search, Queue, and Songbook share a consistent header, fixed bottom navigation, and Music Mode typography. Removed redundant page titles.
- **Karaoke playback.** Now Playing shows when a video is buffering. Karaoke retries interrupted streams automatically and resumes when the video is ready.
- **Now Playing options.** Music and Karaoke share a compact, expandable options sheet with quick actions and a volume slider with mute and restore. Music keeps Instagram and Facebook Story sharing together and can save a Now Playing card as a JPEG.
- **Karaoke controls.** Use the options sheet to manage Songbook favorites, collections, downloads, and the Karaoke queue. Adjust key and tempo independently on supported playback routes.

---

## [4.3.2] - 2026-12-12

- **Sing.** Pick up where you left off with Sing Again, browse personalized mixes, and filter recommendations by genre. The dashboard shows singer controls and the shared mini-player.
- **Queue.** See who's singing now and who's up next. Reorder requests, assign singers, set turn reminders, and save or restore a queue through a collection.
- **Search.** Browse karaoke genres, keep separate recent searches for each singer, and use live suggestions or voice input. Compare the top match with other versions and filter by Downloaded or Songbook.
- **My Collections.** Create collections with custom cover art, pin and sort them, and switch between grid and list views. Sing or queue a whole collection, or move and copy songs between collections.
- **Favorites.** Search and sort each singer's favorites, filter for offline songs or duets, download missing videos, and undo accidental removals.
- **Downloaded.** Play saved videos offline, see real transfer progress and storage usage, retry failures, and remove video files while keeping Favorites and collection memberships. Download settings include Wi-Fi only and a mobile-data prompt.
- **Music Mode.** Leaving Karaoke stops video playback and switches the player back to Audio. If you had music queued, the previous track returns paused at its saved position. If the music queue was empty, the mini-player stays hidden.
- **Release notes.** The installed version's full notes are available offline in About, Updates, and the What's New sheet after an upgrade.

---

## [4.2.0] - 2026-12-11

- **Upstream Baseline** Metrolist `14.0.1` · InnerTubeX `v0.14.0`

### Karaoke Mode

- **Host and join rooms.** Play videos on the host device while singers queue songs from their own phones. The room sheet shows the invite code, members, join requests, playback status, and queue. Minimize it to a flat strip of overlapping avatars.
- **Save videos for offline playback.** Download individual videos or entire Songbook collections. Song rows show their download status, and collections show how many videos are saved. Failed transfers retry with a fresh stream, and warnings dismiss after 1.2 seconds.
- **Customize singer profiles.** Use a photo or a cartoon avatar, and keep each singer’s favorites and collections under their own profile.
- **Adjust Karaoke settings.** Set offline video quality and choose whether to open the full player automatically when a turn starts.
- **Refined layout.** Song artwork drives Material You colors. The Karaoke mini player sits above the fixed bottom navigation.

---

## [4.1.0] - 2026-12-10

- **Upstream Baseline:** Metrolist `14.0.1` · InnerTubeX `v0.13.2`

### New Features & Enhancements
- **Pinned Local Folders on Home:** Pin folders from internal storage or mounted SD cards in **Local** directly to **Home** below Instant Mix. Supports duplicate folder names across different storage volumes, renders offline in airplane mode, shows **"SD card unavailable"** with disabled playback when an SD card is removed, and routes taps directly into the pinned folder.
- **Customize Home Order:** Added a **Customize Home** sheet on Home to switch between **My music first** and **Discover first**, persisted across restarts.
- **Play from Current Song’s Folder:** Added a **Play from this folder** action in Luctify player controls for local tracks, reusing the shared volume-aware folder lookup and queue builder (hidden for streaming tracks).
- **Karaoke Mode (BETA):** Added a **Karaoke Mode (BETA)** toggle in the **Profile Drawer** that switches the Top Bar and Bottom Bar into a dedicated YouTube Videoke workspace (**Sing**, **Search**, **Queue** with reserved count badge, and **Saved**), locks playback to video mode with keep-screen-on, and automatically restores your last Music Mode song when exiting or closing the app.
- **Instagram & Facebook Story Sharing Fix:** Fixed a cancelled coroutine on menu dismissal, added `ClipData` URI grants and `source_application` extras, switched Story cards to fresh timestamped JPEG files, and routed Facebook Story sharing reliably via direct package `ACTION_SEND`.
- **Attribution Updates:** Updated the Profile Drawer and About footers to **Luctify · Maintained by Louie (5344Luc)** and listed **InnerTubeX by MetrolistGroup** separately in About.

---

## [3.0.2] - 2026-12-07

- **Upstream Baseline:** Metrolist `14.0.1` · InnerTubeX `v0.13.2`

### New Features & Enhancements
- **Spotify-Style Wrapped Hub & 8-Chapter Story:** Tapping **Wrapped** now opens a dedicated **Wrapped Hub** right inside Luctify's fixed top bar, floating mini player, and bottom navigation bar — featuring a 2-column quick-access grid, an animated concentric-wave hero banner (**"Your 2026 Wrapped — Let's go"**), and **"Made for you"** posters. Entering Story Mode reveals 8 animated chapters including the new **Sound Aura & Listening Personality** slide and a **Bento Summary** card, with the current Luctify vector logo on exported share summaries.
- **6 Material You Lock Screen Player Templates:** Added a dedicated `LockScreenActivity` launched from `MusicService` on screen-off while playing, featuring 6 Material You templates (**Editorial** default, **Vinyl**, **Compact Card**, **Lyrics**, **Poster**, **Minimal OLED**), an animated **Squiggly** seek slider, inline **Queue** & **Lyrics** toggle buttons, visual template preview cards in **Settings → Player & Audio**, and an in-app **OEM Setup Guide** for Xiaomi/HyperOS, Samsung One UI, Oppo/Realme, Vivo/Infinix/Tecno, and Pixel devices.
- **100% Dynamic Onboarding & Speed Dial Seeding:** Redesigned first-run onboarding into a streamlined **5-slide** experience with feature highlights, a zero-hardcoded **Pick your favorite artists** step (minimum 6 artists, no maximum limit, live related-artist expansion on tap, offline retry/skip), and automatic seeding of your picked artists' best hits directly into Home **Speed Dial**.
- **Interactive Swipe Cover Preview:** Swiping left or right on the full player artwork now smoothly slides in the **next** or **previous** song's cover art, title, and artist in real time.
- **Audio Quality & Mini Player Defaults:** Added **M4A (AAC)** (`MP4`) as an option in **Settings → Player & Audio → Audio quality** (keeping **Auto / Opus** as default), enabled **Artwork progress circle** (`showExpressiveMiniPlayerProgress`) and **Lock screen full controls** by default, and upgraded the playback notification channel to `VISIBILITY_PUBLIC` for reliable lock-screen media templates.

---

## [3.0.1] - 2026-12-04

- **Upstream Baseline:** Metrolist `14.0.1` · InnerTubeX `v0.13.2`

### Fixes
- **History Tab Top Spacing:** Fixed the **History** search and **Newest** sort filter bar (and pull-to-refresh indicator) overlapping behind the fixed blurred top bar.
- **In-App What's New Sheet:** Stripped auto-generated GitHub `Full Changelog` commit links from `ReleaseNotesSheet` and added a clean bulleted fallback so release highlights always display properly.

---

## [3.0.0] - 2026-12-04

- **Upstream Baseline:** Metrolist `14.0.1` · InnerTubeX `v0.13.2`

### UI Redesign & Navigation
- **Fixed Translucent Top Bar:** Replaced the collapsing top bar with a static, blurred single-row header pinned consistently across **Home**, **History**, **Library**, and **Local** (hiding on **Search**), featuring Profile, Settings, Wrapped, and horizontally scrollable mood chips.
- **Full-Width Rounded Bottom Navigation Bar:** Replaced the floating pill with a full-width rounded translucent bottom bar (`26.dp` top corners, subtle progressive blur, animated pill indicator, and high-contrast labels) with **Home**, **History**, **Library**, **Local**, and **Search**.
- **Mini Player & Layout Harmony:** Refined the mini player (`58.dp` height, `16.dp` corners, `0.94` surface alpha, soft `0.5.dp` border) floating cleanly `6.dp` above the bottom bar; aligned **History** edge-to-edge under the fixed header and standardized `36.dp` filter chips and `12.dp` list thumbnails.
- **Light Default App Icon & Empty Library Artwork:** Updated the default launcher icon to the light variant and redesigned empty library/newly created playlist thumbnails with themed Material 3 gradients and circular icon badges.

### Local Files (Internal Storage & SD Card)
- **Local Files Tab:** Replaced the **Together** bottom nav tab with **Local**, scanning all audio files across internal storage and mounted SD cards (`MediaStore` multi-volume support) with native queue playback, `SD card` badges, **All / Internal / SD card / Folders** filters, sorting (**Title / Artist / Duration**), auto-refresh, and per-track actions (*Play next*, *Add to queue*, *Exclude folder*, *File info*).
- **Excluded Folders Setting:** Added **Settings → Storage → Local Files → Excluded folders** (with default recording/voice-note exclusions and a folder picker) to automatically skip recorded audio files.

### Full Player Styles, Gestures & Lock Screen
- **5 Full Player Styles + Visual Pickers:** Expanded **Settings → Appearance → Player Style** to **5 styles** (**Luctify** default, **Modern**, **Vintage**, **Classic**, **Minimal**) and replaced text-only dropdowns for Player Style, Background, and Progress Bar with interactive visual preview cards.
- **Swipe Left/Right to Skip Tracks:** Enabled artwork and mini-player horizontal swipe to skip **Next / Previous** by default instead of seeking forward/backward.
- **Lock Screen Full Controls:** Added a **Lock screen full controls** toggle in **Settings → Appearance → Player Style** to show full playback controls directly on the lock screen while music is playing.

### Profile Drawer, Onboarding & About
- **Left-Side Profile Drawer:** Replaced the centered profile dialog with a left-side `ModalNavigationDrawer` featuring editable local profile name & photo, **6 illustrated cartoon avatar presets**, **Buy Louie a coffee** Ko-fi card, **Backup and sync**, **Statistics**, **Integrations**, **Listen Together**, and bottom-pinned YouTube Music sign-in actions.
- **Redesigned First-Run Onboarding:** Added **Create your profile** (name + 6 cartoon avatar presets or photo upload) and a required **Pick your favorite artists** step (minimum 3 artists with live search, saved to your local library) before entering Home.
- **About & Settings Cleanup:** Made the About screen logo dynamically follow the active theme, added tap-to-copy diagnostics on the version badge and a **Report an issue** link, updated the footer to **Luctify UI & Design by Louie (5344Luc) · GPL-3.0**, and removed redundant legacy Metrolist navigation/player toggles.

---

## [2.101.1] - 2026-12-02

- **Upstream Baseline:** Metrolist `14.0.1` · InnerTubeX `v0.13.2`

### Theme Engine & Typography
- Bundled **Plus Jakarta Sans** (`Regular`, `Medium`, `SemiBold`, `Bold`) as the default font and tightened the entire Material typography scale.
- Replaced Metrolist's default dark mode with **6 curated dark presets** (**Night** default, **Dim**, **Forest**, **Dracula**, **Sunset**, **Abyss**) and **8 accent colors** (**Amber** `#F5A30A` default, **Green**, **Cyan**, **Violet**, **Rose**, **Sky**, **Lime**, **Coral**).
- Preserved **Song artwork adaptive colors** on top of dark surface themes when Material You + Song artwork colors are enabled.
- Built a unified **Theme & Accent Studio** card in **Settings → Appearance** showing Mode, Dark Presets, and Accent Colors in one layout.

### Logo & App Icons
- Applied the minimalist **Stepped Cadence** vector logo sized inside Android's adaptive safe zone.
- Replaced all 9 app icons with crisp vector variants: **Luctify Amber** (default), **Cyan**, **Violet**, **Emerald**, **Rose**, **Sky**, **Obsidian**, **Light**, and **Coral**.

### Home, Navigation, Mini Player & Now Playing
- **Home Screen (4-App Fusion):** Added the **Luctify Pulse** instant mix hero card (Play + Shazam Recognize), styled mood chips, and Tidal-style editorial section headers.
- **5-Button Floating Navigation Bar:** Enabled floating pill navigation by default with **Home**, **History**, **Library**, and **Together** inside the pill plus a separate floating **Search** button (long-press for Shazam).
- **Opaque System Navigation Bar:** Made Android's built-in bottom navigation bar solid on non-fullscreen screens (auto-hides in fullscreen and PiP).
- **Floating Capsule Mini Player & Now Playing:** Redesigned the mini player into an `18.dp` floating capsule with accent wavy ring + bottom progress bar; added a Tidal-style codec/bitrate/EQ pill and unified accent controls.

### Profile, Listen Together & Attribution
- **Local-First Profile Popup:** Editable on-device **Local Profile**, direct **Buy Louie a Coffee** Ko-fi card (`https://ko-fi.com/5344louie`), 1-tap **Backup & Sync**, and a **YouTube Music Sign-In Liability Warning** before optional Google/token login.
- **Listen Together:** Reimagined into a unified hero card, single grouped Host/Join card, and cohesive room cards.
- **Open Source & Fixes:** Added **Based on Metrolist** GPL-3.0 credit card, `NOTICE` file, updated `README.md`, fixed Discord default text and escaped apostrophes/quotes, and added `*.jks` to `.gitignore`.

---

## [1.100.0] - 2026-12-01

- **Upstream Baseline:** Metrolist `14.0.1` · InnerTubeX `v0.13.2`

### Initial Luctify Release
- Reimagined as **Luctify** with a clean sun-pulse icon and *"Shine a light on your sound"* identity.
- Lightweight, redesigned onboarding flow across all setup steps.
- Squiggly seek bar with `3.dp` thickness enabled by default.
- Privacy-first Android build with all Sentry crash-reporting telemetry removed.
- Built-in **LuctifyEQ** equalizer, Spotify-style 2-column Speed Dial with country trending charts, 3-attempt tokenless/SABR download fallback, and streamlined Android-only architecture.
