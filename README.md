# GalleryPilot (early MVP)

Android app for privately scanning image metadata on-device and copying review candidates into a separate Gallery album.

## Safety and privacy
- No `INTERNET` permission is declared. Photo analysis and copying run on the device.
- The app never deletes, moves, or edits source images.
- Candidate images are copied to `Pictures/Review – Unwanted Photos`.
- The first version is deliberately heuristic-based, not a trained AI image-quality model. It flags screenshot-like names/paths, very small files/dimensions, and repeated file sizes as review leads. Repeated file size does **not** prove duplication.
- Always inspect the review album before deciding what to keep or remove.

## Build
Open in Android Studio or run `gradle assembleDebug` with JDK 17 and Android SDK 35.

A GitHub Actions workflow is included. Push to `main` or manually run **Actions → Build GalleryPilot APK**. Download the `GalleryPilot-debug-apk` artifact from the completed run.

## Current limitations
- Android 10+ only (minSdk 29).
- Requires photo permission. On Android 14+, grant full photo access for a complete scan; limited selection scans only selected photos.
- This MVP does not yet perform blur detection, perceptual duplicate matching, or semantic classification. It does not schedule background scans.
