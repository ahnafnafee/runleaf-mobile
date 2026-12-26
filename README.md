# Runleaf Mobile

The Android app is the official [OpenCode app](https://github.com/anomalyco/opencode-mobile) (MIT License) with Runleaf's name, logo, pairing and commands. Runleaf answers the same server API, so the app's own screens drive Runleaf sessions.

| Path | What |
| --- | --- |
| [runleaf-mobile/android](runleaf-mobile/android) | The app. Kotlin and Jetpack Compose |
| [rebrand.py](rebrand.py) | Every change made to the OpenCode source |
| [../mobile_api.py](../mobile_api.py) | The server side: OpenCode's API over Runleaf sessions |
| [../phone_commands.py](../phone_commands.py) | The terminal's slash commands, answered for a phone |
| `runleaf-mobile/runleaf-mobile-release-universal.apk` | The signed app. Install this one |

To use it, see [Pair a phone](../docs/pairing.md).

## Build

You need JDK 17 or newer and the Android SDK. From `mobile/runleaf-mobile/android`:

```sh
./gradlew :app:assembleDebug
```

A debug build installs next to the signed app as Runleaf Dev.

For a signed release build, the key, its password and the Google settings for [notifications](../docs/notifications.md) live in `mobile/signing/`, which git ignores. Back that folder up: installed apps only accept updates signed with the same key.

```sh
. ../../signing/signing.env
export OC_VERSION_NAME=<version> OC_VERSION_CODE=<higher than the last release>
./gradlew :app:assembleRelease
```

## Take a newer OpenCode release

The source is commit `d69d73fecc6e42e604935010a5dd6aa18b0e854f`.

1. Replace `runleaf-mobile/android` and `runleaf-mobile/LICENSE` with the ones from the new commit.
2. Run `python ../../rebrand.py` from `runleaf-mobile/android`. It stops with an error if something it changes has moved.
3. Build, and update the commit above.

## What Runleaf does not have

These parts of the app stay empty or say the server does not support them:

- Moving a session to another folder and side questions.
- Managing provider sign-ins. Use `runleaf login` on the computer.
- Voice calls through the server. The app can still call with your own OpenAI or xAI key.
