<p align="center">
  <img src="docs/images/banner.svg" alt="AbabilX Guard — see which apps watch you, and when" width="100%">
</p>

<p align="center">
  <b>An open-source Android app that shows which apps use your location, microphone, camera, contacts, SMS, call log and clipboard — when, and whether they did it in the background.</b><br>
  Everything stays on your phone, encrypted.
</p>

<p align="center">
  <img alt="Android 12+" src="https://img.shields.io/badge/Android-12%2B-3DF5B8?style=flat-square&logo=android&logoColor=white&labelColor=0B1020">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-100%25-3DF5B8?style=flat-square&logo=kotlin&logoColor=white&labelColor=0B1020">
  <img alt="Two libraries, both for on-phone setup" src="https://img.shields.io/badge/libraries-2-3DF5B8?style=flat-square&labelColor=0B1020">
  <img alt="No tracking" src="https://img.shields.io/badge/tracking-none-3DF5B8?style=flat-square&labelColor=0B1020">
  <img alt="License AGPL-3.0" src="https://img.shields.io/badge/license-AGPL--3.0-3DF5B8?style=flat-square&labelColor=0B1020">
</p>

---

## Screenshots

<p align="center">
  <img src="docs/images/onboarding-profile.png" width="22%" alt="Setup: about you">
  &nbsp;
  <img src="docs/images/onboarding-permissions.png" width="22%" alt="Setup: every permission explained">
  &nbsp;
  <img src="docs/images/running.png" width="22%" alt="Running apps, background use in red">
  &nbsp;
  <img src="docs/images/settings.png" width="22%" alt="Settings: permissions, Black theme switch, privacy">
</p>

<p align="center"><sub>Setup · Permissions · Running apps · Settings — Black theme (a Light theme is one switch away)</sub></p>

## What it does

| | |
|---|---|
| 🛡 **Who peeked** | Every time an app used your **location, microphone, camera, contacts, SMS, call log, clipboard** or **notification access** — with the time, and a red **background** badge when you weren't using the app. Apps running right now always come first: **red** = running in the background, **green** = open on screen. |
| ⏱ **Screen time** | How long you spent in each app today, saved day by day. |
| 📞 **Call history** | A private copy of your call log, so calls you delete are still in Guard. |
| 🔔 **Notification history** | Every notification you receive (app, title, text), **encrypted** on the phone. Search it later. |
| 📊 **Live dashboard** | An always-on card in your notification panel: apps running now, today's screen time, background uses and a graph by hour. On the lock screen it only says *"AbabilX Guard is watching"*. |
| 📈 **Home** | Today at a glance: running apps, background uses, calls, alerts, screen time, an hour-by-hour chart, what kind of data was used, and the top background apps. |
| 🔎 **Search & filters** | By app, kind of data, background only, time range (24 h · 7 days · 30 days), call type. |
| 🧩 **Per-app sheet** | Tap an app: everything it did, by day, with **Open · Force stop · Uninstall** at the top. |
| ⛔ **Time limits** | Give an app a daily limit (15 min – 3 h). Use it up and the app is **locked for 24 hours**: Guard covers it with a *Time's up* screen whenever it opens. That screen offers **+5 minutes**, up to 10 times per lock. A limit can be turned **off for good** anytime in Guard; while locked it can otherwise only get shorter. |
| 🗓 **Daily report** | An optional summary posted to your own **AbabilX** chat webhook. **You choose** what goes in (apps that used your data · screen time · calls · notifications per app) and **when** it is sent. Counts and times only — never message text, names or numbers. |

## Privacy promises

