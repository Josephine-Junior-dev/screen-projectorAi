# Screen Projector AI — Computational Optics Research

This folder is a **desktop/Python research experiment**, not code that can run inside the static GitHub Pages app or directly on the Galaxy A06 browser.

## 1. Run the lensless wave-propagation experiment

Install Python 3.11+ and dependencies:

```bash
python -m pip install -r requirements.txt
```

Choose a high-contrast test image (PNG/JPEG), then run:

```bash
python lensless_propagation.py test-pattern.png --distance 2.0 --pitch-um 70 --wavelength-nm 550
```

The output folder `lensless-results/` contains a simulated wall-plane intensity image and a JSON report. Change distance, pixel pitch and wavelength to compare experiments.

## 2. Where Optiland fits

[Optiland](https://github.com/optiland/optiland) is an MIT-licensed Python optical-design and analysis framework. It supports lens/mirror surfaces, ray tracing, wavefront/PSF/MTF analysis, optimization and, in current documentation, scalar physical-optics propagation. It is useful for modelling candidate optical components and comparing conventional and diffractive designs.

It is **not an AI that turns a phone display into a projector**. It is an optical simulation toolkit. The current script uses a transparent angular-spectrum implementation so this first experiment is reproducible without depending on an unstable or version-specific Optiland API. The next integration task is to validate a specific Optiland physical-optics example against this propagation model, then add an optimisation loop.

## 3. Critical physical limitation

A phone display is an extended, broadband, largely incoherent intensity source. It does not independently set the optical phase of every pixel like a phase spatial-light-modulator (SLM). The script assumes a simplified coherent, zero-phase source so that diffraction can be studied; that assumption is **not a faithful Galaxy A06 display model**.

A useful wall image needs enough light delivered into the viewing area, correct angular distribution and image-forming wavefront control. Software cannot add brightness or optical étendue. A lensless/holographic experiment may require a coherent source and/or a physical amplitude/phase modulator or diffractive element. The Samsung display can only be treated as a candidate source after measuring its spectrum, radiance, pixel pitch, angular emission and coherence.

## 4. Experimental validation plan

1. Photograph/measure a test pattern displayed on the A06; record active panel dimensions and pixel pitch.
2. Measure panel spectrum and angular brightness with suitable instruments; do not infer these from a screenshot.
3. Capture wall-plane intensity at known distances in a darkened setup.
4. Compare measured images with simulated propagation; report correlation, contrast and illuminated area.
5. If the phone panel's coherence and angular output cannot support image reconstruction, test a separate modulator while keeping the A06 as the video source/controller.

Never claim a successful wall projection until a moving image is physically measured on a wall.
