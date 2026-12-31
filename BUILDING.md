# Building Sonder

Sonder is distributed through two product flavors under the `channel` dimension. Both flavors keep the **same** `applicationId` (`com.aistudio.sonder.kvnqmr`), `versionName`, and `versionCode`; they differ only in update mechanism and permissions.

## Product Flavors

| Flavor | Task | Output | Update Mechanism | `REQUEST_INSTALL_PACKAGES` |
|---|---|---|---|---|
| `github` | `./gradlew assembleGithubRelease` | `Sonder-v<VERSION_NAME>-<VERSION_CODE>-github.apk` | GitHub Releases APK updater with SHA-256 verification | Declared in `app/src/github/AndroidManifest.xml` |
| `play` | `./gradlew bundlePlayRelease` | `Sonder-v<VERSION_NAME>-<VERSION_CODE>-play.aab` | Google Play Core In-App Updates only | **Not declared** |

Both flavors keep tappable fallback links to Google Play and GitHub Releases on the About screen.

## Channel Isolation Guardrail

- The GitHub Releases updater (`GitHubUpdateClient`, APK download/verification, `FileProvider` install handoff), GitHub-only About screen controls (pre-release toggle, download/install buttons), and `android.permission.REQUEST_INSTALL_PACKAGES` live **only** in the `github` flavor source set (`app/src/github/`) and its manifest overlay (`app/src/github/AndroidManifest.xml`).
- **Never** add GitHub updater code, `REQUEST_INSTALL_PACKAGES`, or GitHub-release download logic to `app/src/main/` or `app/src/play/`.
- Google Play Core update dependencies (`play-app-update`, `play-app-update-ktx`) are scoped to `playImplementation` only.
- Releases are built by **GitHub Actions** (`.github/workflows/release-builds.yml`), **not** AI Studio Publish.

## Signing

Release signing reads from environment variables (never commit keystores, passwords, or secrets):

- `KEYSTORE_PATH` — path to the upload keystore (defaults to `${rootDir}/my-upload-key.jks` if unset)
- `STORE_PASSWORD` — keystore password
- `KEY_PASSWORD` — key password for alias `upload`

## Release Asset Naming

The release workflow renames the GitHub APK before attaching it to a GitHub Release:

```
Sonder-v<VERSION_NAME>-<VERSION_CODE>-github.apk
```

For example: `Sonder-v0.1.2-19-github.apk`. The `github` flavor updater strictly matches assets with prefix `Sonder-v` and suffix `-github.apk` and verifies the SHA-256 digest before handing off to the Android installer.

## Verification Checks

Run unit tests for both flavors:

```bash
./gradlew testGithubDebugUnitTest testPlayDebugUnitTest
```

After building release artifacts, verify:

1. `playRelease` merged manifest contains no `REQUEST_INSTALL_PACKAGES`.
2. `githubRelease` merged manifest declares `REQUEST_INSTALL_PACKAGES`.
3. `app-play-release.aab` contains no `GitHubUpdateClient`, `GitHubDownloadResult`, or `api.github.com` references.
