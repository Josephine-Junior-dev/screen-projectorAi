#!/usr/bin/env python3
"""
Screen Projector AI — lensless free-space propagation research prototype.

This script compares two deliberately simplified source models:
  coherent: one idealised, zero-phase complex field;
  incoherent: independent random-phase realisations, with intensities averaged.

The incoherent mode is a closer first approximation to an ordinary emissive
phone display, whose pixels do not share a controlled optical phase. It is
still NOT a measured Galaxy A06 model.

A one-step Fresnel transform is used so the output sampling and wall-plane
field of view scale with wavelength and distance. The output is a diffraction
simulation, NOT a claim that a phone can project a sharp, bright image.

Run:
  python lensless_propagation.py input.png --distance 2 --screen-width-mm 70 --mode incoherent
"""
from __future__ import annotations
import argparse
import json
from pathlib import Path
import numpy as np
from PIL import Image


def fresnel_scaled(field: np.ndarray, input_pitch_m: float,
                   wavelength_m: float, distance_m: float) -> tuple[np.ndarray, float]:
    """One-step Fresnel propagation; returns output field and output sample pitch."""
    if field.ndim != 2 or field.shape[0] != field.shape[1] or field.shape[0] < 2:
        raise ValueError("Input field must be a square 2D array at least 2x2.")
    n = field.shape[0]
    coords = (np.arange(n) - n // 2) * input_pitch_m
    X, Y = np.meshgrid(coords, coords)
    k = 2.0 * np.pi / wavelength_m
    input_chirp = np.exp(1j * k * (X * X + Y * Y) / (2.0 * distance_m))
    spectrum = np.fft.fftshift(np.fft.fft2(np.fft.ifftshift(field * input_chirp)))
    output_pitch = wavelength_m * distance_m / (n * input_pitch_m)
    out_coords = (np.arange(n) - n // 2) * output_pitch
    X2, Y2 = np.meshgrid(out_coords, out_coords)
    output_chirp = np.exp(1j * k * (X2 * X2 + Y2 * Y2) / (2.0 * distance_m))
    scale = np.exp(1j * k * distance_m) / (1j * wavelength_m * distance_m)
    output = scale * output_chirp * spectrum * (input_pitch_m ** 2)
    return output, output_pitch


def main():
    ap = argparse.ArgumentParser(description="Scaled Fresnel lensless propagation experiment.")
    ap.add_argument("image", type=Path, help="Input image (PNG/JPEG).")
    ap.add_argument("--distance", type=float, default=2.0, help="Source-to-wall distance in metres.")
    ap.add_argument("--screen-width-mm", type=float, default=70.0,
                    help="Assumed active display width represented by the square test image, in mm.")
    ap.add_argument("--display-pixels", type=int, default=720,
                    help="Approximate number of physical display pixels across the active width.")
    ap.add_argument("--wavelength-nm", type=float, default=550.0, help="Single assumed wavelength in nm.")
    ap.add_argument("--size", type=int, default=512, help="Square computational grid (128–2048).")
    ap.add_argument("--mode", choices=("coherent", "incoherent"), default="incoherent",
                    help="Incoherent is the more realistic first approximation for a phone display.")
    ap.add_argument("--realizations", type=int, default=12,
                    help="Random-phase averages for incoherent mode.")
    ap.add_argument("--seed", type=int, default=7, help="Random seed for repeatable results.")
    ap.add_argument("--out", type=Path, default=Path("lensless-results"))
    args = ap.parse_args()

    if args.distance <= 0 or args.screen_width_mm <= 0:
        ap.error("Distance and screen width must be positive.")
    if not 380 <= args.wavelength_nm <= 750:
        ap.error("Wavelength must be between 380 and 750 nm.")
    if not 128 <= args.size <= 2048 or args.display_pixels < 2:
        ap.error("Grid size must be 128–2048 and display-pixels at least 2.")
    if args.realizations < 1 or args.realizations > 500:
        ap.error("Realizations must be between 1 and 500.")

    img = Image.open(args.image).convert("L").resize((args.size, args.size))
    intensity = np.asarray(img, dtype=np.float64) / 255.0
    amplitude = np.sqrt(intensity)
    screen_width_m = args.screen_width_mm / 1000.0
    sample_pitch_m = screen_width_m / args.size
    pixel_pitch_um = (screen_width_m / args.display_pixels) * 1e6
    wavelength_m = args.wavelength_nm * 1e-9

    if args.mode == "coherent":
        source = amplitude.astype(np.complex128)
        propagated, output_pitch = fresnel_scaled(
            source, sample_pitch_m, wavelength_m, args.distance)
        wall_intensity = np.abs(propagated) ** 2
        used_realizations = 1
    else:
        rng = np.random.default_rng(args.seed)
        wall_intensity = np.zeros((args.size, args.size), dtype=np.float64)
        for _ in range(args.realizations):
            phase = rng.uniform(0.0, 2.0 * np.pi, (args.size, args.size))
            source = amplitude * np.exp(1j * phase)
            propagated, output_pitch = fresnel_scaled(
                source, sample_pitch_m, wavelength_m, args.distance)
            wall_intensity += np.abs(propagated) ** 2
        wall_intensity /= args.realizations
        used_realizations = args.realizations

    peak = float(wall_intensity.max())
    normalized = wall_intensity / peak if peak > 0 else wall_intensity
    args.out.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.uint8(np.clip(normalized, 0, 1) * 255)).save(
        args.out / "propagated_intensity.png")

    wall_width_m = args.size * output_pitch
    report = {
        "project": "Screen Projector AI — lensless free-space propagation experiment",
        "method": "One-step scaled Fresnel diffraction integral",
        "source_model": args.mode,
        "inputs": {
            "image": str(args.image),
            "computational_grid": f"{args.size}x{args.size}",
            "assumed_active_screen_width_mm": args.screen_width_mm,
            "approx_physical_display_pixels_across_width": args.display_pixels,
            "estimated_physical_display_pixel_pitch_um": pixel_pitch_um,
            "wavelength_nm": args.wavelength_nm,
            "source_to_wall_distance_m": args.distance,
            "random_phase_realizations": used_realizations
        },
        "sampling": {
            "computational_source_sample_pitch_um": sample_pitch_m * 1e6,
            "wall_plane_sample_pitch_mm": output_pitch * 1000,
            "simulated_wall_plane_width_m": wall_width_m,
            "note": "The square input image represents a square crop of the active display."
        },
        "interpretation": [
            "The output is a normalized diffraction pattern, not an absolute brightness prediction.",
            "Incoherent mode averages independent random-phase fields; it is a simplified model of mutually incoherent display pixels.",
            "The physical display pixel pitch is reported separately from the computational grid spacing."
        ],
        "limitations": [
            "This is a numerical experiment, not a physical projector or a validated Galaxy A06 display model.",
            "A normal phone display does not provide independently controlled optical phase like a phase spatial light modulator.",
            "The single-wavelength scalar Fresnel approximation omits RGB bandwidth, measured angular emission, pixel aperture shape, panel cover glass, ambient light, wall reflectance and human visual perception.",
            "Random-phase averaging is an approximation; it does not replace measured display coherence and radiance data.",
            "No optical gain is created, and conservation of radiance still applies.",
            "A sharp, bright, enlarged wall image is not established by this simulation."
        ],
        "output": "propagated_intensity.png"
    }
    (args.out / "propagation_report.json").write_text(
        json.dumps(report, indent=2), encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
