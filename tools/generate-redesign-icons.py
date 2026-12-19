#!/usr/bin/env python3
"""Render the Stack, Bell inbox, and Organizer launcher icons from tools/app-icon-redesign/.

Writes app_icon_7/8/9 in the eight launcher colors to mipmap-nodpi, using the corner
transparency of app_icon_1_green.png, and ic_notification_7/8/9 status-bar icons in five
densities. Requires Pillow and ImageMagick (`magick`).
"""
from pathlib import Path
import io
import subprocess
from PIL import Image

REPO = Path(__file__).resolve().parent.parent
SOURCES = REPO / 'tools/app-icon-redesign'
RES = REPO / 'app/src/main/res'
DESIGNS = {7: 'stack', 8: 'bell-inbox', 9: 'organizer'}
# bg, paper, ink, accent, alt
PALETTES = {
    'green':  ('#19745A', '#FFF8ED', '#17213C', '#F3C746', '#D95D39'),
    'blue':   ('#3155C6', '#FFFFFF', '#18213A', '#F3C746', '#D95D39'),
    'yellow': ('#F3C746', '#17213C', '#17213C', '#FFFFFF', '#D95D39'),
    'orange': ('#D95D39', '#FFF8ED', '#18213A', '#F3C746', '#3155C6'),
    'brown':  ('#765341', '#FFF8ED', '#201A18', '#F3C746', '#D95D39'),
    'gray':   ('#66727F', '#FFFFFF', '#17213C', '#F3C746', '#D95D39'),
    'black':  ('#171A1F', '#FFFFFF', '#171A1F', '#F3C746', '#D95D39'),
    'white':  ('#F4F1E8', '#17213C', '#17213C', '#D89B00', '#C4472D'),
}
DENSITIES = (('mdpi', 24), ('hdpi', 36), ('xhdpi', 48), ('xxhdpi', 72), ('xxxhdpi', 96))


def render(name, tokens):
    svg = (SOURCES / f'{name}.svg').read_text()
    for key, value in tokens.items():
        svg = svg.replace('{' + key + '}', value)
    png = subprocess.run(['magick', '-background', 'none', 'svg:-', '-resize', '512x512!', 'png32:-'],
                         input=svg.encode(), capture_output=True, check=True).stdout
    return Image.open(io.BytesIO(png)).convert('RGBA')


def main():
    corners = Image.open(RES / 'mipmap-nodpi/app_icon_1_green.png').convert('RGBA').getchannel('A')
    for number, name in DESIGNS.items():
        for color, (bg, paper, ink, accent, alt) in PALETTES.items():
            plus = '#FFFFFF' if color != 'white' else '#F4F1E8'
            icon = render(name, dict(bg=bg, paper=paper, ink=ink, accent=accent, alt=alt, bgink=bg, plus=plus))
            icon.putalpha(corners)
            icon.save(RES / f'mipmap-nodpi/app_icon_{number}_{color}.png', optimize=True)

        # Status-bar icons: white artwork on transparency; ink, accents and background-colored
        # details become cut-outs so the stacked shapes stay readable at 24 dp.
        mono = render(name, dict(bg='none', paper='#FFFFFF', ink='#000000', accent='#000000',
                                 alt='#FFFFFF', bgink='#000000', plus='#000000'))
        pixels = [(255, 255, 255, 255 if alpha * (red / 255) > 96 else 0)
                  for red, _, _, alpha in mono.get_flattened_data()]
        mask = Image.new('RGBA', mono.size)
        mask.putdata(pixels)
        artwork = mask.crop(mask.getchannel('A').getbbox())
        for density, size in DENSITIES:
            out = Image.new('RGBA', (size, size))
            fitted = artwork.copy()
            live = size * 20 // 24  # Material status-bar icons keep a 2 dp margin.
            fitted.thumbnail((live, live), Image.Resampling.LANCZOS)
            out.paste(fitted, ((size - fitted.width) // 2, (size - fitted.height) // 2))
            out.save(RES / f'drawable-{density}/ic_notification_{number}.png', optimize=True)


if __name__ == '__main__':
    main()
