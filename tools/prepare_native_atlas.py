"""Pack native-resolution sprites with measured alpha bounds and extruded gutters."""
import argparse
import csv
import json
from pathlib import Path

from PIL import Image

GUTTER = 4
INSET = 8


def crop_sprite(image, box):
    cell = image.crop(box)
    alpha = cell.getchannel("A")
    bounds = alpha.point(lambda value: 255 if value >= 48 else 0).getbbox()
    if bounds is None:
        raise ValueError(f"Empty sprite cell: {box}")
    return cell.crop(bounds)


def extrude(page, frame, x, y):
    w, h = frame.size
    page.paste(frame, (x, y))
    page.paste(frame.crop((0, 0, 1, h)).resize((GUTTER, h)), (x - GUTTER, y))
    page.paste(frame.crop((w - 1, 0, w, h)).resize((GUTTER, h)), (x + w, y))
    row_width = w + 2 * GUTTER
    for sample_y, target_y in ((y, y - GUTTER), (y + h - 1, y + h)):
        row = page.crop((x - GUTTER, sample_y, x + w + GUTTER, sample_y + 1))
        page.paste(row.resize((row_width, GUTTER)), (x - GUTTER, target_y))


def pack(directory, atlas_dir, report):
    manifest = json.loads((directory / "nativo.json").read_text())
    atlas_dir.mkdir(parents=True, exist_ok=True)
    entries = []
    measurements = []
    seen = set()
    for sheet in manifest:
        file = directory / "maestros" / (sheet["source"] + ".png")
        with Image.open(file) as source:
            image = source.convert("RGBA")
        if sheet.get("background"):
            frame = image
            page_specs = [(sheet["id"], -1, frame.size, frame)]
            page_filter = "MipMapLinearLinear, Linear"
            pitch_x, pitch_y = frame.width + 2 * GUTTER, frame.height + 2 * GUTTER
        else:
            cols, rows = sheet["grid"]
            if len(sheet["regions"]) != cols * rows:
                raise ValueError(f"Grid mismatch: {file.name}")
            frames = []
            for index, key in enumerate(sheet["regions"]):
                col, row = index % cols, index // cols
                box = sheet["boxes"][index] if "boxes" in sheet else (
                    round(col * image.width / cols), round(row * image.height / rows),
                    round((col + 1) * image.width / cols), round((row + 1) * image.height / rows),
                )
                sprite = crop_sprite(image, box)
                name, _, order = key.partition(":")
                frames.append((name, int(order) if order else -1, sprite))
            w, h = sheet["cell"]
            pitch_x, pitch_y = w + 2 * GUTTER, h + 2 * GUTTER
            scale = min(1.0, *(min((w - 2 * INSET) / sprite.width, (h - 2 * INSET) / sprite.height)
                               for _, _, sprite in frames))
            page_specs = []
            for name, order, sprite in frames:
                visible_w, visible_h = round(sprite.width * scale), round(sprite.height * scale)
                frame = Image.new("RGBA", (w, h))
                cropped = sprite.resize((visible_w, visible_h), Image.Resampling.NEAREST)
                y = (h - visible_h) // 2 if sheet.get("center") else h - visible_h - INSET
                frame.paste(cropped, ((w - visible_w) // 2, y))
                page_specs.append((name, order, sprite.size, frame))
            page_filter = "Nearest, Nearest"
        # At most two cells across, with one page per sheet, to bound texture sizes.
        across = min(2, len(page_specs))
        down = (len(page_specs) + across - 1) // across
        page = Image.new("RGBA", (across * pitch_x, down * pitch_y))
        if max(page.size) > 4096:
            raise ValueError(f"Page exceeds 4096 px: {file.name}")
        suffix = sheet.get("page", sheet["source"])
        page_name = f"nativo-{suffix}.png"
        entries.extend([page_name, f"size: {page.width}, {page.height}", "format: RGBA8888",
                        f"filter: {page_filter}", "repeat: none"])
        for index, (name, order, visible, frame) in enumerate(page_specs):
            key = (name, order)
            if key in seen:
                raise ValueError(f"Repeated region: {key}")
            seen.add(key)
            x = index % across * pitch_x + GUTTER
            y = index // across * pitch_y + GUTTER
            extrude(page, frame, x, y)
            entries.extend([name, "  rotate: false", f"  xy: {x}, {y}",
                            f"  size: {frame.width}, {frame.height}", f"  orig: {frame.width}, {frame.height}",
                            "  offset: 0, 0", f"  index: {order}"])
            bounds = frame.getchannel("A").getbbox()
            measurements.append((name, order, file.name, *image.size, *visible,
                                 bounds[2] - bounds[0], bounds[3] - bounds[1], *frame.size))
        page.save(atlas_dir / page_name)
        entries.append("")
    (atlas_dir / "nativo.atlas").write_text("\n".join(entries) + "\n")
    report.parent.mkdir(parents=True, exist_ok=True)
    with report.open("w", newline="") as file:
        writer = csv.writer(file)
        writer.writerow(("region", "frame", "master", "master_w", "master_h", "source_alpha_w",
                         "source_alpha_h", "atlas_alpha_w", "atlas_alpha_h", "cell_w", "cell_h"))
        writer.writerows(measurements)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    root = Path(__file__).resolve().parents[1]
    parser.add_argument("--source", type=Path, default=root / "docs/s2-04/atlas-source")
    parser.add_argument("--output", type=Path, default=root / "assets/casino/characters/atlas")
    parser.add_argument("--report", type=Path, default=root / "build/s2-04/dimensiones-nativas.csv")
    args = parser.parse_args()
    pack(args.source, args.output, args.report)
