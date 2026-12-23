# Screen Projector AI — Computational Optics Research

These Python research experiments do not run inside the static GitHub Pages app or directly on the Galaxy A06 browser.

## Stage 15 — Galaxy A06 optical bridge baseline test

Open the live browser test page at `https://josephine-junior-dev.github.io/screen-projectorAi/optics/a06-wall-test.html` on the Galaxy A06. It displays grid, checkerboard, crosshair and moving-bar patterns at selectable scales. Use it in a dark room facing a plain wall to test whether the phone's emitted light transfers a recognisable spatial pattern. Record the wall distance and whether a pattern or only a glow is visible. This is a baseline experiment, not a projection solution; the page cannot focus light or create optical phase control. A failure to see a pattern is useful evidence that a physical optical mechanism is required.

## Stage 14 — Moving-video frame sequence experiment

This stage samples frames from an input video, calculates a finite-distance phase pattern for each sampled frame, and saves the simulated target-plane reconstruction. Each frame is initialised from the previous frame's phase pattern (temporal warm-start) to investigate whether frame-to-frame optimisation can be made more stable.

Install the dependencies (including OpenCV):

```bash
pip install -r requirements.txt
```

Run:

```bash
python video_reconstruction.py sample-video.mp4 --size 128 --iterations 35 --distance-m 2 --max-frames 60
```

Outputs are saved in `video-reconstruction-results/`:
- `phase_frames/frame_XXXX.png` — calculated phase pattern for an ideal phase-only modulator;
- `simulated_frames/frame_XXXX.png` — normalised simulated target-plane intensity;
- `video_reconstruction_report.json` — sampling, processing speed, per-frame error and limitations.

The default is deliberately modest (128 × 128, 35 iterations, at most 60 sampled frames) so the experiment is more practical to run on an ordinary computer. It is **offline frame processing**, not real-time playback. Increase the grid or iteration count only after checking available memory and processing time.

**Critical limitation:** this pipeline assumes coherent illumination and an ideal phase-only spatial light modulator. The Galaxy A06 PLS LCD is an intensity display and cannot turn these grayscale PNG values into the required optical phase. This stage does not produce a wall image, does not establish usable brightness, does not prove flicker-free video, and does not demonstrate projection. The processing FPS reported is software throughput only, not a supported physical display frame rate.

## Stage 13 — Finite-distance optical reconstruction

A new experiment propagates a calculated phase-only field from a modulator plane to a target plane at a specified distance, then iteratively adjusts phase to approximate the target image.

Run:

```bash
python finite_distance_reconstruction.py test-pattern.png --distance-m 2 --screen-width-mm 70 --wavelength-nm 550
```

The default grid is 256 × 256. Results are saved in `reconstruction-results/`:
- `finite_distance_phase_map.png` — phase map for an ideal phase modulator;
- `finite_distance_reconstruction.png` — simulated target-plane amplitude;
- `finite_distance_target.png` — resized target;
- `reconstruction_report.json` — parameters, error metric and limitations.

This uses angular-spectrum propagation between parallel planes. Both planes use the same computational sample pitch and field of view; **this experiment does not claim image magnification**. The error metric compares normalized amplitudes, not absolute brightness or perceived quality.

**Critical hardware limitation:** the calculation assumes an ideal phase-only spatial light modulator. The Galaxy A06 PLS LCD is an intensity display, not a phase-only modulator. Showing the phase-map PNG on the phone will not apply its optical phase and will not create the simulated image on a wall. A physical phase modulator or another experimentally validated wavefront-control mechanism is needed to test this phase-only design.

## Stage 12 — Galaxy A06 display geometry model

Run:

```bash
python a06_display_model.py
```

This estimates display dimensions and pixel pitch from published diagonal and resolution. Optional measured dimensions can be supplied with `--measured-width-mm` and `--measured-height-mm`. The model leaves brightness, spectrum, angular emission and coherence blank because these have not been measured.

## Stage 11 — Phase hologram optimiser

Run:

```bash
python hologram_optimizer.py test-pattern.png --size 512 --iterations 150
```

This is a Gerchberg–Saxton Fourier-plane phase-retrieval prototype for an ideal calibrated phase SLM. It is not a calibrated finite-distance projector.

## Lensless propagation

Run:

```bash
python lensless_propagation.py test-pattern.png --distance 2 --screen-width-mm 70 --mode incoherent
```

This compares idealised coherent propagation with a simplified random-phase incoherent display model. Results are normalized and are not absolute brightness predictions.

## What must happen before a wall-video claim

1. Measure the actual A06 active display dimensions and pixel/subpixel layout.
2. Measure panel luminance, RGB spectrum and angular brightness with suitable instruments.
3. Establish whether the emitted light has useful spatial coherence (or whether an added coherent source/modulator is necessary).
4. Select a physical wavefront-control mechanism and model its real pixel pitch, phase/amplitude response and calibration.
5. Test a static target at a known wall distance, then test moving video and measure contrast, image size and brightness.

Software can calculate and optimise patterns, but it cannot create optical gain or make the A06 display independently control optical phase. No physical wall projection has yet been demonstrated. The success criterion remains a moving video physically visible on a wall.

## Stage 16 — A06 optical feasibility measurement

Open the deployed `stage16.html` page on the Galaxy A06. It displays white, grey, checkerboard, fine-bar, crosshair and moving patterns for a direct screen-to-wall experiment. Record the phone-to-wall distance, brightness setting, optional ambient/wall lux readings, visible pattern dimensions and what is actually recognisable on the wall. Export each run as JSON so measurements can be compared.

Repeat in a dark room at several distances (for example 10 cm, 30 cm and 1 m). A diffuse glow is not an image; a recognisable static pattern is not yet proof of usable moving video. Lux values are manual observations, not calibrated measurements. This test page does not make the phone project and does not establish absolute radiance, contrast or optical efficiency.

## Stage 17 — Optical evidence analyzer

Open `stage17.html` in the deployed app and import one or more JSON records exported from Stage 16. It compares recorded distance, brightness, reported wall pattern and visible dimensions. It distinguishes diffuse glow, faint pattern, recognisable static pattern and recognisable moving pattern, then recommends a next experiment. A demonstration-data button is provided but clearly labelled and excluded from real conclusions.

The analyzer uses manual observations only. It cannot infer optical phase, coherence, radiance, resolution or projection efficiency. Its output is a research aid, not evidence that the Galaxy A06 can project a usable video.
