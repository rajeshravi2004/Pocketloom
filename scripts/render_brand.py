"""Render original geometric Pocketloom artwork at store asset sizes (requires Pillow)."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
INK, MINT, PAPER = '#101C25', '#A2E8CC', '#F7F8F3'

def logo(size):
    scale = size * 4 / 108
    im = Image.new('RGB', (size * 4, size * 4), INK)
    draw = ImageDraw.Draw(im)
    def poly(points, fill): draw.polygon([(round(x * scale), round(y * scale)) for x, y in points], fill=fill)
    poly([(54,20),(88,54),(54,88),(20,54)], MINT)
    poly([(47,33),(56,33),(56,52),(75,52),(75,61),(56,61),(56,75),(47,75),(47,61),(33,61),(33,52),(47,52)], INK)
    poly([(61,32),(67,32),(67,41),(76,41),(76,47),(61,47)], 'white')
    return im.resize((size,size), Image.Resampling.LANCZOS)

def font(size, serif=False):
    choices = [Path('C:/Windows/Fonts/georgia.ttf') if serif else Path('C:/Windows/Fonts/segoeui.ttf'), Path('/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf') if serif else Path('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf')]
    for path in choices:
        if path.exists(): return ImageFont.truetype(str(path), size)
    return ImageFont.load_default(size=size)

(ROOT / 'store').mkdir(exist_ok=True)
logo(512).save(ROOT / 'store/icon-512.png')
im = Image.new('RGB', (2048,1000), INK)
d = ImageDraw.Draw(im)
d.text((120,120), 'POCKETLOOM', font=font(34), fill=MINT, stroke_width=0)
d.text((120,240), 'A little help.', font=font(112,True), fill=PAPER)
d.text((120,385), 'All on your phone.', font=font(112,True), fill=PAPER)
d.text((124,610), 'SCAN  ·  UNDERSTAND  ·  CREATE', font=font(30), fill=MINT)
d.text((124,760), 'Private AI tools for everyday things.', font=font(36), fill='#B7C6C0')
im.paste(logo(540), (1390,225))
im.resize((1024,500), Image.Resampling.LANCZOS).save(ROOT / 'store/feature-graphic-1024x500.png')
print('Rendered icon-512.png and feature-graphic-1024x500.png')
