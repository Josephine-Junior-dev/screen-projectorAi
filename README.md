# Screen Projector AI

A clean rebuild focused on one integrated product: an adaptive environmental-light imaging and optical-control workspace.

## What works now
- Load local images and videos; adjust brightness, contrast and colour.
- Full-screen media display.
- Use the device camera (HTTPS permission required) to capture and analyse a frame locally.
- Estimate scene brightness and pixel variation from the camera frame.
- Generate preparation guidance from the scan, target surface and room-light selection.
- Export a JSON engineering/scan report.
- Installable progressive web app with a basic offline shell.

## Honest capability boundary
This software does not make a phone LCD project a focused image onto a wall. The proposed physical architecture still needs a light collector, a spatial image modulator and projection optics. Ambient light can be collected and redirected but cannot be amplified by software. Camera pixel values are relative measurements, not calibrated lux. No physical projection performance is claimed.

## Run
Open the GitHub Pages site over HTTPS. Camera access requires browser permission. For local development, serve this directory using any static HTTP server.

## Deployment
The existing GitHub Pages workflow is retained at `.github/workflows/pages.yml`. Legacy Android builds, browser extension, optical simulations and stage pages were removed as part of the clean replacement.
