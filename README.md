# Screen Projector AI

An Android-first installable web app foundation for a personal cinema experience.

## Current working features
- Select and play a video file stored on the device.
- Full-screen playback and picture-in-picture where the browser supports it.
- Player volume control.
- Optional bass and dialogue processing through the Web Audio API (browser/device support varies).
- Cinema, Football, Concert and Family viewing guidance.
- Responsive installable PWA shell with basic offline caching.

## Important hardware limits
A normal phone screen cannot be turned into a wall projector by software. Projection requires a projector or compatible external display. This app does not claim to discover or cast to every TV. On Android, users can use the device's built-in Cast/Smart View feature, a compatible receiver, or a wired video output where the phone supports it.

The app cannot increase the physical maximum volume of a phone or speaker. Its audio processing applies only to media played in this app. Protected streaming apps may block mirroring; use their official TV apps or supported casting methods.

## Run
Open the site over HTTPS, or deploy this repository with GitHub Pages. On Android Chrome, use the browser menu and choose **Install app** / **Add to Home screen**.

## Next engineering milestones
1. Add a native Android companion for reliable Android MediaRouter / Cast integration.
2. Add a receiver application for a second phone or supported TV.
3. Add real device-to-device signalling and pairing.
4. Add measured screen calibration using camera guidance and device-specific correction support.
5. Add opt-in AI features only where a real model/service is connected.

No AI model or universal casting backend is included in this first foundation; the viewing modes currently provide practical setup guidance rather than pretending to be an AI service.