# Changelog

Newest first. Dates are the day each APK was built and stored (CET). Every new version gets an entry here.

## 1.4 (26 Nov 2026)
- Restored forwarding of the full SMS text as a core feature, with an on/off switch in the app (default on). When off, only an alert with sender and time is sent.
- Source code and install guides updated (README and PDFs made generic).

## 1.3 (26 Nov 2026)
- English UI and an in-app Arabic/English language switch. English is the default app label.
- First version whose source code is in this repository.

## 1.2 (25 Nov 2026)
- Optional notification forwarding: pick the apps whose notifications are forwarded (for example messengers). Off by default.
- Adds the notification listener permission (`BIND_NOTIFICATION_LISTENER_SERVICE`).

## 1.1 (25 Nov 2026)
- SMS forwarding changed to alert-only (sender and time, no text); the `READ_SMS` permission was removed.

## 1.0
- First version. No APK or source is kept in this repository.

Notes: v1.1 and v1.2 are historical binaries without source. Entries come from the project's own README history, commit messages, and a check of each APK's manifest permissions.
