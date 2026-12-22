# Screen Projector AI

An Android-first cinema experience prototype with a camera-based wall assessment tool.

## Working in the current web app
- Select and play a video stored on the device.
- Full-screen playback and picture-in-picture where supported.
- Player volume control and optional Web Audio bass/dialogue processing (browser support varies).
- Cinema, Football, Concert and Family viewing guidance.
- **Wall Scanner prototype:** asks permission to use the rear camera, shows a live camera view and estimates average frame brightness to give basic room-lighting guidance.
- Installable PWA shell and basic offline caching.

## Important distinction: wall scanning is not wall projection
The Wall Scanner only analyses the camera image. It does not measure wall dimensions or distance, and it does not project video onto the wall. A normal smartphone display, camera or LED flash cannot be turned into a focused movie projector by JavaScript or Android code alone. A real wall image requires an optical projection light source and image-forming optics (built-in or external).

## Android-native roadmap
The next native Android phase should use Kotlin, CameraX, ARCore (including Depth API only on supported devices), AndroidX Media3, and Google Cast SDK where appropriate. ARCore can support surface understanding and placement guidance; it does not create optical projection. Gemini can provide an AI assistant after a secure backend is configured; never put a Gemini API key in browser code.

## Device and privacy notes
- Camera scanning requires HTTPS, a supported browser, and user permission.
- Camera frames are analysed locally in the browser; this prototype does not upload camera footage.
- Brightness is an approximate camera-frame reading affected by auto-exposure and device differences.
- Casting works only with compatible receivers; Android system Smart View/Cast is still the practical whole-screen route.
- Protected streaming apps may block mirroring. Use their official TV apps or supported casting.
- Audio processing affects only videos played in this app and cannot exceed hardware volume limits.

## Run
Open the site over HTTPS. On Android Chrome, use the browser menu and choose Install app / Add to Home screen.
