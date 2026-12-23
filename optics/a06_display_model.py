#!/usr/bin/env python3
"""
Screen Projector AI — Stage 12: Samsung Galaxy A06 display geometry model.

Uses Samsung's published 6.7-inch (171.3 mm full-rectangle diagonal),
720 x 1600 PLS LCD specification to estimate the rectangular active area.
The estimate excludes rounded-corner losses and is NOT a measurement of
brightness, spectrum, angular emission, coherence, or optical phase.

The user can override diagonal and resolution for another panel variant.
"""
from __future__ import annotations
import argparse
import json
import math
from pathlib import Path


def main() -> None:
    p = argparse.ArgumentParser(description="Estimate Galaxy A06 display geometry and pixel pitch.")
    p.add_argument("--diagonal-mm", type=float, default=171.3,
                   help="Published full-rectangle display diagonal in mm.")
    p.add_argument("--horizontal-pixels", type=int, default=720)
    p.add_argument("--vertical-pixels", type=int, default=1600)
    p.add_argument("--measured-width-mm", type=float, default=None,
                   help="Optional measured active display width; overrides estimated width.")
    p.add_argument("--measured-height-mm", type=float, default=None,
                   help="Optional measured active display height; overrides estimated height.")
    p.add_argument("--out", type=Path, default=Path("a06-display-model.json"))
    a = p.parse_args()

    if a.diagonal_mm <= 0 or a.horizontal_pixels < 1 or a.vertical_pixels < 1:
        p.error("Diagonal and pixel counts must be positive.")
    ratio_norm = math.hypot(a.horizontal_pixels, a.vertical_pixels)
    estimated_width = a.diagonal_mm * a.horizontal_pixels / ratio_norm
    estimated_height = a.diagonal_mm * a.vertical_pixels / ratio_norm
    width = a.measured_width_mm if a.measured_width_mm is not None else estimated_width
    height = a.measured_height_mm if a.measured_height_mm is not None else estimated_height
    if width <= 0 or height <= 0:
        p.error("Measured dimensions must be positive.")

    pitch_x_um = width * 1000.0 / a.horizontal_pixels
    pitch_y_um = height * 1000.0 / a.vertical_pixels
    ppi = math.hypot(a.horizontal_pixels, a.vertical_pixels) / (a.diagonal_mm / 25.4)

    report = {
        "device_model": "Samsung Galaxy A06 (published base display specification)",
        "panel_technology": "PLS LCD",
        "published_specification": {
            "diagonal_full_rectangle_mm": a.diagonal_mm,
            "resolution_pixels": [a.horizontal_pixels, a.vertical_pixels],
            "source": "Samsung product specification"
        },
        "geometry": {
            "estimated_full_rectangle_width_mm": estimated_width,
            "estimated_full_rectangle_height_mm": estimated_height,
            "width_used_mm": width,
            "height_used_mm": height,
            "width_was_measured": a.measured_width_mm is not None,
            "height_was_measured": a.measured_height_mm is not None,
            "estimated_pixel_density_ppi": ppi,
            "horizontal_pixel_pitch_um": pitch_x_um,
            "vertical_pixel_pitch_um": pitch_y_um
        },
        "optical_properties": {
            "luminance_nits": None,
            "spectral_power_distribution": None,
            "angular_emission_profile": None,
            "temporal_modulation_or_refresh_measurement": None,
            "spatial_coherence_measurement": None,
            "per_pixel_phase_control": False,
            "notes": [
                "Samsung publishes panel technology, diagonal and resolution, not the optical measurements needed for a projector model.",
                "PLS LCD is an intensity-modulating display; it is not a phase-only holographic spatial light modulator.",
                "No brightness, colour spectrum, angular distribution or coherence values have been invented."
            ]
        },
        "model_limits": [
            "Full-rectangle dimensions are geometric estimates; rounded corners and actual illuminated aperture reduce usable area.",
            "The diagonal may describe the full rectangle rather than the visible rounded-corner area.",
            "Pixel pitch is estimated from published geometry and should be replaced by direct measurement.",
            "This report does not establish that the phone can project an image onto a wall."
        ]
    }
    a.out.parent.mkdir(parents=True, exist_ok=True)
    a.out.write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
