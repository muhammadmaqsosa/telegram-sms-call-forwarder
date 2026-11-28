# Telegram Forwarder (Android)

An Android app that forwards what arrives on a phone to your own Telegram chat, through a Telegram bot that you create. Typical use: a spare or secondary phone that holds a SIM, and you want its SMS, call alerts and chosen app notifications on your main device.

## Features

- **SMS forwarding (core feature).** Every regular incoming SMS is sent to Telegram instantly with sender, time and the **full message text**, including verification codes and official notices. A switch in the app turns text forwarding off if you only want an alert with sender and time.
- **Call alerts.** Incoming, missed and answered calls, with the number and the contact name if available.
- **Notification forwarding (optional).** Title and text of notifications from the apps you tick in a picker (for example WhatsApp or other messengers). Off by default, nothing selected by default.
- **Reliable background operation.** Foreground service with a persistent notification, restart after reboot and app update, battery-optimization exemption request, and a retry queue (last 200 items, retried every minute) when the phone is offline.
- **Guided setup.** First-launch wizard requests all permissions together, takes the bot token, detects your chat ID, sends a test message, and only then starts the service.
- **Arabic and English UI** with an in-app language switch (Arabic is RTL).

The app receives regular SMS. Messages from WhatsApp and similar apps arrive as notifications, so they are covered by the notification feature, not the SMS feature.

## Security and privacy

- Telegram bot chats are **not end-to-end encrypted**. Telegram can read what is forwarded (SMS text, verification codes, notification text). Only use the app if you accept that. Do not forward notifications from banking or password-manager apps, and prefer authenticator apps or passkeys for important accounts.
- The bot token is entered by you and stored only in the app's private storage (backup disabled). If it leaks, send `/revoke` to @BotFather.
- Messages go only to the chat ID detected from your own private chat with the bot.
- No analytics, no third-party libraries, no servers other than `api.telegram.org`.

## Requirements

Android 7.0 (API 24) or newer, targets API 34. The Telegram client is covered by a JVM test against a mock server; the UI and receivers have had only limited testing on real devices, and behavior varies between phone makers.

## Permissions

| Permission | Why |
| --- | --- |
| RECEIVE_SMS | Receive incoming SMS to forward |
| READ_PHONE_STATE, READ_CALL_LOG | Detect call state and the caller number (needed on Android 9+) |
| READ_CONTACTS | Show the contact name for a caller |
| POST_NOTIFICATIONS | Show the foreground-service notification (Android 13+) |
| FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE | Keep the forwarder alive |
| RECEIVE_BOOT_COMPLETED | Restart after reboot |
| REQUEST_IGNORE_BATTERY_OPTIMIZATIONS | Ask to be exempt from battery limits |
| INTERNET, ACCESS_NETWORK_STATE | Talk to the Telegram Bot API |
| Notification access (special) | Optional notification forwarding |

## Install and set up

See the guides in [`docs/`](docs): `install-guide-en.pdf` (English) and `install-guide-ar.pdf` (Arabic). They cover installing the APK, creating the bot, and fixes for common problems (Play Protect warning, restricted settings, greyed-out SMS permission, battery and autostart settings, notification access).

A prebuilt APK is in [`releases/`](releases). The signing key is not in this repository, so an APK you build yourself has a different signature and cannot be installed over the prebuilt one (uninstall it first).

## Build

No Gradle needed. Install JDK 17 and the Android SDK (`platforms;android-34`, `build-tools;34.0.0`), then:

```bash
export ANDROID_HOME=/path/to/sdk
./build.sh                 # signs with a throwaway debug key
# or use your own key:
KS_PATH=release.jks KS_ALIAS=forwarder KS_PASS=... ./build.sh
```

Output: `telegram-forwarder.apk`.

## Code map

`app/src/com/personal/forwarder/`

- `SetupActivity` setup wizard and language switch
- `AppPickerActivity` checkbox list for notification forwarding
- `SmsReceiver`, `CallReceiver`, `NotifListener` event sources
- `ForwardService`, `BootReceiver` keep-alive and restart
- `Telegram` Bot API client (pure Java, testable on a JVM)
- `Formatter`, `T` message text and AR/EN strings
- `Store` settings and retry queue

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## Limitations

- Calls: alert only, no audio. For real two-way calls over data use a SIP/VoIP number.
- The phone must stay powered, online and not in airplane mode.
- Some Android versions hide sensitive notification content from apps, so codes may be missing from forwarded notifications.
- Vendor battery managers (Xiaomi, Huawei, Oppo, Samsung and others) may need manual settings, see the guides.

## Google Play

This project is not published on Google Play. Google Play restricts SMS and call-log permissions (RECEIVE_SMS, READ_CALL_LOG) to apps whose core function is default SMS/phone handling or that qualify for a narrow exception, so a Play release would need a permissions-declaration review or a redesign. A hosted or commercial version would also need a privacy policy, a way to avoid routing user data through a shared bot, and encryption of forwarded content.

## Releases

Signed APKs for every version are in [`releases/`](releases), with SHA-256 checksums in `releases/SHA256SUMS`. Source code is included from v1.3 on. v1.1 and v1.2 are kept as historical binaries only.

## License

Apache License 2.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).
