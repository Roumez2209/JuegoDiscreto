"""Empaqueta el arte aprobado en páginas TextureAtlas. Requiere Pillow."""
import json
from statistics import median
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/s2-04/atlas-source"
MASTERS = SOURCE / "maestros"
OUTPUT = ROOT / "assets/casino/characters/atlas"
NEAREST = Image.Resampling.NEAREST
PADDING = 2


def extract(image, box):
    crop = image.crop(box)
    alpha = crop.getchannel("A").point(lambda a: 0 if a < 64 else 255)
    bounds = alpha.getbbox()
    if bounds is None:
        raise ValueError(f"Celda vacía: {box}")
    # El alfa binario conserva el borde de píxel en el escalado Nearest.
    crop.putalpha(alpha)
    return crop.crop(bounds)


def fit(sprite, cell_size, scale, anchor):
    width, height = cell_size
    sw = max(1, round(sprite.width * scale))
    sh = max(1, round(sprite.height * scale))
    sprite = sprite.resize((sw, sh), NEAREST)
    x = (width - sw) // 2
    y = height - sh - 3 if anchor == "base" else (height - sh) // 2
    assert x >= 0 and y >= 0
    return sprite, (x, y)


def grid_boxes(image, columns, rows):
    return [
        (round(column * image.width / columns), round(row * image.height / rows),
         round((column + 1) * image.width / columns), round((row + 1) * image.height / rows))
        for row in range(rows) for column in range(columns)
    ]


def write_page(sheet, cells, atlas):
    name = sheet["name"]
    name_png = f"{name}.png"
    columns = min(sheet["columns"], len(cells))
    rows = (len(cells) + columns - 1) // columns
    width, height = sheet["cell"]
    pitch_x = width + 2 * PADDING
    pitch_y = height + 2 * PADDING
    page = Image.new("RGBA", (columns * pitch_x, rows * pitch_y))
    atlas.extend([
        name_png, f"size: {page.width}, {page.height}", "format: RGBA8888",
        "filter: Nearest, Nearest", "repeat: none",
    ])

    for n, (sprite, region) in enumerate(cells):
        group = region.get("scale_group", name)
        scale = sheet["scales"][group]
        fitted, (dx, dy) = fit(sprite, (width, height), scale, sheet["anchor"])
        x = n % columns * pitch_x + PADDING
        y = n // columns * pitch_y + PADDING
        page.paste(fitted, (x + dx, y + dy))
        atlas.extend([
            region["name"], "  rotate: false", f"  xy: {x}, {y}", f"  size: {width}, {height}",
            f"  orig: {width}, {height}", "  offset: 0, 0", f"  index: {region.get('index', -1)}",
        ])

    page.save(OUTPUT / name_png, optimize=True)
    atlas.append("")


def main():
    sheets = json.loads((SOURCE / "fuentes.json").read_text())
    OUTPUT.mkdir(parents=True, exist_ok=True)
    prepared = []
    keys = set()
    for sheet in sheets:
        name = sheet["name"]
        with Image.open(MASTERS / f"{sheet.get('source', name)}.png") as source:
            image = source.convert("RGBA")
        if sheet.get("erase"):
            alpha = image.getchannel("A")
            draw = ImageDraw.Draw(alpha)
            for polygon in sheet["erase"]:
                draw.polygon([tuple(point) for point in polygon], fill=0)
            image.putalpha(alpha)
        low, high = image.getchannel("A").getextrema()
        if low != 0 or high < 250:
            raise ValueError(f"Alfa inesperado: {name}")
        boxes = sheet.get("boxes") or grid_boxes(image, sheet["columns"], sheet["rows"])
        cells = []
        scales = {}
        for n, region in enumerate(sheet["regions"]):
            key = (region["name"], region.get("index", -1))
            if key in keys:
                raise ValueError(f"Región duplicada: {key}")
            keys.add(key)
            if "source" in region:
                with Image.open(MASTERS / f"{region['source']}.png") as source:
                    crop = extract(source.convert("RGBA"), region["box"])
            else:
                crop = extract(image, boxes[region.get("slot", n)])
            group = region.get("scale_group", name)
            width, height = sheet["cell"]
            scale = min((width - 8) / crop.width, (height - 8) / crop.height, 1)
            scales[group] = min(scales.get(group, 1), scale)
            cells.append((crop, region))
        if sheet["anchor"] == "base" and name.startswith(("sexpeda-", "humo-")):
            sample = [crop.height for crop, _ in cells[:4]]
            target = (sheet["cell"][1] - 6) * .87
            for group in scales:
                scales[group] = min(scales[group], target / median(sample))
        sheet["scales"] = scales
        prepared.append((sheet, cells))
    atlas = []
    for sheet, cells in prepared:
        write_page(sheet, cells, atlas)
    (OUTPUT / "personajes.atlas").write_text("\n".join(atlas) + "\n")
    print(f"{len(keys)} regiones en {len(prepared)} páginas")


if __name__ == "__main__":
    main()
