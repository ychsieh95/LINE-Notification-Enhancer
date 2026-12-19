#!/usr/bin/env python3
"""Export badge-variant launcher colors and notification masks. Requires Pillow.

Run from any directory after updating tools/badge-icon-sources/*.png.
Only layouts 3, 4, and 5 are written; existing and retired layouts remain untouched.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / 'app/src/main/res'
COLORS = {
    'green': (75, 197, 99), 'blue': (1, 61, 192), 'yellow': (255, 221, 0),
    'orange': (255, 138, 0), 'brown': (201, 164, 82), 'gray': (96, 96, 96),
    'black': (0, 0, 0), 'white': (255, 255, 255),
}


def main():
    # Retain the established launcher dimensions and rounded-corner transparency.
    reference = Image.open(RES / 'mipmap-nodpi/app_icon_1_green.png').convert('RGBA')
    alpha = reference.getchannel('A')
    for layout in (3, 4, 5):
        source = Image.open(ROOT / f'tools/badge-icon-sources/{layout}.png').convert('RGB')
        source = source.resize(reference.size, Image.Resampling.LANCZOS)
        red, green, _ = source.getpixel((source.width // 2, 32))
        chroma = max(1, green - red)
        # Normalize the generated artwork to the app's exact flat palette.
        background = []
        for red, green, blue in source.get_flattened_data():
            amount = max(0, min(1, (green - red) / chroma))
            if amount < .02:
                amount = 0
            elif amount > .98:
                amount = 1
            background.append(amount)
        for name, target in COLORS.items():
            foreground = (32, 32, 32) if name == 'white' else (255, 255, 255)
            image = Image.new('RGBA', reference.size)
            image.putdata([
                tuple(round(start + amount * (end - start)) for start, end in zip(foreground, target)) + (opacity,)
                for amount, opacity in zip(background, alpha.get_flattened_data())
            ])
            image.save(RES / f'mipmap-nodpi/app_icon_{layout}_{name}.png', optimize=True)

        mask = Image.new('RGBA', reference.size)
        mask.putdata([(255, 255, 255, round(opacity * (1 - amount)))
                      for amount, opacity in zip(background, alpha.get_flattened_data())])
        bounds = mask.getchannel('A').point(lambda value: 255 if value > 32 else 0).getbbox()
        artwork = mask.crop(bounds)
        for density, size in (('mdpi', 24), ('hdpi', 36), ('xhdpi', 48), ('xxhdpi', 72), ('xxxhdpi', 96)):
            icon = Image.new('RGBA', (size, size))
            foreground = artwork.copy()
            foreground.thumbnail((size, size), Image.Resampling.LANCZOS)
            icon.paste(foreground, ((size - foreground.width) // 2, (size - foreground.height) // 2))
            icon.save(RES / f'drawable-{density}/ic_notification_{layout}.png', optimize=True)


if __name__ == '__main__':
    main()
