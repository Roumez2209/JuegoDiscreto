"""Extrae la ficha roja del emblema y prepara los iconos de escritorio."""
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw

brand = Path(__file__).resolve().parents[1] / "assets/casino/brand"
with Image.open(brand / "emblema.png") as emblem:
    chip = emblem.crop((624, 6, 964, 346)).convert("RGBA")

# El contorno separa la ficha de las aristas que la conectan con los palos.
mask = Image.new("L", chip.size)
ImageDraw.Draw(mask).ellipse((0, 0, chip.width - 1, chip.height - 1), fill=255)
chip.putalpha(ImageChops.multiply(chip.getchannel("A"), mask))
chip = chip.resize((476, 476), Image.Resampling.LANCZOS)
icon = Image.new("RGBA", (512, 512))
icon.alpha_composite(chip, (18, 18))

sizes = (16, 32, 48, 64, 128, 256, 512)
variants = [icon.resize((size, size), Image.Resampling.LANCZOS) for size in sizes]
for size, variant in zip(sizes, variants):
    variant.save(brand / f"icon-{size}.png", optimize=True)
variants[-2].save(brand / "graph-syndicate.ico", sizes=[(n, n) for n in sizes[:-1]],
                  append_images=variants[:-2])
icon.save(brand / "graph-syndicate.icns")
