# Screen Projector AI — Computational Optics Research

This folder contains Python research experiments. They do not run inside the static GitHub Pages app or directly on the Galaxy A06 browser.

## 1. Lensless propagation experiment

Install Python 3.11+ and dependencies:

```bash
python -m pip install -r requirements.txt
```

Run:

```bash
python lensless_propagation.py test-pattern.png --distance 2 --screen-width-mm 70 --mode incoherent
```

The `lensless-results/` folder contains a normalized simulated wall-plane image and a JSON report.

Useful options:
- `--distance 2`: source-to-wall distance in metres.
- `--screen-width-mm 70`: assumed active display width represented by the square test image. Replace with a measurement.
- `--display-pixels 720`: approximate physical pixels across that width. Replace with the panel's actual horizontal resolution.
- `--mode incoherent`: averages random-phase realisations; the better first approximation for ordinary phone display pixels.
- `--mode coherent`: idealised coherent-source comparison.
- `--wavelength-nm 550`: assumed single wavelength.
- `--size 512`: computational grid resolution.

The model separates computational sample spacing from estimated physical display pixel pitch and uses a scaled Fresnel transform. Neither source mode proves that a sharp or bright wall image will form. Results are normalized, not absolute brightness predictions.

## 2. Stage 11 — AI holographic pattern optimiser

A Gerchberg–Saxton phase-retrieval prototype has been added:

```bash
python hologram_optimizer.py test-pattern.png --size 512 --iterations 150
```

The `hologram-results/` folder contains:
- `phase_pattern_for_phase_slm.png` — grayscale encoding of a calculated 0-to-2π phase map;
- `simulated_reconstruction.png` — normalized simulated Fourier-plane reconstruction;
- `target_image.png` — resized target;
- `hologram_report.json` — algorithm, settings, error metric and hardware limitations.

This is a **computational phase-pattern design experiment**. The algorithm iteratively adjusts a phase-only field to approximate a target intensity distribution in the Fourier plane. It is a first proof-of-algorithm, not a calibrated finite-distance holographic projector.

**Critical:** the phase map is intended for an ideal calibrated phase spatial light modulator (SLM). Displaying the grayscale PNG on a normal Samsung LCD/OLED does not turn its brightness pixels into optical phase shifts and will not produce the simulated wall image. The Galaxy A06 is not a phase-only SLM. We must not claim otherwise.

The current optimiser records wavelength and distance for experiment planning, but its basic Fourier-plane solver does not yet use them to calibrate physical pixel pitch or reconstruction scale. That is a required next refinement before hardware predictions.

## 3. Where Optiland fits

Optiland can help model candidate optical systems and evaluate quantities such as wavefront, PSF and MTF. It does not turn a phone display into a projector. The current scripts use transparent NumPy implementations rather than depending on a version-specific Optiland API. Any integration must be checked against documented examples and reference calculations.

## 4. Critical physical limitation

A phone display is an extended, broadband intensity source. It does not independently set the optical phase of every pixel like a phase SLM. Software can calculate and optimise patterns, but cannot create optical gain, increase panel radiance, or violate conservation of radiance. Lensless/holographic image formation may require a physical amplitude/phase modulator or diffractive element. A static diffractive element also does not automatically provide arbitrary moving-video control.

## 5. Validation and next work

1. Measure the A06 active display width and confirm its horizontal pixel resolution.
2. Compare coherent and incoherent propagation simulations.
3. Run the phase optimiser on a high-contrast target and inspect its reconstruction and error report.
4. Refine the optimiser to model finite-distance propagation, physical modulator pixel pitch, phase quantisation and measured illumination.
5. Compare predictions with optical measurements. A phone camera can provide qualitative images, but not calibrated radiance or coherence measurements.
6. Only then decide whether a separate optical modulator or diffractive component is necessary.

The success criterion remains a moving video physically visible on a wall. No simulation or app screen alone counts as success.
