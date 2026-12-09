# Build GalleryPilot on your POCO X6 Pro with Code on the Go

This is the phone-only route. No laptop or remote build service is required.

## 1. Install the IDE

1. Open the official Code on the Go page: https://appdevforall.org/code-on-the-go/
2. Download the 64-bit ARM build for your Android phone.
3. Install it. If Android asks, allow Code on the Go to install apps from this source.
4. Open Code on the Go and complete its first-run setup.

Use the official App Dev for All site only. Do not install random APK mirrors. AndroidIDE is archived; Code on the Go is its actively maintained successor.

## 2. Import this project

1. Download and extract `GalleryPilot-source.zip` on the phone using the system Files app.
2. Keep the extracted folder `GalleryPilot` intact. The folder you open must contain `settings.gradle.kts`, `build.gradle.kts`, and the `app` folder.
3. In Code on the Go, choose **Open existing project** (or the equivalent project-open action) and select the `GalleryPilot` folder.
4. Allow project sync. The first sync/build may need Wi-Fi to download Gradle and Android/Kotlin dependencies. This downloads development dependencies, not your photos.

## 3. Build and install

1. Wait until Gradle sync completes without errors.
2. Use Code on the Go's build/run or quick-build action to build the debug APK.
3. Export the APK if prompted, then install it.
4. If Android blocks installation, open Settings from the prompt and allow Code on the Go to install unknown apps. Revoke that permission later if desired.

## 4. First-run safety test

1. Open GalleryPilot.
2. Grant **full photo access** if Android offers a choice between selected photos and all photos. Selected-only access will not scan the whole library.
3. Start with a small scan/test batch if the app offers a batch limit. Do not immediately process all 14,000 photos.
4. Review every candidate. The app uses heuristics, not human-level judgement; a blurry but meaningful photo can still be flagged.
5. Copy only selected candidates into `Pictures/GalleryPilot Review`.

## Safety guarantees and limitations of this MVP

- The app has no internet permission and does not upload image contents.
- It does not delete, move, or edit original photos.
- Selected candidates are copied into a separate review album, which uses extra storage.
- This MVP scans still images, not videos.
- It detects screenshot-like names/paths, blur/exposure issues, and visually similar candidates using lightweight heuristics. It does not truly understand whether a photo is personally valuable.
- Do not empty Recently Deleted or run a bulk-delete action as part of this workflow.

If project sync/build fails, share a screenshot or the exact first error message. Do not change Gradle versions or permissions randomly; diagnose the first error first.
