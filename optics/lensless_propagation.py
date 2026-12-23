#!/usr/bin/env python3
"""
Screen Projector AI — lensless scalar diffraction experiment (research prototype).

This propagates a sampled COMPLEX optical field with the angular-spectrum
method. A normal phone display is an intensity emitter, not a coherent,
phase-addressable source. Therefore the default input model (sqrt(image
intensity), zero phase) is a deliberately idealised assumption, NOT a
validated physical model of a Galaxy A06 display and NOT a projector.

Run:
  python lensless_propagation.py input.png --distance 2.0 --pitch-um 70 --wavelength-nm 550
Outputs:
  propagated_intensity.png
  propagation_report.json
"""
from __future__ import annotations
import argparse, json
from pathlib import Path
import numpy as np
from PIL import Image

def angular_spectrum(field: np.ndarray, pitch_m: float, wavelength_m: float, z_m: float) -> np.ndarray:
    """Scalar angular-spectrum propagation in a homogeneous medium (paraxiality not assumed)."""
    if field.ndim != 2 or min(field.shape) < 2:
        raise ValueError("Input field must be a 2D array at least 2x2.")
    ny, nx = field.shape
    fx = np.fft.fftfreq(nx, d=pitch_m)
    fy = np.fft.fftfreq(ny, d=pitch_m)
    FX, FY = np.meshgrid(fx, fy)
    k = 2.0 * np.pi / wavelength_m
    kx, ky = 2.0 * np.pi * FX, 2.0 * np.pi * FY
    kz_sq = k*k - kx*kx - ky*ky
    propagating = kz_sq >= 0
    kz = np.sqrt(np.maximum(kz_sq, 0.0))
    transfer = np.zeros_like(field, dtype=np.complex128)
    transfer[propagating] = np.exp(1j * kz[propagating] * z_m)
    return np.fft.ifft2(np.fft.fft2(field) * transfer)

def main():
    ap = argparse.ArgumentParser(description="Idealised scalar diffraction propagation experiment.")
    ap.add_argument("image", type=Path, help="Input image (PNG/JPEG).")
    ap.add_argument("--distance", type=float, default=2.0, help="Propagation distance in metres.")
    ap.add_argument("--pitch-um", type=float, default=70.0, help="Assumed source pixel pitch in micrometres.")
    ap.add_argument("--wavelength-nm", type=float, default=550.0, help="Single assumed wavelength in nanometres.")
    ap.add_argument("--size", type=int, default=512, help="Square simulation grid size (128–2048).")
    ap.add_argument("--out", type=Path, default=Path("lensless-results"))
    args = ap.parse_args()
    if args.distance <= 0 or args.pitch_um <= 0 or not 380 <= args.wavelength_nm <= 750:
        ap.error("Distance and pixel pitch must be positive; wavelength must be 380–750 nm.")
    if not 128 <= args.size <= 2048:
        ap.error("--size must be between 128 and 2048.")
    img = Image.open(args.image).convert("L").resize((args.size, args.size))
    intensity = np.asarray(img, dtype=np.float64) / 255.0
    # Idealised amplitude-only source assumption; actual phone panel phase/coherence
    # and angular emission are unknown and are not represented by this model.
    source = np.sqrt(intensity).astype(np.complex128)
    pitch = args.pitch_um * 1e-6
    wavelength = args.wavelength_nm * 1e-9
    propagated = angular_spectrum(source, pitch, wavelength, args.distance)
    wall_intensity = np.abs(propagated)**2
    peak = float(wall_intensity.max())
    normalized = wall_intensity / peak if peak > 0 else wall_intensity
    args.out.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.uint8(np.clip(normalized, 0, 1) * 255)).save(args.out / "propagated_intensity.png")
    report = {
        "project": "Screen Projector AI — lensless scalar diffraction experiment",
        "model": "Angular spectrum, monochromatic scalar field, idealised coherent propagation",
        "inputs": {"image": str(args.image), "grid_pixels": args.size, "source_pixel_pitch_um": args.pitch_um,
                   "wavelength_nm": args.wavelength_nm, "distance_m": args.distance},
        "sampling": {"sampled_width_mm": args.size * args.pitch_um / 1000,
                     "frequency_nyquist_cycles_per_m": 1/(2*pitch)},
        "limitations": [
            "This is a numerical propagation experiment, not a physical projection.",
            "A Galaxy A06 display is not a phase-addressable coherent holographic source.",
            "The zero-phase amplitude model is an idealisation, not measured phone-display wavefront data.",
            "The model omits display angular emission, RGB spectral bandwidth, pixel aperture details, ambient light, wall reflectance and human visual perception.",
            "It cannot create optical gain, focus light into a bright enlarged image, or overcome conservation of radiance.",
            "Experimental validation requires measuring the actual display's emitted field and comparing predicted and measured wall-plane intensity."
        ],
        "output": "propagated_intensity.png"
    }
    (args.out / "propagation_report.json").write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(json.dumps(report, indent=2))
if __name__ == "__main__":
    main()
