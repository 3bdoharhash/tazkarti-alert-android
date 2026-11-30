# صافرة (Tazkarti Alert), Android

A small Android app that watches Tazkarti's public match list and rings an alarm-style notification when a match for your team appears or changes. It only alerts. It does not book tickets.

## What it does
- Every few minutes (default 180 s, minimum 120 s) it downloads `https://tazkarti.com/data/matches-list-json.json`, the same public file the Tazkarti site loads.
- It compares each match for your team (Al Ahly, Zamalek, any name you type, or all teams) with the last check.
- It rings with the alarm sound and vibrates when a new match appears or any field of a tracked match changes.
- Tapping the notification opens tazkarti.com.
- No Tazkarti login or account. The only data sent besides the request to tazkarti.com is the licensing data described below (v3).

## Honest limits
- Tazkarti does not publish the ticket sale time. This app cannot know it ahead. It alerts as early as the public file shows a change, which may or may not be before tickets show on the site.
- It cannot see anything behind login or any server data that the public file does not include.
- The first check after you press Start is only a baseline, so it does not alert on matches already listed.
- Phones that kill background apps (Xiaomi, Oppo, Huawei and others) may stop it. Allow notifications and set the app battery mode to Unrestricted.
- Tested here: it builds, the APK is signed and verified, and the team matching and parsing were checked against the live file. It was not run on a real phone by the author, so please report problems.

## Install (sideload)
`TazkartiAlert.apk` is signed with a personal key, not from Google Play. Android and Play Protect will warn about installing from an unknown source. Allow it only if you trust this repo. You can read all the code here (3 small Java files) or build it yourself with `build.sh`.

## Be gentle
Do not lower the interval below 2 minutes. The app enforces that minimum.

## Trial and activation codes (v3)

- Free trial until the first real alert. After that the app needs an activation code (half season or full season). Each code has its own expiry date.
- Codes and devices live in a Firebase Realtime Database. The admin dashboard is at https://3bdoharhash.github.io/tazkarti-alert-android/ (Google sign-in, admin account only).
- The app sends a random device id, phone model, app version and last-seen time to that database. Nothing else.
- Honest limits: the source is open and the app runs on the user phone, so a determined person can remove the check. Codes only stop casual sharing. The alert is only as early as Tazkarti public match list changes.
