#!/usr/bin/env python3
"""Puts the README's screenshot strips together from docs/screenshots.

    python3 watch/tools/readme_images.py

Run tools/screenshots.sh first. Writes docs/screenshots/overview.png (every shape of Pebble),
round2-states.png and time-states.png: the screenshots at twice their size on a light grey
background, centred in a row. Needs Pillow.
"""
import os

from PIL import Image

SHOTS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'docs', 'screenshots')
BACKGROUND = (245, 245, 245)
GAP = 32
SCALE = 2

STRIPS = {
    # Pebble Time, Time Round, Pebble (black and white), Time 2, Round 2: heating.
    'overview.png': ['basalt-1', 'chalk-1', 'aplite-1', 'emery-1', 'gabbro-1'],
    # Round 2: heating, perfect, on the coaster, mug out of reach, the menu.
    'round2-states.png': ['gabbro-1', 'gabbro-2', 'gabbro-3', 'gabbro-4', 'gabbro-menu'],
    # Pebble Time: perfect, charging, no mug yet, the menu and its alerts.
    'time-states.png': ['basalt-2', 'basalt-3', 'basalt-5', 'basalt-menu', 'basalt-menu-alerts'],
}


def strip(names):
    shots = []
    for name in names:
        shot = Image.open(os.path.join(SHOTS, name + '.png')).convert('RGB')
        shots.append(shot.resize((shot.width * SCALE, shot.height * SCALE), Image.NEAREST))
    height = max(s.height for s in shots) + GAP * 2
    width = sum(s.width for s in shots) + GAP * (len(shots) + 1)
    out = Image.new('RGB', (width, height), BACKGROUND)
    x = GAP
    for shot in shots:
        out.paste(shot, (x, (height - shot.height) // 2))
        x += shot.width + GAP
    return out


def main():
    for filename, names in STRIPS.items():
        strip(names).save(os.path.join(SHOTS, filename))
        print('Wrote docs/screenshots/' + filename)


if __name__ == '__main__':
    main()
