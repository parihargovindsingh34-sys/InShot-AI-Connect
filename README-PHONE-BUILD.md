# InShot AI Connect — phone-only cloud build

This package includes a GitHub Actions workflow for building the Android starter APK without a laptop.

## Build using an Android phone
1. Sign in to GitHub in your phone browser and create a new repository.
2. Upload the contents of this project folder to the repository (keep the `.github/workflows/android.yml` path).
3. Open the repository's **Actions** tab.
4. Select **Build InShot AI Connect APK**, then **Run workflow**.
5. Wait for the workflow to finish successfully.
6. Open that completed workflow run, find **Artifacts**, and download `InShot-AI-Connect-debug-apk`.
7. Extract the downloaded artifact ZIP. It contains `app-debug.apk`. Tap it to install, allowing installation from your browser/files app if Android asks.

## Important
- This builds the companion-app prototype only.
- It can select a video, create/share an editing checklist, open the editing brief in ChatGPT, and attempt to share the video to InShot.
- It does NOT remotely control InShot's timeline, trimming, effects, captions, or export. InShot has no public API for those controls.
- A successful cloud build does not mean InShot's share intent is supported on every app version/device.
