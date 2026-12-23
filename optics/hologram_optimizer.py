#!/usr/bin/env python3
"""
Screen Projector AI — Stage 11: phase-only hologram optimiser.

Gerchberg–Saxton far-field phase retrieval prototype. It computes a phase map
for an ideal phase-modulating spatial light modulator (SLM), then simulates
the reconstructed far-field intensity.

IMPORTANT: the exported grayscale phase map is NOT directly executable as a
hologram on an ordinary Samsung LCD/OLED screen. A normal phone display
modulates intensity, not optical phase. This script is a computational
experiment for evaluating the pattern and the hardware requirement.
"""
from __future__ import annotations
import argparse
import json
from pathlib import Path
import numpy as np
from PIL import Image


def load_target(path: Path, size: int) -> np.ndarray:
    image = Image.open(path).convert("L").resize((size, size), Image.Resampling.LANCZOS)
    target = np.asarray(image, dtype=np.float64) / 255.0
    # A small floor avoids a completely unconstrained dark region.
    return np.sqrt(np.maximum(target, 0.0))


def gerchberg_saxton(target_amplitude: np.ndarray, iterations: int,
                     seed: int) -> tuple[np.ndarray, np.ndarray, list[float]]:
    """Return phase-only SLM pattern, reconstructed amplitude and error history."""
    rng = np.random.default_rng(seed)
    n = target_amplitude.shape[0]
    source_amplitude = np.ones((n, n), dtype=np.float64)
    phase = rng.uniform(-np.pi, np.pi, (n, n))
    target = target_amplitude / max(float(target_amplitude.max()), 1e-12)
    errors: list[float] = []

    for _ in range(iterations):
        source_field = source_amplitude * np.exp(1j * phase)
        image_field = np.fft.fftshift(np.fft.fft2(np.fft.ifftshift(source_field), norm="ortho"))
        image_phase = np.angle(image_field)
        constrained_image = target * np.exp(1j * image_phase)
        updated_source = np.fft.fftshift(
            np.fft.ifft2(np.fft.ifftshift(constrained_image), norm="ortho"))
        phase = np.angle(updated_source)
        # Error of the current constrained reconstruction, scale-normalized.
        reconstructed = np.abs(image_field)
        reconstructed /= max(float(reconstructed.max()), 1e-12)
        errors.append(float(np.mean((reconstructed - target) ** 2)))

    final_field = np.fft.fftshift(
        np.fft.fft2(np.fft.ifftshift(source_amplitude * np.exp(1j * phase)), norm="ortho"))
    reconstructed = np.abs(final_field)
    reconstructed /= max(float(reconstructed.max()), 1e-12)
    return np.mod(phase, 2.0 * np.pi), reconstructed, errors


def save_gray(array: np.ndarray, path: Path) -> None:
    pixels = np.uint8(np.clip(array, 0.0, 1.0) * 255.0)
    Image.fromarray(pixels, mode="L").save(path)


def main() -> None:
    parser = argparse.ArgumentParser(description="Ideal phase-only Gerchberg–Saxton hologram optimiser.")
    parser.add_argument("image", type=Path, help="Target image (PNG/JPEG).")
    parser.add_argument("--size", type=int, default=512, help="Square optimisation grid, 128–1024.")
    parser.add_argument("--iterations", type=int, default=150, help="Gerchberg–Saxton iterations, 1–2000.")
    parser.add_argument("--wavelength-nm", type=float, default=532.0, help="Assumed monochromatic wavelength.")
    parser.add_argument("--distance-m", type=float, default=2.0, help="Illustrative reconstruction distance.")
    parser.add_argument("--seed", type=int, default=11, help="Random seed for repeatable optimisation.")
    parser.add_argument("--out", type=Path, default=Path("hologram-results"))
    args = parser.parse_args()

    if not 128 <= args.size <= 1024:
        parser.error("--size must be between 128 and 1024.")
    if not 1 <= args.iterations <= 2000:
        parser.error("--iterations must be between 1 and 2000.")
    if not 380 <= args.wavelength_nm <= 750 or args.distance_m <= 0:
        parser.error("Wavelength must be 380–750 nm and distance must be positive.")

    target = load_target(args.image, args.size)
    phase, reconstruction, errors = gerchberg_saxton(target, args.iterations, args.seed)
    args.out.mkdir(parents=True, exist_ok=True)

    # 0..255 represents 0..2pi phase for a hypothetical calibrated phase SLM.
    phase_gray = phase / (2.0 * np.pi)
    save_gray(phase_gray, args.out / "phase_pattern_for_phase_slm.png")
    save_gray(reconstruction, args.out / "simulated_reconstruction.png")
    save_gray(target, args.out / "target_image.png")

    report = {
        "project": "Screen Projector AI — Stage 11 phase-only hologram optimisation",
        "algorithm": "Gerchberg–Saxton iterative phase retrieval",
        "assumed_hardware": "Ideal phase-only spatial light modulator (SLM)",
        "inputs": {
            "target_image": str(args.image),
            "grid": f"{args.size}x{args.size}",
            "iterations": args.iterations,
            "wavelength_nm": args.wavelength_nm,
            "illustrative_reconstruction_distance_m": args.distance_m,
            "random_seed": args.seed
        },
        "outputs": {
            "phase_pattern": "phase_pattern_for_phase_slm.png",
            "simulated_reconstruction": "simulated_reconstruction.png",
            "resized_target": "target_image.png"
        },
        "metrics": {
            "final_iteration_error_mse": errors[-1],
            "error_history_sampled": errors[::max(1, len(errors)//10)]
        },
        "limitations": [
            "This is a far-field Fourier-plane phase-retrieval simulation, not a complete finite-distance projector model.",
            "Distance and wavelength are recorded for experiment planning; this basic Fourier-plane solver does not use them to calibrate physical pixel pitch or reconstruction scale.",
            "The phase image encodes 0 to 2pi for an ideal calibrated phase SLM; grayscale values on an ordinary phone screen do not become optical phase shifts.",
            "A Samsung Galaxy A06 display is not a phase-only SLM. Displaying this PNG on the phone will not create the simulated reconstruction.",
            "Real hardware needs phase calibration, pixel-pitch data, illumination/coherence control, alignment and measured optical validation.",
            "The reconstruction is normalized and does not predict absolute wall brightness or establish a moving-video projection."
        ]
    }
    (args.out / "hologram_report.json").write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
