#!/usr/bin/env python3
"""
Screen Projector AI — Stage 13: finite-distance phase reconstruction test.

This is a numerical experiment for an IDEAL phase-only modulator. It uses
angular-spectrum propagation between two parallel planes with the same
sample pitch and a Gerchberg–Saxton-style alternating constraint loop.

It does NOT model the Galaxy A06 as a phase modulator. It does NOT prove
that a normal phone display can form a wall image. It does not model a
physical lens, diffuser, real panel radiometry, or absolute wall brightness.
"""
from __future__ import annotations
import argparse
import json
from pathlib import Path
import numpy as np
from PIL import Image


def transfer_function(n: int, pitch_m: float, wavelength_m: float,
                      distance_m: float) -> np.ndarray:
    f = np.fft.fftfreq(n, d=pitch_m)
    fx, fy = np.meshgrid(f, f)
    k = 2.0 * np.pi / wavelength_m
    kx, ky = 2.0 * np.pi * fx, 2.0 * np.pi * fy
    kz2 = k*k - kx*kx - ky*ky
    valid = kz2 >= 0
    kz = np.sqrt(np.maximum(kz2, 0.0))
    h = np.zeros((n, n), dtype=np.complex128)
    h[valid] = np.exp(1j * kz[valid] * distance_m)
    return h


def propagate(field: np.ndarray, h: np.ndarray) -> np.ndarray:
    return np.fft.ifft2(np.fft.fft2(field) * h)


def load_target(path: Path, n: int) -> np.ndarray:
    image = Image.open(path).convert("L").resize((n, n), Image.Resampling.LANCZOS)
    target = np.asarray(image, dtype=np.float64) / 255.0
    return np.sqrt(np.clip(target, 0.0, 1.0))


def main() -> None:
    p = argparse.ArgumentParser(description="Finite-distance phase-only reconstruction simulation.")
    p.add_argument("image", type=Path, help="Desired image at the reconstruction plane.")
    p.add_argument("--size", type=int, default=256, help="Square grid, 64–1024.")
    p.add_argument("--screen-width-mm", type=float, default=70.0,
                   help="Physical width represented by the simulation grid.")
    p.add_argument("--distance-m", type=float, default=2.0,
                   help="Distance between modulator and reconstruction planes.")
    p.add_argument("--wavelength-nm", type=float, default=550.0)
    p.add_argument("--iterations", type=int, default=120)
    p.add_argument("--seed", type=int, default=13)
    p.add_argument("--out", type=Path, default=Path("reconstruction-results"))
    a = p.parse_args()

    if not 64 <= a.size <= 1024:
        p.error("--size must be 64–1024.")
    if a.screen_width_mm <= 0 or a.distance_m <= 0:
        p.error("Screen width and distance must be positive.")
    if not 380 <= a.wavelength_nm <= 750 or not 1 <= a.iterations <= 1000:
        p.error("Wavelength must be 380–750 nm and iterations 1–1000.")

    n = a.size
    dx = (a.screen_width_mm / 1000.0) / n
    wavelength = a.wavelength_nm * 1e-9
    h_forward = transfer_function(n, dx, wavelength, a.distance_m)
    h_backward = transfer_function(n, dx, wavelength, -a.distance_m)
    target = load_target(a.image, n)
    target /= max(float(target.max()), 1e-12)

    rng = np.random.default_rng(a.seed)
    phase = rng.uniform(-np.pi, np.pi, (n, n))
    errors = []
    uniform_amplitude = np.ones((n, n), dtype=np.float64)

    for _ in range(a.iterations):
        modulator_field = uniform_amplitude * np.exp(1j * phase)
        wall_field = propagate(modulator_field, h_forward)
        wall_phase = np.angle(wall_field)
        constrained_wall = target * np.exp(1j * wall_phase)
        back_field = propagate(constrained_wall, h_backward)
        phase = np.angle(back_field)

        norm_wall = np.abs(wall_field)
        norm_wall /= max(float(norm_wall.max()), 1e-12)
        errors.append(float(np.mean((norm_wall - target) ** 2)))

    final_wall = propagate(np.exp(1j * phase), h_forward)
    reconstructed = np.abs(final_wall)
    reconstructed /= max(float(reconstructed.max()), 1e-12)
    final_error = float(np.mean((reconstructed - target) ** 2))

    a.out.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.uint8(phase / (2*np.pi) * 255)).save(
        a.out / "finite_distance_phase_map.png")
    Image.fromarray(np.uint8(np.clip(reconstructed, 0, 1) * 255)).save(
        a.out / "finite_distance_reconstruction.png")
    Image.fromarray(np.uint8(np.clip(target, 0, 1) * 255)).save(
        a.out / "finite_distance_target.png")

    report = {
        "stage": 13,
        "experiment": "Finite-distance angular-spectrum phase reconstruction",
        "assumed_device": "Ideal phase-only spatial light modulator",
        "parameters": {
            "grid": f"{n}x{n}",
            "represented_aperture_width_mm": a.screen_width_mm,
            "computational_sample_pitch_um": dx * 1e6,
            "distance_m": a.distance_m,
            "wavelength_nm": a.wavelength_nm,
            "iterations": a.iterations,
            "seed": a.seed
        },
        "outputs": [
            "finite_distance_phase_map.png",
            "finite_distance_reconstruction.png",
            "finite_distance_target.png"
        ],
        "metrics": {
            "final_normalized_amplitude_mse": final_error,
            "sampled_iteration_mse": errors[::max(1, len(errors)//10)]
        },
        "interpretation": [
            "The phase map is calculated for an ideal phase-controlling modulator.",
            "The two planes use the same sample pitch and computational field of view; this simulation does not claim optical magnification.",
            "Normalized amplitude error is a numerical comparison, not a measurement of wall brightness or perceived image quality."
        ],
        "limitations": [
            "The Galaxy A06 PLS LCD is not a phase-only spatial light modulator.",
            "Displaying the phase-map PNG on the phone does not apply the encoded optical phase.",
            "This scalar monochromatic model omits finite pixel aperture, RGB bandwidth, measured source coherence, panel angular emission, polarization, wall reflectance and ambient light.",
            "No physical optical reconstruction has been performed by this script.",
            "A physical phase modulator or another validated wavefront-control mechanism would be needed to test this phase-only design."
        ]
    }
    (a.out / "reconstruction_report.json").write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
