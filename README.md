<!--
Luctify — Music Streaming & Karaoke

Based on Metrolist.
Modified by: Louie Cabataña
Email: luc.cabatana5344@outlook.ph
Copyright (c) 2026 Louie Cabataña (modifications)

Modifications include Luctify-specific features,
interface redesigns, and functionality enhancements.
-->

<div align="center">
  <h1>Luctify</h1>
  <h3>Shine a light on your sound</h3>
  <p>An Android music player for YouTube Music, local &amp; SD-card audio, and YouTube Videoke — Developed and maintained by <a href="https://github.com/5344Luc">Louie (5344Luc)</a>.</p>
  <p>
    <a href="https://github.com/5344Luc/Luctify/releases/latest">
      <img src="https://img.shields.io/github/v/release/5344Luc/Luctify?style=for-the-badge&color=F5A30A" alt="Latest Release" />
    </a>
    <a href="https://ko-fi.com/5344louie">
      <img src="https://img.shields.io/badge/Ko--fi-Buy%20Louie%20a%20Coffee-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white" alt="Buy Louie a Coffee on Ko-fi" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge" alt="GPL-3.0 License" />
    </a>
  </p>
</div>

---

> [!WARNING]
> Luctify no longer supports linking a YouTube Music account. Streaming through Luctify may still violate [YouTube’s Terms of Service](https://www.youtube.com/t/terms), even without signing in.
>
> YouTube Music availability varies by region. If streaming is unavailable where you live, you can still play local files and music stored on your SD card.

## Highlights

### Music Mode

- **Luctify Pulse** brings Instant Mix and song recognition together on Home. Tap the play icon to start your mix or the waveform icon to identify a song. The card pairs layered cover art with colors from your Material 3 theme.
- **Identify a song** shows animated rings, a live waveform, and elapsed time while listening. When a match appears, tap **Play**, save it as a favorite, add it to a playlist, or listen again. Open History to revisit past matches.
- **Your Library** groups saved playlists, artists, albums, podcasts, and recent additions. Use the same filter layout as Home, swipe through playlist covers, or tap **+** beside **Your Artists** to find and follow artists.
- **Quick access** puts Liked songs, Downloaded, My Top 100, Uploaded, Cached, and Pinned within reach. Tap the pencil to reorder or hide shortcuts. Long-press a library item to pin it.
- **Local** lets you browse internal storage and SD cards, exclude folders, and pin folders to Home for offline listening. Use **Play from this folder** in the player to start a folder mix. Choose **My music first** or **Discover first** to arrange Home.
- **Playback** includes ad-free YouTube Music streaming without sign-in, offline downloads, synchronized lyrics with translation and romanization, and the built-in LuctifyEQ equalizer.

### Karaoke Mode (Beta)

Open the **Profile Drawer** and select **Karaoke**. Music and Karaoke share the same navigation layout, with the mini-player above the bottom bar.

| Tab | What you can do |
| --- | --- |
| **Sing** | Revisit songs in Sing Again and browse personalized mixes. |
| **Search** | Find a karaoke video by song or artist, or browse by genre. |
| **Queue** | See who sings next and manage upcoming songs. The tab badge shows how many songs are waiting. |
| **Songbook** | Browse saved songs, singer collections, and downloads. |

Karaoke keeps its queue separate from Music Mode. Adjust key and tempo on supported playback routes. Switch back to Music to return to your previous song.

### Personalization and sharing

- **Appearance** includes Plus Jakarta Sans typography, eight accent colors, and six dark presets. Choose Night, Dim, Forest, Dracula, Sunset, or Abyss, or let Material You or the current artwork guide your colors.
- **Now Playing** offers Luctify, Modern, Vintage, Classic, and Minimal layouts, plus six lock screen templates. Swipe the artwork to change tracks or share a Story card to Instagram or Facebook.
- **Profile and Wrapped** let you personalize your name and photo, choose from six illustrated avatars, and revisit your listening history in an eight-chapter Wrapped Story.
- **Connected listening** supports Listen Together, Discord Rich Presence, Last.fm and ListenBrainz scrobbling, and Google Cast, DLNA, and Sonos playback.

## Download & Changelog

Luctify supports **Android 7.0 and later (API 24+)**. The built-in updater checks this repository's GitHub releases. The Android build omits Sentry crash reporting.

- [Download the latest signed APK](https://github.com/5344Luc/Luctify/releases/latest)
- [Read the changelog](CHANGELOG.md)

## Support Luctify

Luctify is free and open-source under **GPL-3.0**. Support Luctify's ongoing Android development on Ko-fi:

[![Buy Louie a Coffee](https://img.shields.io/badge/Ko--fi-Buy%20Louie%20a%20Coffee-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/5344louie)

## Credits & License

- **Luctify** — Developed and maintained by **Louie (5344Luc)**
- Core architecture derived from **[Metrolist](https://github.com/MetrolistGroup/Metrolist)** (GPL-3.0) by MetrolistGroup
- YouTube Music dependency: **[InnerTubeX](https://github.com/MetrolistGroup/innertubex)** by MetrolistGroup
- Listen Together backend: **[metroserver](https://github.com/MetrolistGroup/metroserver)** by MetrolistGroup
- Music recognition: **[MusicRecognizer](https://github.com/aleksey-saenko/MusicRecognizer)** (Shazam API)
- Lyrics provider: **Lyprio**

## Branding & Redistribution Notice

Luctify’s source code is licensed under **GPL-3.0** ([LICENSE](LICENSE)) and includes attribution notices in [NOTICE](NOTICE). If you rebuild and publicly redistribute a modified fork:
- Please use your own app name, icon, `applicationId`, updater URL, and support links (do not impersonate official **Luctify** builds).
- Preserve GPL-3.0 licensing and attribution to both **Luctify (`5344Luc`)** and **Metrolist (`MetrolistGroup`)**.
- For redistribution notices, branding inquiries, or questions, contact **devlcu88007@gmail.com**.

---

> [!NOTE]
> This project is not affiliated with, funded, authorized, or endorsed by YouTube, Google LLC, or MetrolistGroup. All trademarks belong to their respective owners.

<div align="center">
  <sub>Luctify v4.3.6<br/>Developed and maintained by Louie (5344Luc) · GPL-3.0</sub>
</div>
