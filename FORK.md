# Streamyfin Fix

[streamyfin/streamyfin](https://github.com/streamyfin/streamyfin)'s latest release plus one fix, in several commits: the Android native player republishes the media session from mpv's own clock after a seek, a resume, a start, a buffering stall, a pause and a speed change (including hold-to-speed), and publishes the real playback rate, so apps following the session (subtitle overlays, watches, car displays) stay in sync. Installs beside the official app as **Streamyfin Fix** (`com.fredrikburmester.streamyfin.fix`, official icon).

Fork-only, not offered upstream: on Android phones and tablets the **Native** player is the default (upstream defaults to Classic, which publishes no media session). A saved choice in Settings > Video player still wins.

| Branch | Holds |
|---|---|
| `streamyfin-fix` (default) | upstream release tag + the fix commits + the fork's identity (`app.config.ts`, `utils/sentry.ts`: no reports to upstream's Sentry), `scripts/fork-release-apk.sh`, this file; moves only by merge commits, its second parent is the per-release branch |
| `streamyfin-fix-<version>` | one release's rebase: upstream tag + the fork commits, linear |
| `fix-<version>` (tags) | the default branch's tip before each rebuild |
| `fix/media-session-true-position` | the fix alone on upstream `develop`: the upstream pull request's branch |

## Rebuild on a new upstream release

Standing rule (operator, 2026-12-29): every new upstream release without the fix is rebuilt, proven on an emulator (updates in place over the last build with login and settings kept; plays; media-session position right after seek, pause, resume, speed change, restart) and installed on the phone with `android-install streamyfin-fix ~/.cache/streamyfin-fix/streamyfin-fix.apk`. No install question and no list of what upstream changed: the operator hears only what needs their hands or what broke.

Never force-push: every release gets its own branch, and `streamyfin-fix` moves onto it by a merge commit that only adds history. `streamyfin-fix^2` is always the last rebased tip (upstream tag + the fork commits, linear).

1. `git fetch upstream --tags`; `NEW=v<x.y.z>`.
2. `OLD=$(git tag --merged streamyfin-fix --list 'v[0-9]*' --sort=-v:refname | head -n1)`: the newest upstream tag in the default branch's history (the merge commit's second parent carries it).
3. Keep the old tip: `git tag "fix-${OLD#v}" streamyfin-fix && git push origin "fix-${OLD#v}"` (skip if that tag exists). Keep its APK too: `cp ~/.cache/streamyfin-fix/streamyfin-fix.apk ~/.cache/streamyfin-fix/streamyfin-fix-${OLD#v}.apk`.
4. `git switch -c "streamyfin-fix-${NEW#v}" streamyfin-fix^2 && git rebase --onto "$NEW" "$OLD"` (use a worktree under `projects/`); resolve conflicts keeping upstream's code plus the fork's changes. Update this file, commit, `git push -u origin "streamyfin-fix-${NEW#v}"`.
5. Move the default branch without rewriting it: `M=$(git commit-tree "streamyfin-fix-${NEW#v}^{tree}" -p streamyfin-fix -p "streamyfin-fix-${NEW#v}" -m "Streamyfin Fix on $NEW")`, `git push origin "$M:refs/heads/streamyfin-fix"` (a plain fast-forward; if refused, stop, do not force), then `git switch streamyfin-fix && git merge --ff-only origin/streamyfin-fix`. Check `git diff --quiet streamyfin-fix "streamyfin-fix-${NEW#v}"` (same tree).
6. On a machine without the key: `store-apk-key streamyfin-fix --restore`.
7. `JAVA_HOME=<a JDK 17> idle-run scripts/fork-release-apk.sh` (JDK 17: `~/.gradle/jdks/eclipse_adoptium-17-amd64-linux.2` on linuxmini): the SHA-256 it prints equals `store-apk-key streamyfin-fix --check`'s.
8. `"$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | sort -V | tail -n1)/aapt2" dump badging ~/.cache/streamyfin-fix/streamyfin-fix.apk | head -n1` names `com.fredrikburmester.streamyfin.fix` and a `versionCode` above the last build's (`app.config.ts` derives it: major*10000 + minor*100 + patch).

A change between releases (this file included) is committed on the current `streamyfin-fix-<version>` branch, then moves the default branch as in step 5, so step 4's `streamyfin-fix^2` carries it into the next rebase.

Going back: the kept APK installs over the new one only with a version code at least as high; an older code needs `adb install -r -d` (debuggable systems) or an uninstall, which loses login and settings.

Once an official release contains the fix, the release watch says so: go back to the official app and stop rebuilding.
