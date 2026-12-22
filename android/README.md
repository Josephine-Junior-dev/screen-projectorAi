# Screen Projector AI — Android companion (Phase 1)

This native Android app is the first hardware-aware companion for Screen Projector AI.

## Included
- Native video selection through Android's document picker.
- Local video playback using AndroidX Media3.
- Detection of Android presentation displays.
- Device and display compatibility report.
- Clear handling when no projector hardware is exposed.

## Physical projection requirement
An Android app cannot turn an ordinary phone screen, camera, or LED flash into a wall projector. A real projected image needs an optical engine: a light source, image-forming element and projection lens. Built-in projector phones may expose manufacturer-specific controls; there is no universal Android projector API.

This build intentionally does not invent OEM intents or send undocumented hardware commands. The next integration requires a confirmed SDK/API or documented launch mechanism from each phone manufacturer.

## Build
Open the `android/` folder in Android Studio, allow Gradle sync, then run the `app` configuration on an Android device (API 26+).

## Phase 2
- Add verified OEM adapters after obtaining official projector API documentation.
- Add and verify real projector video/audio output on supported hardware.
- Add wall geometry and focus calibration only where actual projection hardware supports it.
- Evaluate a powered optical accessory for phones without built-in projection.
