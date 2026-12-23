# Screen Projector AI — Computational Optics Research

This folder contains a **Python research experiment**. It is not code that can run inside the static GitHub Pages app or directly on the Galaxy A06 browser.

## 1. Run the lensless propagation experiment

Install Python 3.11+ and dependencies:

```bash
python -m pip install -r requirements.txt
```

Choose a high-contrast PNG/JPEG test image and run:

```bash
python lensless_propagation.py test-pattern.png --distance 2 --screen-width-mm 70 --mode incoherent
```

The output folder `lensless-results/` contains:
- `propagated_intensity.png` — normalized simulated wall-plane pattern;
- `propagation_report.json` — source assumptions, sampling and limitations.

Useful options:
- `--distance 2` sets source-to-wall distance in metres.
- `--screen-width-mm 70` sets the assumed active width represented by the square test image. Replace 70 with a measurement of the phone's active display width.
- `--display-pixels 720` records the approximate number of physical pixels across that width. Replace it with the actual panel resolution across the measured width.
- `--mode incoherent` averages independent random-phase realisations and is the better first approximation for an ordinary phone display.
- `--mode coherent` shows an idealised coherent-source comparison.
- `--wavelength-nm 550` selects a single assumed wavelength.
- `--size 512` changes computational resolution; larger grids take longer.

The model now separates the computational sample spacing from the estimated physical display pixel pitch. A scaled Fresnel transform calculates the corresponding wall-plane sampling and field of view. These are important corrections: treating a 70-micrometre physical pixel as the spacing of every computational sample would represent the wrong screen size.

## 2. What the two source modes mean

**Coherent** assumes a single idealised, zero-phase complex field. This is useful for studying a holographic-style upper-bound scenario, but it is not how a normal phone screen behaves.

**Incoherent** gives each computational source sample an independent random phase, propagates the field, and averages the resulting intensities. This is a simplified approximation of mutually incoherent display pixels. It is not a measured Galaxy A06 model, and the finite number of random realisations introduces simulation noise.

Neither mode proves that a sharp or bright image will form on a wall. The output is normalized for visual comparison and is not an absolute brightness measurement.

## 3. Where Optiland fits

Optiland is an optical-design and analysis framework for modelling candidate optical systems and evaluating quantities such as wavefront, PSF and MTF. It may help us compare optical or diffractive configurations. It does not turn a phone display into a projector. The current propagation script uses a transparent NumPy implementation rather than depending on a version-specific Optiland API. Any future integration must be checked against a documented Optiland example and this reference calculation.

## 4. Critical physical limitation

A phone display is an extended, broadband intensity source. It does not independently set the optical phase of every pixel like a phase spatial-light-modulator (SLM). The incoherent model is a better starting approximation than assuming the whole screen is one coherent source, but it still needs measurements.

Software can calculate and optimize patterns; it cannot create optical gain, increase the panel's radiance, or violate conservation of radiance. Lensless or holographic image formation may require a physical amplitude/phase modulator or diffractive element. A static diffractive element also does not automatically provide arbitrary moving-video control.

## 5. Validation plan

1. Measure the A06 active display width and confirm the horizontal pixel resolution.
2. Run both modes using the same test image, distance and wavelength. Compare their simulated wall-plane patterns.
3. Capture the actual display and wall setup at known distances. A phone camera can provide qualitative comparison, but not calibrated radiance or coherence measurements.
4. Compare measured contrast, image correlation and illuminated area with simulation.
5. Only then decide whether a separate optical modulator or diffractive component is necessary.

Do not claim a working wall projector until a moving image has been physically observed and measured on a wall.
