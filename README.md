# Screen Projector AI

Screen Projector AI is being developed as a native Android application, with the existing web workspace retained as a companion prototype.

## Native Android app

Source code is in `app/`.

Current first milestone:
- Native Android application structure (Kotlin).
- Local video selection using Android's document picker.
- Native video playback using AndroidX Media3 / ExoPlayer.
- Detection of connected external displays through Android DisplayManager.
- ARCore device-availability check.
- Automated GitHub Actions debug-APK build.

## Build

The Android APK is built by `.github/workflows/android-apk.yml`.

After a successful GitHub Actions run, download the artifact named `screen-projector-ai-debug-apk`. The debug APK is for testing, not Play Store release.

## Roadmap

1. Verify APK build and install on a physical Android phone.
2. Implement and test wireless receiver discovery and media casting.
3. Add supported screen-capture/projection workflows where Android and receiver hardware permit.
4. Add ARCore-based room measurement and calibration on supported devices.
5. Add the AI cinema guidance layer.

## Honest capability boundary

The current native milestone plays selected videos on the phone and detects connected external displays. It does not yet provide completed wireless TV casting, phone-to-phone receiver functionality, or physical optical projection. A phone LCD cannot project a focused image onto a wall through software alone; optical projection requires compatible physical hardware. ARCore availability varies by device.

## Existing web workspace

The GitHub Pages workflow and browser-based optical/media preparation workspace remain in the repository. The web workspace is not a substitute for the native Android APK.
