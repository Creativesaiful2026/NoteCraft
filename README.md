# NoteCraft

A cloud-synced, Markdown-ready Android note-taking app built with **Kotlin**, **Jetpack Compose (Material 3)**, **Firebase Auth & Firestore**, and an integrated **GitHub Releases** tracker.

## Features
- **Google Sign-In & Cloud Sync**: Private per-user notes stored in Firestore (`/users/{userId}/notes/{noteId}`) with strict security rules.
- **Editorial Workspace**: Switch between staggered 2-column grid and list layouts, filter by `Notes`, `Pinned`, `Archive`, or `#tags`, and search instantaneously.
- **Markdown Editor & Preview**: Write with quick-insert Markdown tools (`#`, `##`, `- [ ]`, `-`, `>`, ```` ``` ````), toggle interactive checklists in preview, customize note tint colors, and export as `.md`.
- **GitHub Release Tracker**: Automatically checks [Creativesaiful2026/NoteCraft](https://github.com/Creativesaiful2026/NoteCraft) releases on startup and notifies users when a newer version & APK is published.

## Incremental Updates & Releasing Versions on GitHub
Repository: `https://github.com/Creativesaiful2026/NoteCraft`

1. Make your code updates and test locally (`./gradlew testDebugUnitTest`).
2. Update `versionCode` and `versionName` in `app/build.gradle.kts` (e.g. `versionCode = 2`, `versionName = "1.1.0"`).
3. Document changes in `CHANGELOG.md`.
4. Commit and push to `main`, then tag and push the release:
   ```bash
   git add .
   git commit -m "Release v1.1.0"
   git push origin main
   git tag v1.1.0
   git push origin v1.1.0
   ```
5. `.github/workflows/android-release.yml` automatically runs tests, builds the APK, and creates a GitHub Release with release notes and the attached APK. Existing app users will see the update banner automatically!