- **No internet** except the optional daily report, and that one only to an `https://….ababilx.com/hooks/chat/…` link you paste yourself. Every other address is refused, checked again right before each send.
- **No analytics, no ads.** Only two libraries, both used for the one-time on-phone setup: [libadb-android](https://github.com/MuntashirAkon/libadb-android) (Apache-2.0) and [Conscrypt](https://github.com/google/conscrypt) (Apache-2.0).
- **Encrypted on the phone.** Notification text and phone numbers are sealed with AES-256-GCM; the key is protected by the phone's Android Keystore and never leaves it.
- **Locked with your PIN.** A 4-digit PIN (stored only as a salted PBKDF2 hash) with a growing wait after wrong tries. Screenshots and the recent-apps preview are blocked.
- **History is kept for 30 days**, then deleted automatically. Nothing is backed up to the cloud.

## How it works

Android already records which app used which permission (*app ops*). Guard reads that record every 15 minutes, keeps its own copy (Android's own only keeps the latest use), and draws it clearly. Running apps come from Android's process list, screen time from its usage history.

```
Android app-ops log  ─┐
Process list         ─┼─►  Guard (every 15 min)  ─►  encrypted SQLite on the phone  ─►  Home · Running · Alerts
Usage history        ─┤                                                            └─►  notification dashboard
Call log · Notifications ┘                                                         └─►  23:58 report (optional)
```

## Install

1. Build it (below) or take an APK from Releases, and install it.
2. Open **AbabilX Guard**. Setup walks you through: **about you** (age required, name and photo optional) → **make a PIN** → **allow every permission**. *Continue* stays locked until all are allowed.
3. The **system access log** is set up once through Android's own **Wireless debugging** — on the phone, no computer:
   1. In setup, tap **Set up** on *System access log*. Developer options opens.
   2. Turn on **Wireless debugging**, then tap **Pair device with pairing code**.
   3. Guard's notification asks for the code — reply to it with the 6 digits shown in Settings.
   4. Guard pairs with the phone itself, grants the permission, and says **Done ✓**. You can turn Wireless debugging off again.

   No Developer options yet? Settings → About phone → tap *Build number* 7 times. From a computer instead:

   ```bash
   adb shell pm grant com.ababilx.guard android.permission.DUMP && adb shell pm grant com.ababilx.guard android.permission.PACKAGE_USAGE_STATS
   ```

### Permissions

| Permission | Why |
|---|---|
| Notifications | The live dashboard card |
| Call log | Your private call history |
| Notification access | Saving notifications (encrypted) |
| Usage access | Screen time per app |
| Alarms | The daily report, on time |
| Run in background | Keep watching when the screen is off |
| Display over other apps | Cover an app whose time limit is used up |
| System access log (`DUMP`, set up via Wireless debugging) | Which app used what, and when |

Settings shows this list (read-only). If you turn one off in Android settings, Guard sends you back to setup.

## Build

Requirements: Android Studio's JDK 21, Android SDK 36.

```bash
git clone https://github.com/AbabilX/ababilx_gurd.git
cd ababilx_gurd
./gradlew :app:assembleDebug
```

Release builds read their signing key from `local.properties` (never committed):

```properties
eye.keystore=eye-release.jks
eye.keystorePassword=…
eye.webhookUrl=https://workspace.ababilx.com/hooks/chat/<id>/<key>   # optional default for the daily report
```

## Tests

```bash
./gradlew :app:testDebugUnitTest                                   # 126 unit tests
EYE_LOAD=1 ./gradlew :app:testDebugUnitTest --tests '*LoadTest*'   # parser at 10× a real phone: 682k lines in ~0.5 s
```

On-device load tests (real SQLite + Keystore) live in `app/src/androidTest` — 100,000 events, 20,000 encrypted notifications written by 4 threads, 10,000 calls.

## Project layout

```
app/src/main/java/com/ababilx/guard/
├── log/        parsing Android's logs: app ops, running apps, screen time
├── store/      encrypted SQLite (Vault, Seal), retention
├── collect/    the 15-minute job, boot restart, schedules
├── notify/     notification history + the live dashboard
├── summary/    daily report + AbabilX-only webhook check
├── adb/        on-phone setup: pair with Wireless debugging, grant once
├── limits/     daily time limits, 24-hour locks, the block screen
├── perms/      the permission list and setup gate
├── profile/    name, age, photo (on the phone only)
├── lock/       PIN rules and session lock
└── ui/         Home, Running, Alerts, Settings, setup screens
```

## Limits (honest)

- Android lets no app force its notification to stay expanded; Guard's card is ongoing and usually sits on top.
- *Force stop* opens Android's App info page — only system apps may force-stop others.
- The system access log needs the one-time Wireless debugging step above (Android allows it no other way).
- Time limits are enforced by Guard while it runs; uninstalling Guard or force-stopping it in Android settings ends them (only a device-admin app could prevent that).

## Credits

- Fonts: [Space Grotesk](https://github.com/floriankarsten/space-grotesk) and [Inter](https://github.com/rsms/inter), SIL Open Font License — see `licenses/`.
- Icons: [Hugeicons](https://hugeicons.com) (free stroke-rounded set), MIT — see `licenses/`.

## License

**AGPL-3.0** — the same as the AbabilX Android app. See [LICENSE](LICENSE).
