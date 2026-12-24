# Screen Projector AI — Optical Lens Lab (Chrome Extension)

A Manifest V3 Chrome extension prototype for offline image preparation and optical design calculations.

## Included
- Local image preview and brightness/contrast preparation with PNG export.
- Local video preview.
- Ideal thin-lens geometry calculator (image distance, magnification, orientation).
- Theoretical Fresnel zone-plate SVG generator.

## Install in desktop Chrome
1. Download the repository ZIP from GitHub and extract it.
2. Open `chrome://extensions` in desktop Chrome.
3. Enable **Developer mode**.
4. Choose **Load unpacked**.
5. Select the extracted `chrome-extension` folder.

## Important limitations
- This extension is designed for desktop Chrome. Standard Chrome on Android does not support installing ordinary desktop extensions.
- It is a design/calculation tool, not a projector driver.
- A normal LCD cannot focus its emitted light onto a wall through software alone. A real projection system needs suitable physical optics and sufficient illumination.
- Fresnel zone-plate output is a theoretical diffractive pattern. Fabrication, material, wavelength bandwidth, alignment and measured optical efficiency must be considered before any physical use.
- Thin-lens calculations assume an ideal paraxial thin lens and do not represent a finished optical design.
