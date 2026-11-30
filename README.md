# صافرة (Tazkarti Alert), Android

A small Android app that watches Tazkarti's public match list and rings an alarm-style notification when a match for your team appears or changes. It only alerts. It does not book tickets.

## What it does
- Every few minutes (default 180 s, minimum 120 s) it downloads `https://tazkarti.com/data/matches-list-json.json`, the same public file the Tazkarti site loads.
- It compares each match for your team (Al Ahly, Zamalek, any name you type, or all teams) with the last check.
- It rings with the alarm sound and vibrates when a new match appears or any field of a tracked match changes.
- Tapping the notification opens tazkarti.com.
- No login, no Tazkarti account, no backend, no ads, no data sent anywhere except the request to tazkarti.com.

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
