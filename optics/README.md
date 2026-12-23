# Screen Projector AI — Computational Optics Research

This folder contains Python research experiments. They do not run inside the static GitHub Pages app or directly on the Galaxy A06 browser.

## Stage 12 — Galaxy A06 display model

Samsung publishes the base Galaxy A06 display as a 6.7-inch (171.3 mm full-rectangle diagonal), 720 × 1600 PLS LCD. The geometry script converts these published values into estimated panel width, height, pixel density and pixel pitch.

Run:

```bash
python a06_display_model.py
```

It creates `a06-display-model.json`. To use measured active dimensions instead of the geometric estimate:

```bash
python a06_display_model.py --measured-width-mm 70 --measured-height-mm 155
```

Replace those example measurements with dimensions measured on the actual illuminated screen. The default geometric estimate is not a direct physical measurement; rounded corners and the illuminated aperture can reduce the usable area.

**What is not known:** Samsung's public specification does not provide the panel's calibrated luminance, spectral power distribution, angular emission profile, spatial coherence, or per-pixel optical phase response. The model deliberately leaves those values blank rather than inventing them. The PLS LCD is an intensity display, not a phase-only holographic SLM.

## Stage 11 — AI holographic pattern optimiser

Run:

```bash
python hologram_optimizer.py test-pattern.png --size 512 --iterations 150
```

The `hologram-results/` folder contains a phase map, simulated Fourier-plane reconstruction, resized target and JSON report. This Gerchberg–Saxton prototype calculates a phase map for an ideal calibrated phase spatial light modulator (SLM).

**Critical:** displaying the grayscale phase-map PNG on a normal Samsung screen does not turn brightness pixels into optical phase shifts and will not create the simulated wall image. The basic solver is a Fourier-plane algorithm, not yet a calibrated finite-distance holographic projector.

## Lensless propagation experiment

Run:

```bash
python lensless_propagation.py test-pattern.png --distance 2 --screen-width-mm 70 --mode incoherent
```

This uses a scaled Fresnel transform and compares idealised coherent propagation with a simplified random-phase incoherent display model. Results are normalized and are not absolute brightness predictions.

## Physical limits and next measurements

A phone display is an extended, broadband intensity source. Software can calculate patterns but cannot create optical gain, increase panel radiance or independently control optical phase. A lensless or holographic image-forming system may need a physical amplitude/phase modulator or diffractive element.

To progress from estimates to a device-specific model, we need measured:
1. Actual illuminated screen width and height.
2. Screen luminance (in nits) at controlled brightness settings.
3. Spectral output across red, green and blue.
4. Angular brightness profile.
5. Pixel aperture and subpixel layout.
6. Whether any practical optical arrangement can form a measurable image at a wall.

A phone camera can provide qualitative comparisons, but it is not a calibrated radiometer or coherence measurement instrument. Do not claim a working projector until a moving video is physically visible on a wall.
