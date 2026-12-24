# Releasing

Checklist for a maintainer. **Every step that touches GitHub (creating the repo, pushing, tagging, publishing a release, adding a topic) needs the owner's explicit approval first.** Do none of them on your own.

## Before building

- [ ] The release key exists (`TWINPORT_KEYSTORE` points at it), and `TWINPORT_KEYSTORE`, `TWINPORT_KEY_ALIAS`, `TWINPORT_STORE_PASSWORD` and `TWINPORT_KEY_PASSWORD` are in `~/.gradle/gradle.properties` (mode 0600). The core repo's `scripts/make-release-key.sh` makes the key once for the whole series (ADR 0006). The passwords are in the password manager and the keystore is copied to an offline drive.
- [ ] `versionName` and `versionCode` in `app/build.gradle.kts` are bumped, and `release/recompa.json` still matches the app.
- [ ] `git status` is clean.
- [ ] `./gradlew test` passes.
- [ ] Content check: `git ls-files | grep -i script` finds no game script, and `shelf.json` holds only titles, authors, gist IDs and source links.
- [ ] Credits in `NOTICE` and `puzzlescript/src/main/assets/puzzlescript/NOTICE.txt` still match the vendored player.

## Build and check

1. `./gradlew assembleRelease`. The APK is `app/build/outputs/apk/release/app-release.apk`. If the build prints that signing is not configured, or the file is `app-release-unsigned.apk`, stop and fix the properties.
2. `apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk` (Android SDK build-tools). It must report a verified v2 or later signature, and the SHA-256 certificate digest must equal the fingerprint the key wizard printed. Never ship an APK signed with the debug key.
3. `unzip -l` the APK: no `script.txt`, no game files, no key material.
4. Install it on a test device, download a shelf game, play a few minutes, check the companion screen and the notebook. A debug build with the same package ID has a different signature: uninstalling it wipes its notebook and downloads, so use a device without it.
5. Rename the APK to `twinport-sisyphus-<versionName>.apk` (it must match `asset_pattern` in `release/recompa.json`).

## Publish (with approval)

1. Create the GitHub repo in the `twinportgames` organisation and push.
2. Tag `v<versionName>` and create the release.
3. Attach the signed APK and `release/recompa.json` as release assets. Add the offline checksum (`shasum -a 256`) to the release notes. End the release notes with the AI disclosure section from `README.md`, unchanged.
4. Validate the manifest first: `uvx check-jsonschema --schemafile https://recompa.app/schema/recompa.json release/recompa.json`.
5. Add the GitHub topic `recompa` if the owner wants a Recompa listing.
6. Check the release page shows no game files.

## After

- The first signing key is pinned by Recompa. Never change the key; losing it forces every user to uninstall, which wipes notebooks and downloads.
