# Streamyfin Fix

[streamyfin/streamyfin](https://github.com/streamyfin/streamyfin)'s latest release plus one fix, in several commits: the Android native player republishes the media session from mpv's own clock after a seek, a resume, a start, a buffering stall, a pause and a speed change (including hold-to-speed), and publishes the real playback rate, so apps following the session (subtitle overlays, watches, car displays) stay in sync. Installs beside the official app as **Streamyfin Fix** (`com.fredrikburmester.streamyfin.fix`, official icon).

Fork-only, not offered upstream: on Android phones and tablets the **Native** player is the default (upstream defaults to Classic, which publishes no media session). A saved choice in Settings > Video player still wins.

| Branch | Holds |
|---|---|
| `streamyfin-fix` (default) | upstream release tag + the fix commits + the fork's identity (`app.config.ts`, `utils/sentry.ts`: no reports to upstream's Sentry), `scripts/fork-release-apk.sh`, this file |
| `fix/media-session-true-position` | the fix alone on upstream `develop`: the upstream pull request's branch |

## Rebuild on a new upstream release

1. `git fetch upstream --tags`
2. `git rebase --onto <new tag> "$(git describe --tags --abbrev=0 streamyfin-fix)" streamyfin-fix`; resolve conflicts keeping upstream's code plus the fork's changes.
3. `git push --force-with-lease origin streamyfin-fix`
4. On a machine without the key: `store-apk-key streamyfin-fix --restore`.
5. `JAVA_HOME=<a JDK 17> idle-run scripts/fork-release-apk.sh`: the SHA-256 it prints equals `store-apk-key streamyfin-fix --check`'s.
6. `"$ANDROID_HOME"/build-tools/*/aapt2 dump badging ~/.cache/streamyfin-fix/streamyfin-fix.apk | head -n1` names `com.fredrikburmester.streamyfin.fix`.

Once an official release contains the fix, the release watch says so: go back to the official app and stop rebuilding.
