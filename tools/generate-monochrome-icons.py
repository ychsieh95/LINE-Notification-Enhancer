#!/usr/bin/env python3
"""Build black/white launcher presets from the established green icon artwork.

White presets use dark lettering to retain contrast. Requires Pillow.
"""
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parent.parent / 'app/src/main/res/mipmap-nodpi'
for layout in (1, 2, 6):
    source = Image.open(root / f'app_icon_{layout}_green.png').convert('RGBA')
    for name, target in (('black', (0, 0, 0)), ('white', (255, 255, 255))):
        pixels = []
        for red, green, blue, alpha in source.get_flattened_data():
            amount = min(1, max(0, (green - red) / 122))
            if name == 'white':
                # White base with charcoal artwork instead of white-on-white.
                value = round(32 + amount * 223)
                pixels.append((value, value, value, alpha))
            else:
                channels = (red, green, blue)
                base = (75, 197, 99)
                pixels.append(tuple(max(0, min(255, round(channel + amount * (end - start))))
                                    for channel, start, end in zip(channels, base, target)) + (alpha,))
        output = Image.new('RGBA', source.size)
        output.putdata(pixels)
        output.save(root / f'app_icon_{layout}_{name}.png', optimize=True)

# Notification small icons are white artwork with alpha, with no opaque color base.
for layout in (1, 2, 6):
    source = Image.open(root / f'app_icon_{layout}_green.png').convert('RGBA')
    mask = Image.new('RGBA', source.size)
    pixels = []
    for red, green, blue, alpha in source.get_flattened_data():
        green_amount = min(1, max(0, (green - red) / 122))
        pixels.append((255, 255, 255, round(alpha * (1 - green_amount))))
    mask.putdata(pixels)
    # Crop faint background compression noise before fitting the artwork into the status bar.
    bounds = mask.getchannel('A').point(lambda value: 255 if value > 32 else 0).getbbox()
    artwork = mask.crop(bounds)
    for density, size in (('mdpi', 24), ('hdpi', 36), ('xhdpi', 48), ('xxhdpi', 72), ('xxxhdpi', 96)):
        icon = Image.new('RGBA', (size, size))
        foreground = artwork.copy()
        foreground.thumbnail((size, size), Image.Resampling.LANCZOS)
        icon.paste(foreground, ((size - foreground.width) // 2, (size - foreground.height) // 2))
        output = root.parent / f'drawable-{density}'
        output.mkdir(exist_ok=True)
        icon.save(output / f'ic_notification_{layout}.png', optimize=True)
