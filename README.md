<div align="center">
  <h1>Luctify</h1>
  <h3>Shine a light on your sound</h3>
  <p>A privacy-first Android YouTube Music &amp; local audio client designed by <a href="https://github.com/5344Luc">Louie (5344Luc)</a>, built on the <a href="https://github.com/MetrolistGroup/Metrolist">Metrolist</a> playback engine.</p>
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
> <details>
>   <summary>Using Luctify to access YouTube Music may violate YouTube's Terms of Service.</summary>
>   <p>You use Luctify at your own risk. You are solely responsible for any consequences. Contributors are not liable for damages, claims, or actions against your account.</p>
> </details>
>
> YouTube Music is region-restricted. If the service is unavailable in your region, you may need a VPN, proxy, or DNS change to access it.

## Highlights

- **Signature Luctify UI:** Fixed translucent blurred top bar pinned across **Home**, **History**, **Library**, and **Local**; Play Store-style full-width rounded bottom navigation bar; floating translucent mini player; **Plus Jakarta Sans** typography; light default **Stepped Cadence** app icon; and themed empty playlist covers.
- **5 Full Player Styles & Visual Pickers:** Choose from **Luctify**, **Modern**, **Vintage**, **Classic**, and **Minimal** player layouts using interactive visual preview cards in **Settings → Appearance → Player Style**, plus swipe left/right on artwork to skip tracks and **Lock screen full controls**.
- **Local Files (Device & SD Card):** Dedicated **Local** tab scanning all audio files across internal storage and mounted SD cards with folder browsing, storage filters, sorting, auto-refresh, and **Excluded folders** rules in **Settings → Storage** to skip voice/call recordings.
- **Local-First Profile & Onboarding:** Left-side **Profile Drawer** with editable display name, photo upload, and **6 illustrated cartoon avatar presets**, plus a guided first-run onboarding flow with profile creation and favorite artist selection.
- **Theme & Accent Studio:** 6 DaisyUI-inspired dark presets (**Night**, **Dim**, **Forest**, **Dracula**, **Sunset**, **Abyss**), 8 accent colors, and Material You / song artwork adaptive theming.
- **Privacy-First Android Build:** Supports **Android 7.0+ (API 24+)** with all Sentry crash-reporting telemetry removed.
- **Full Music Experience:** Ad-free YouTube Music streaming (with or without signing in), offline downloads, synchronized lyrics with translation & romanization, **LuctifyEQ** built-in equalizer, Shazam music recognition, Listen Together, Discord Rich Presence, Last.fm / ListenBrainz scrobbling, and Google Cast / DLNA / SONOS casting.
- **Built-in Updater:** Automatically checks for new Android releases from `5344Luc/Luctify`.

## Download & Changelog

- Download the latest signed APK from [GitHub Releases](https://github.com/5344Luc/Luctify/releases/latest).
- See what's new in [CHANGELOG.md](CHANGELOG.md).

## Support Luctify

Luctify is free and open-source under **GPL-3.0**. Support Luctify's UI redesign and ongoing Android updates on Ko-fi:

[![Buy Louie a Coffee](https://img.shields.io/badge/Ko--fi-Buy%20Louie%20a%20Coffee-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/5344louie)

## Attribution & Open Source Credits

Luctify is a modified derivative of **[Metrolist](https://github.com/MetrolistGroup/Metrolist)** (baseline `v14.0.1`), licensed under the **GNU General Public License v3.0** ([LICENSE](LICENSE)).

| Project | Contribution |
| --- | --- |
| [Metrolist](https://github.com/MetrolistGroup/Metrolist) | Upstream YouTube Music client foundation & architecture |
| [InnerTubeX](https://github.com/MetrolistGroup/innertubex) | YouTube streaming & extraction engine |
| [MusicRecognizer](https://github.com/aleksey-saenko/MusicRecognizer) | Music recognition through the Shazam API |
| Lyprio | Lyrics provider |
| [metroserver](https://github.com/MetrolistGroup/metroserver) | Listen Together real-time synchronization backend |

## Branding & Redistribution Notice

Luctify’s source code is licensed under **GPL-3.0** ([LICENSE](LICENSE)) and includes attribution notices in [NOTICE](NOTICE). If you rebuild and publicly redistribute a modified fork:
- Please use your own app name, icon, `applicationId`, updater URL, and support links (do not impersonate official **Luctify** builds).
- Preserve GPL-3.0 licensing and attribution to both **Luctify (`5344Luc`)** and **Metrolist (`MetrolistGroup`)**.
- For redistribution notices, branding inquiries, or questions, contact **devlcu88007@gmail.com**.

---

> [!NOTE]
> This project is not affiliated with, funded, authorized, or endorsed by YouTube, Google LLC, or MetrolistGroup. All trademarks belong to their respective owners.
