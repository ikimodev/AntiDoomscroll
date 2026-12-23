# AntiDoomscroll

Daily time limits for Instagram Reels, YouTube Shorts and TikTok on Android, based on
[AwayDoomscrollin' v1.5.1](https://github.com/ResolveCommunity/AwayDoomscrollin/tree/v1.5.1)
by Resolve Community.

[![Download Android APK](https://img.shields.io/badge/Download-Android_APK-2EA44F?style=for-the-badge&logo=android&logoColor=white)](https://github.com/ikimodev/AntiDoomscroll/releases/download/preview-0.1.2/AntiDoomscroll-0.1.2-debug.apk)

**Preview 0.1.1 users need a fresh install of 0.1.2** because the signing
certificate changed. Uninstalling 0.1.1 clears its local settings and usage.

## Daily timers

1. Enable Accessibility protection and turn on protection for Instagram, YouTube or TikTok.
2. Open **Apps** and select the app's daily timer.
3. Swipe either number row horizontally, or tap an adjacent number. Choose a
   limit from **00:01** to **23:59** and save it. **00:00** turns the timer off.

Each timer counts time in its short-video viewer while the app is in the
foreground. Usage is stored on the device and resets at local midnight.
When time runs out, AntiDoomscroll blocks detected Reels and Shorts viewers.
On TikTok, the limit covers the video feed while leaving app navigation
available. An opened full-screen video closes when the time runs out.
Turning the timer off restores the app's baseline protection mode.

The Android Accessibility protection service must be active in the background.
You can close the AntiDoomscroll screen. If the service stops, the timer
settings show a paused message and a link to Accessibility settings.

The timers and other protection features rely on accessibility information.
Updates to the apps, Android, or the phone's software can affect detection.

## What it covers

Instagram and YouTube have two baseline modes for use with the timer off.
TikTok has one baseline mode.

| App | Both modes | Balanced | Strict |
|---|---|---|---|
| Instagram | Home and Explore are covered and the Reels tab is blocked. Messages and account search stay open; the suggested grid under keyword search results is covered. | Profiles, profile posts, Stories, Highlights and your Saved, Liked and Reposted lists stay open. One Reel you open from a chat, a profile, a Story or a link in another app can be watched with its comments; moving to the next video closes it. | Profile posts are covered. Reels, including those shared in messages, Stories and Highlights are blocked. Saved, Liked and Reposted lists are closed. |
| YouTube | Home is covered and the Shorts tab is blocked. Search results, channels, playlists, the You tab and long videos stay open. | Subscriptions stay open. One Short opened from Subscriptions, search, a channel or a link can be watched with its comments; moving to the next video closes it. | Subscriptions are covered. All Shorts are blocked, wherever they are opened. |

TikTok: browsing, messages, profiles, search and comments stay open. The first
swipe to the next video in a video feed takes you back, including a video
opened from search or a profile. On Home, every top tab other than For You
switches back to For You. The regional TikTok app used in Korea, Japan and
Southeast Asia is protected the same way; TikTok Lite is not supported yet.

Detection reads the structure of the screen rather than its text, so
protection works the same whatever language your phone or these apps use.

Open in Messages (Instagram, optional, off by default in the Apps tab): when
Instagram opens and lands on Home, the app taps Instagram's Messages button so
you start in your messages instead of the feed. Moving around inside
Instagram, notifications and links are left alone.

The app itself is available in English, Turkish, French, Italian, Spanish,
Russian and Korean. You can pick the language in the app; it does not have to match the
phone's.

The app also keeps local statistics: blocks per app, the hour with the most
attempts, measured Instagram and YouTube curtain time, a daily streak and
achievements. Every day with protection on counts toward the streak, whether
or not anything was blocked. These stay on the device.

### When the phone stops protection

Some phones end apps in the background, and Android then leaves protection
off. If that happens, a "Protection is not running" notification appears about
a minute later; turning AntiDoomscroll off and on in Accessibility settings
brings protection back. Protection is also checked again after the phone
restarts or the app updates.

On Xiaomi, Redmi and POCO, clearing Recent apps ends the app, and protection
comes back by itself only when Autostart is on. Setup asks for both Autostart
and running in the background on these phones, Home shows a short reminder,
and the notification leads to Autostart.

## Installation

Requires Android 8.0 or newer. Use the download button above to install the
preview APK, or build the debug APK from source. AntiDoomscroll uses its own
application ID and can be installed alongside AwayDoomscrollin'.

### Turning on accessibility for an APK installed outside a store

Android 13 and newer restrict accessibility access for apps installed from an
APK file. If the AntiDoomscroll switch is greyed out in Accessibility
settings:

1. Open **Settings > Apps > AntiDoomscroll**.
2. Tap the three-dot menu in the top-right corner and choose **Allow restricted settings**.
3. Confirm with your PIN or fingerprint, then turn the service on in Accessibility settings.

Menu names differ between phone makers. Step-by-step guides are available in
[English](https://awaydoomscrollin.com/en/guide) and
[Turkish](https://awaydoomscrollin.com/tr/rehber).

## Privacy

- Daily time allowances and usage are stored on the device.
- Screen information is read through Android's Accessibility Service and
  processed in memory on the device. The app does not take screenshots, record
  the screen or log keystrokes. It does not save on-screen text, and it does
  not send what it reads from the screen.
- Before Android's accessibility settings open, the app explains what the
  permission is used for. Declining leaves protection off.
- The `INTERNET` permission is used only for optional usage data, which is off
  by default and needs a separate opt-in. When enabled, it sends a random
  installation ID, device model and screen size, Android and app versions,
  block counts and measured curtain time; automatic reports are sent at most
  once every 24 hours. It never includes messages or screen content.
- An optional setup step can ask Android to stop battery optimization for the
  app, which helps keep protection on in the background. On Xiaomi, Redmi and
  POCO it also opens the phone's Autostart list. Both are requested only when
  you tap them.
- After the phone restarts or the app updates, the app checks once whether
  protection is running (`RECEIVE_BOOT_COMPLETED`). Nothing is sent.
- The troubleshooting log in About is off on a new installation. Once you turn
  it on, it keeps a short record of protection events
  (recognized screens, curtains, Reel and Short decisions, service restarts)
  on the device for 24 hours. It contains no names, messages or screen text
  and is never sent automatically; you can copy it into a support email,
  delete it, or turn it off, which also deletes it.
- The app contains no advertising, analytics or tracking libraries.

The full [privacy policy](https://awaydoomscrollin.com/privacy) describes what
is collected and how long it is kept.

## Building from source

Requirements: Android SDK 36, JDK 17.

```bash
git clone https://github.com/ikimodev/AntiDoomscroll.git
cd AntiDoomscroll
./gradlew assembleDebug
```

On Windows, use `gradlew.bat assembleDebug`. The debug APK is written to
`app/build/outputs/apk/debug/app-debug.apk` and uses a separate `.debug`
application ID, so it can be installed next to a release build.

Run `./gradlew testDebugUnitTest testReleaseUnitTest` for the daily timer and
Instagram search regression tests.

Release builds need a signing key. A release APK built without one is unsigned
and only useful as a build check.

Changes in the upstream release are listed in the
[v1.5.1 release notes](RELEASE_NOTES.md).

## Contributing and security

Bug reports and pull requests are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md).
Please report security issues privately as described in [SECURITY.md](SECURITY.md).

## License

Copyright (C) 2026 Resolve Community

This program is free software: you can redistribute it and/or modify it under
the terms of the GNU General Public License as published by the Free Software
Foundation, version 3 of the License (GPL-3.0-only). See [LICENSE](LICENSE) for
the full text.
