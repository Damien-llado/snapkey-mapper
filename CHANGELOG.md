# Changelog

All notable changes to SnapKey Mapper are listed here, newest first. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses [Semantic Versioning](https://semver.org/).

## [1.0.18] - 2026-12-17

### Fixed

- An app opened with the phone locked no longer opens out of sight behind the lock screen: the screen turns on and asks to unlock (fingerprint, face or PIN), then the app opens. Nothing opens if the unlock is cancelled. A switch on each press, "Unlock before opening", on by default, brings back the old behaviour when off. Links (a timer, a call) work as before. Thanks to @juan-pascale ([#7](https://github.com/Damien-llado/snapkey-mapper/issues/7)).

## [1.0.17] - 2026-12-16

### Added

- **Vibrate when caught**: a switch on each press (single, double, triple, long) for a short buzz as soon as the key is caught, before its actions run. Useful with the phone in a pocket. Off by default. Thanks to @juan-pascale ([#5](https://github.com/Damien-llado/snapkey-mapper/issues/5)).

### Fixed

- Setup: the "Pairing, please wait" notification no longer stays on screen once the setup is done: it goes away by itself.
- Setup: a new try right after a failed one keeps the same key, instead of a new one that the connection could refuse ("ADB pairing is required"). A failed setup also shows its reason in the diagnostic.

## [1.0.16] - 2026-12-04

### Added

- **Ring mode on one press**: four new built-in actions, Sound on, Vibrate, Silent, and Ring or vibrate, which switches between the two and never goes to silent. "Ring, vibrate, silent" stays as it is.
- **Silent for a while**: silent for the minutes you choose (a meeting, a film), then back to the mode you had. A notification shows the time and brings the sound back at a tap. If you turn the sound back on yourself, nothing is changed afterwards.
- **Only when unlocked**: put it first on a press and the actions after it run only when the phone is unlocked with the screen on. No more flashlight turned on in a pocket.
- **Add to my key**: on the website, each shortcut of an app page has a button that opens the app on that shortcut. You choose the press, check the shortcut and confirm. The link only names a shortcut of the app's library, nothing else.
- **Support the project**: a line at the bottom of the menu opens the GitHub Sponsors page. Nothing else: no pop-up, no reminder.

### Fixed

- After an update of the app the key no longer stays silent until the next reboot: the "SnapKey Mapper is stopped, tap here to restart listening" notification now shows right after the update, as it does after a reboot.
- Leaving silent without the Do Not Disturb access now says so and opens the right screen, instead of "Android refused to open it".
- A built-in action typed by hand with a mistake is refused when you save it, instead of failing at every press.

## [1.0.15] - 2026-12-03

### Added

- **Russian**: the app is now in Russian. It follows the phone language, or pick RU in the language menu. The website and its shortcut guides are in Russian too, at remapsnapkey.com/ru/.

### Changed

- New app icon: a phone with its glowing key and two waves, the same drawing as the website.
- Setup: the step for the hidden ColorOS switch now says to search "Disable" in the settings, and names both switches you may find: "Disable system optimisation" or "Disable permission monitoring".

## [1.0.14] - 2026-11-16

### Added

- **Quick settings tile**: SnapKey turns listening on or off. Off stops it at once and the app does not turn it back on. On opens the app, which starts listening.
- **Several actions on one press**: flashlight, ring mode and music keys can follow one another, up to 3 in a row. Opening an app or a link ends the series. Existing shortcuts keep working as they are.
- **Recent presses**: the last 20 presses with their time, gesture, what ran and, when it failed, why. Kept on the phone only.
- **Failure notification**: when an action fails (app not installed, no app opens the link, Do Not Disturb access missing, no flashlight), a notification says why and opens the right screen.
- **Share a shortcut**: copy what a press does as a short text (`SKM1 ...`) for a message or a comment, and paste one you received. The app shows what it does before keeping it, and refuses a shortcut that is invalid, comes from a newer version or aims at an app you do not have.

### Changed

- Ring, vibrate, silent now says so when silent needs the Do Not Disturb access, instead of going back to ring without a word.
- An app that is no longer installed now shows an error instead of doing nothing.

## [1.0.13] - 2026-11-13

### Added

- **Phone actions** in the shortcut library: flashlight on or off, ring / vibrate / silent, play or pause, next and previous track. They run without opening anything. Silent needs Do Not Disturb access once (a shortcut opens the right screen).
- **Voice recorder** shortcut: opens the phone's voice recorder.

### Changed

- Shortcut library: each app shows the real icon of your phone (the installed app, or for timers, camera, calls and other Android functions, the app that handles them on your phone). The built-in logo is shown only when the app is not installed.

## [1.0.12] - 2026-11-13

### Changed

- **Doesn't work on my phone?** now starts with the usual fixes: **Restart listening**, and **Restore the original pattern** when the key pattern was changed. Reporting a problem comes last.
- Key finder: tapping a line no longer replaces a working key pattern without asking. A confirmation shows the current pattern and the new one.
- Key finder: the suggested pattern is the key code (`KEYCODE_…`) when the line names one.
- Key finder: the pattern field stays visible above the keyboard.
- The key finder says that the OPPO Snap Key and the OnePlus Plus Key are already known.

## [1.0.11] - 2026-11-13

### Added

- "Doesn't work on my phone?" entry at the bottom of the home screen and of every setup step, with two choices: find your key yourself with the key finder, then share it (opens a GitHub issue with your phone model, its system and the chosen line only, never the rest of the capture), or let us fix it (opens a GitHub issue already filled in with the diagnostic, which you read before posting it).

### Changed

- The diagnostic shows the phone's commercial name ("OPPO Find X9 Pro") and the OxygenOS version on OnePlus phones.
- The key finder says that the captured lines are tappable and confirms the saved key in the bar at the bottom.

## [1.0.10] - 2026-11-12

### Added

- Five more languages: Indonesian, Italian, Japanese, Vietnamese and Thai (13 in all).

### Changed

- The Restart listening button now says when to use it: if shortcuts worked before and stopped.

## [1.0.9] - 2026-11-12

### Added

- One shortcut per gesture ([#1](https://github.com/Damien-llado/snapkey-mapper/issues/1)): single, double, triple and long press can each open something different. Pick a gesture on the home screen, then choose what it opens. Remove clears a gesture.
- A Restart listening button at the bottom of the home screen, to bring the key back if it stopped reacting.
- A notice on the Long press tab when ColorOS already uses the long press for its own action (ring mode, flashlight...).

### Changed

- A series of short presses waits a fraction of a second only when a longer series opens something; otherwise it fires at once.
- Your current shortcut is kept on the gesture you had chosen.

## [1.0.8] - 2026-10-21

### Added

- Copy the diagnostic (menu, or the link at the bottom of each setup step): puts your phone model, system version and the state of each step on the clipboard, never the app or link you chose, ready to paste into a GitHub issue (there is now an issue form for it).
- A Quick settings tile that opens the app, which starts listening again after a reboot.

### Fixed

- Every Android and ColorOS menu name quoted in the app and on the site now matches the official text of the phone's own system, in the 8 languages.

## [1.0.7] - 2026-10-21

### Changed

- The app listens by itself as soon as it is set up and something (app, shortcut or link) is chosen.
- The Start/Stop button is gone, and a change of target or gesture applies at once.
- The notification Android requires while listening is now silent.

## [1.0.6] - 2026-10-21

### Changed

- Listening starts by itself once the app is set up.
- The last screen says Wireless debugging can be turned off.

### Fixed

- The setup no longer stops at "ADB pairing is required": right after pairing, the phone may not know the new key for a moment, so the connection is now retried.
- The leftover "Pairing..." notification is cleared.

## [1.0.5] - 2026-10-21

### Added

- The setup asks for ColorOS's hidden switch before pairing ("Disable system optimisation", only shown when the phone is in English).
- The setup explains how to unfold the pairing-code notification.
- A step for notifications, and an "Already done, continue" button on each automatic check.

### Fixed

- A clear message instead of "Stream closed" when ColorOS refuses the permission.
- Wi-Fi is detected with a VPN on.

## [1.0.4] - 2026-10-20

### Added

- A step that turns notifications on (the pairing code is typed in one).
- An "Already done, continue" button on every automatic check, for phones that report it wrong.

### Fixed

- Wi-Fi is detected even with a VPN on.
- Developer options are found also when USB debugging is on.
- A settings screen the phone does not have falls back to the main Settings screen.

## [1.0.3] - 2026-10-20

### Added

- Guided setup: one step per screen, each one opens the right setting and moves on by itself.

### Fixed

- The app comes back on its own after pairing.

## [1.0.2] - 2026-10-20

### Changed

- When a shortcut does not work on your phone, the app now says how to get help: the SnapKey Mapper plugin, run from a computer connected to the phone over adb (USB cable or wireless debugging).

## [1.0.1] - 2026-10-20

### Changed

- Each shortcut now points to the SnapKey Mapper plugin when it does not work on your phone.

## [1.0.0] - 2026-10-20

### Added

- First public release.

[1.0.18]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.18
[1.0.17]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.17
[1.0.16]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.16
[1.0.15]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.15
[1.0.14]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.14
[1.0.13]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.13
[1.0.12]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.12
[1.0.11]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.11
[1.0.10]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.10
[1.0.9]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.9
[1.0.8]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.8
[1.0.7]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.7
[1.0.6]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.6
[1.0.5]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.5
[1.0.4]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.4
[1.0.3]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.3
[1.0.2]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.2
[1.0.1]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.1
[1.0.0]: https://github.com/Damien-llado/snapkey-mapper/releases/tag/v1.0.0
