#!/usr/bin/env python3
"""Stage 14: frame-by-frame finite-distance phase-video experiment.

This is a numerical experiment for an ideal phase-only SLM, NOT a phone projector.
"""
import argparse
import json
import math
import time
from pathlib import Path

import cv2
import numpy as np
from PIL import Image


def transfer_function(n, dx, wavelength_m, distance_m):
    fx = np.fft.fftfreq(n, d=dx)
    fy = np.fft.fftfreq(n, d=dx)
    FX, FY = np.meshgrid(fx, fy)
    radicand = 1.0 - (wavelength_m * FX) ** 2 - (wavelength_m * FY) ** 2
    propagating = radicand >= 0
    H = np.zeros((n, n), dtype=np.complex128)
    H[propagating] = np.exp(
        1j * (2.0 * np.pi / wavelength_m) * distance_m
        * np.sqrt(radicand[propagating])
    )
    return H


def propagate(field, H):
    return np.fft.ifft2(np.fft.fft2(field) * H)


def optimise_frame(target_amp, H, iterations, initial_phase):
    # Idealised uniform illumination and phase-only modulation.
    phase = initial_phase.copy()
    source_amp = np.ones_like(target_amp, dtype=np.float64)
    for _ in range(iterations):
        field_at_target = propagate(source_amp * np.exp(1j * phase), H)
        constrained = target_amp * np.exp(1j * np.angle(field_at_target))
        back = propagate(constrained, np.conj(H))
        phase = np.angle(back)
    final = propagate(source_amp * np.exp(1j * phase), H)
    intensity = np.abs(final) ** 2
    intensity /= max(float(intensity.max()), 1e-12)
    desired = target_amp ** 2
    desired /= max(float(desired.max()), 1e-12)
    mse = float(np.mean((intensity - desired) ** 2))
    return phase, intensity, mse


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("video", help="Input video file")
    p.add_argument("--size", type=int, default=128, help="Square simulation grid (64–512)")
    p.add_argument("--iterations", type=int, default=35)
    p.add_argument("--distance-m", type=float, default=2.0)
    p.add_argument("--screen-width-mm", type=float, default=70.0)
    p.add_argument("--wavelength-nm", type=float, default=550.0)
    p.add_argument("--max-frames", type=int, default=60, help="Maximum sampled frames")
    p.add_argument("--out", default="video-reconstruction-results")
    args = p.parse_args()

    if not 64 <= args.size <= 512:
        p.error("--size must be between 64 and 512")
    if args.iterations < 1 or args.max_frames < 2:
        p.error("--iterations must be positive and --max-frames at least 2")
    if args.distance_m <= 0 or args.screen_width_mm <= 0 or args.wavelength_nm <= 0:
        p.error("distance, screen width and wavelength must be positive")

    cap = cv2.VideoCapture(args.video)
    if not cap.isOpened():
        raise SystemExit("Could not open input video. Check the path and video codec.")
    source_fps = float(cap.get(cv2.CAP_PROP_FPS) or 0.0)
    source_count = int(cap.get(cv2.CAP_PROP_FRAME_COUNT) or 0)
    if source_count < 1:
        cap.release()
        raise SystemExit("Video frame count is unavailable for this file.")

    stride = max(1, math.ceil(source_count / args.max_frames))
    out = Path(args.out)
    phase_dir, recon_dir = out / "phase_frames", out / "simulated_frames"
    phase_dir.mkdir(parents=True, exist_ok=True)
    recon_dir.mkdir(parents=True, exist_ok=True)

    dx = (args.screen_width_mm / 1000.0) / args.size
    wavelength = args.wavelength_nm * 1e-9
    H = transfer_function(args.size, dx, wavelength, args.distance_m)
    previous_phase = np.zeros((args.size, args.size), dtype=np.float64)
    rows = []
    sampled_index = 0
    source_index = 0
    start = time.perf_counter()

    while True:
        ok, frame = cap.read()
        if not ok:
            break
        if source_index % stride == 0 and sampled_index < args.max_frames:
            gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
            gray = cv2.resize(gray, (args.size, args.size), interpolation=cv2.INTER_AREA)
            target = gray.astype(np.float64) / 255.0
            # Amplitude constraint is sqrt of normalised target intensity.
            target_amp = np.sqrt(target)
            phase, reconstruction, mse = optimise_frame(
                target_amp, H, args.iterations, previous_phase
            )
            # Warm-start next frame from the preceding frame's phase.
            previous_phase = phase
            phase_u8 = np.uint8(np.mod(phase, 2 * np.pi) * (255.0 / (2 * np.pi)))
            recon_u8 = np.uint8(np.clip(reconstruction * 255.0, 0, 255))
            name = f"frame_{sampled_index:04d}.png"
            Image.fromarray(phase_u8, mode="L").save(phase_dir / name)
            Image.fromarray(recon_u8, mode="L").save(recon_dir / name)
            rows.append({
                "output_frame": sampled_index,
                "source_frame": source_index,
                "source_time_seconds": source_index / source_fps if source_fps > 0 else None,
                "normalised_intensity_mse": mse,
            })
            sampled_index += 1
        source_index += 1
        if sampled_index >= args.max_frames:
            break

    cap.release()
    elapsed = time.perf_counter() - start
    if not rows:
        raise SystemExit("No frames were sampled from the input video.")

    report = {
        "stage": 14,
        "experiment": "frame-by-frame finite-distance phase reconstruction",
        "input_video": str(Path(args.video).name),
        "source_fps": source_fps,
        "source_frame_count_reported": source_count,
        "source_frames_read": source_index,
        "sampled_frames": len(rows),
        "sampling_stride": stride,
        "simulation_grid": [args.size, args.size],
        "iterations_per_frame": args.iterations,
        "distance_m": args.distance_m,
        "computational_field_width_mm": args.screen_width_mm,
        "sample_pitch_m": dx,
        "wavelength_nm": args.wavelength_nm,
        "elapsed_processing_seconds": elapsed,
        "processing_frames_per_second": len(rows) / max(elapsed, 1e-12),
        "mean_normalised_intensity_mse": float(np.mean([r["normalised_intensity_mse"] for r in rows])),
        "frames": rows,
        "limitations": [
            "Ideal phase-only modulator and uniform coherent illumination are assumed.",
            "The Galaxy A06 PLS LCD cannot display these phase values as optical phase.",
            "This is a numerical sequence, not real-time playback or a physical wall projection.",
            "Normalised intensity is not absolute brightness, contrast, or wall visibility.",
            "The same sampled field of view is used at both planes; no magnification is claimed.",
            "Temporal warm-start is a numerical convenience, not proof of flicker-free hardware video."
        ],
        "next_physical_validation": "Build or access a calibrated phase modulator setup; measure a static target first, then record wall-video contrast, brightness, frame rate and flicker."
    }
    (out / "video_reconstruction_report.json").write_text(
        json.dumps(report, indent=2), encoding="utf-8"
    )
    print(json.dumps({k: report[k] for k in (
        "sampled_frames", "sampling_stride", "elapsed_processing_seconds",
        "processing_frames_per_second", "mean_normalised_intensity_mse"
    )}, indent=2))
    print(f"Results: {out.resolve()}")


if __name__ == "__main__":
    main()
