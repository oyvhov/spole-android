# Getting started with Spole

This guide applies to Spole 1.0.0-beta3.

## For viewers

1. Install the APK from [Spole Releases](https://github.com/oyvhov/spole-android/releases). Android may ask you to allow installation from the browser or file app you use.
2. Open Spole and select **Get started**.
3. If you received a setup link, open it or select **I have a setup link** and paste it. Check the server addresses; without a link, enter them manually.
4. Select **Approve on phone** and approve the displayed Quick Connect code in a Jellyfin client where you are already signed in, or choose username and password.
5. Spole opens Home after sign-in is confirmed. If Seerr was selected during setup, its personal login is completed in the same flow when the server supports it.

On TV, a phone remote-control app can make text entry easier. A setup link is not a login by itself; you still approve your own account.

### When setup stops

- **The link does not open the app:** install Spole first, then paste the link into setup.
- **The server does not respond:** check the address and confirm that the phone or TV can reach the server network.
- **Quick Connect is unavailable:** try username and password, or contact the server administrator.
- **Jellyfin works but Seerr fails:** Seerr must be connected to the same Jellyfin server and support the selected sign-in method. You can disable Seerr and sign in to Jellyfin alone, or use separate sign-ins.

## For people sharing the app

1. Create a separate Jellyfin account for each viewer and grant access only to the libraries they should use.
2. If viewers should request content, connect Seerr to the same Jellyfin server and check the user's permissions there.
3. Test the server addresses from the network the recipient will use. A local home address does not automatically work outside the home.
4. In Spole, open Jellyfin under **Settings -> Services**. Select **Share setup with a user** or **Copy setup link**.
5. Send the recipient the [APK link](https://github.com/oyvhov/spole-android/releases) and the setup link. The recipient signs in with their own account.

The setup link contains the Jellyfin address and, optionally, the Seerr address. It
does not contain passwords, access tokens or a user session. Addresses may still be
private, so share the link with its intended recipients rather than publishing a
screenshot. Never share Seerr administrator tokens with regular users.

## TV, tablet and phone

- **TV:** use the D-pad and OK. Back exits the current panel or screen. TV has its own settings categories and remote-first navigation.
- **Tablet:** wide windows provide side navigation and more room for content.
- **Phone:** bottom navigation and grouped settings are used for the smaller layout.

Accent colour, seasonal themes and visible Home rows can be adjusted in Settings.
On TV, the side panel can also be hidden until you navigate to the left edge.

## Stova

Stova kan opne ein Jellyfin- eller Emby-tittel direkte i Spole, anten som detaljar eller avspeling. Kontoen må alt vere logga inn i Spole. Ein kjend barnekonto kan opnast frå vaksenmodus; inne i barnemodus kan lenkja berre opne den aktive barnekontoen sitt eige innhald.

Integrasjonen brukar app-til-app-lenkjer med `spole://open`, retta mot `app.reelstack` (med `app.reelstack.debug` som utviklarreserve). Sjå [format, døme og kontoreglar](LAUNCHER_LINK.md). Funksjonen er førebels ikkje publisert, og instrumentering og manuell TV-kontroll står att; sjå [verifiseringa](VERIFICATION_LAUNCHER_LINK.md).

## Advent calendars

A series with one season of 22 to 31 regular episodes becomes an advent calendar in Spole. Find it with the calendar button on the series page, in the **Today's doors** row on Home (24 November to 24 December) or from Stova.

- Each calendar has its own picture and its own doors. Door n is episode n.
- Today's door is marked **Today**. During advent, doors after today's are locked; hold OK to open one anyway. Child profiles cannot.
- Opening a door swings it open and starts the episode. When you leave the player, you return to the same door. Doors you watch update when you come back.
- Next-episode autoplay in a calendar stops at today's door during advent, so it never opens a locked door.
- During advent the calendars' episodes are not listed in Continue watching and Next up. Long-press a card in Today's doors to remove its episodes from Continue watching or to hide the calendar from Home.
- Kids mode has the same row and the same calendars.

## Current features

- **Separate Jellyfin and Emby libraries:** each service keeps its own library, Continue Watching rows and playback state.
- **Cinematic detail pages:** backdrops, clearlogos, seasons, episodes, cast, age ratings, runtime, estimated finish time and visual ratings when supplied by the server.
- **Integrated playback:** audio and subtitle selection, file and quality selection, progress reporting and next episode. Direct playback is requested when possible, with audio-only or full server transcoding fallback when required by the device or media.
- **TV playback controls:** seeking, audio, subtitles, next episode and playback diagnostics. The Speed action is intentionally not part of the current OSD.
- **Offline on phone and tablet:** save a complete, directly compatible Jellyfin or Emby file from the player. **Downloads** shows its progress, Wi-Fi-only mode, pause/resume, retry and removal; a completed item plays from app-private storage. Downloads are not available on TV or in child mode.
- **Requests and personal calendar:** Seerr requests, upcoming episodes and digital movie premieres. Home shows the next event per series; Calendar shows the full 28-day agenda, date and type filters, and expandable episode batches. Titles without dates in this period appear below the agenda. Follow or hide a movie or series from its details.
- **Themes:** accent colours, Christmas and Halloween styling, with reduced-motion support.

## Updates and limitations

Use the app's update check or install a newer APK from Releases over the existing
installation. You do not need to uninstall first. Pre-release builds can contain bugs.

Format support depends on the Android device, player and server transcoding
permissions. Image-based subtitles may require burn-in. Intro and credits actions
require markers from the server; Emby uses its chapter markers. Live TV, music,
disc/ISO menus are outside this playback flow. Child mode,
QR display for setup links and short setup codes are not implemented.

Spole no longer connects directly to Sonarr or Radarr. Existing connections and keys
are removed during the upgrade, while Jellyfin, Emby, Seerr and personal settings
are kept. Seerr still uses its configured acquisition services on the server.
Calendar dates describe premieres, not a promise that a file is on your server.
Manual calendar follows are saved per profile and Seerr account on this device;
they do not sync between phone and TV. Kids mode does not expose Seerr or the calendar.

[Back to Spole](../README.md)
