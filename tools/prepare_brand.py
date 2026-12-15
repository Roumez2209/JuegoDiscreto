"""Prepara las variantes PNG y los iconos nativos a partir de una ficha con alfa."""
import re
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageOps

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "assets/casino/brand"
OUT.mkdir(parents=True, exist_ok=True)
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"
MASK = (255, 233, 179)
GOLD = (245, 185, 85)
BASE = (19, 50, 43)

# Las mismas posiciones normalizadas que se recorren en BrandSplashScreen.
NODES = ((.50, .22), (.50, .39), (.265, .49), (.735, .49), (.50, .76), (.50, .59))
graph = (ROOT / "domain/src/main/java/com/graphsyndicate/domain/map/Graph.java").read_text()
matrix = re.search(r"int\[\]\[\] graphMap = \{(.*?)\};", graph, re.S).group(1)
weights = [tuple(map(int, re.findall(r"-?\d+", row))) for row in re.findall(r"\{([^}]+)\}", matrix)]
edges = [(a, b) for a in range(len(weights)) for b in range(a + 1, len(weights))
         if weights[a][b] >= 0 or weights[b][a] >= 0]


def write(label, image, name):
    image.save(OUT / name, optimize=True)
    with Image.open(OUT / name) as opened:
        opened.verify()
    print(label, image.size)


def centered(source, width, height):
    image = Image.new("RGBA", (width, height))
    image.alpha_composite(source, ((width - source.width) // 2, (height - source.height) // 2))
    return image


def trim(image):
    bounds = image.getchannel("A").point(lambda v: 255 if v > 30 else 0).getbbox()
    return image.crop(bounds)


def token_network(canvas):
    draw = ImageDraw.Draw(canvas)
    w = canvas.width
    nodes = [(round(x * w), round(y * w)) for x, y in NODES]
    # Las aristas comparten el bisel y la luz superior del aro de la ficha.
    for offset, width, color in ((4, 31, (8, 22, 19)), (0, 23, (115, 63, 29)),
                                 (0, 16, (220, 154, 67)), (-4, 6, (255, 220, 143))):
        for a, b in edges:
            draw.line(tuple((nodes[i][0], nodes[i][1] + offset) for i in (a, b)),
                      fill=color, width=width)
    for x, y in nodes:
        draw.polygon(((x, y - 33), (x + 33, y), (x, y + 37), (x - 33, y)), fill=(10, 24, 19))
        draw.polygon(((x, y - 27), (x + 27, y), (x, y + 27), (x - 27, y)), fill=(143, 77, 31))
        draw.polygon(((x, y - 27), (x + 27, y), (x - 27, y)), fill=MASK)
        draw.polygon(((x, y - 15), (x + 15, y), (x, y + 15), (x - 15, y)), fill=(128, 31, 52))
        draw.polygon(((x, y - 15), (x + 15, y), (x, y + 3), (x - 15, y)), fill=(230, 81, 87))
        draw.rectangle((x - 3, y - 10, x + 2, y - 6), fill=MASK)
    return canvas


def text_line(text, point, tracking):
    font = ImageFont.truetype(FONT, point)
    width = round(sum(font.getlength(c) + tracking for c in text))
    canvas = Image.new("RGBA", (width + 25, point * 2))
    draw = ImageDraw.Draw(canvas)
    x = 12.0
    for char in text:
        draw.text((x, 11), char, font=font, fill=GOLD, stroke_width=4, stroke_fill=(48, 23, 26))
        draw.text((x, 8), char, font=font, fill=MASK, stroke_width=1, stroke_fill=GOLD)
        x += font.getlength(char) + tracking
    return trim(canvas)


def join_title(top, bottom):
    canvas = Image.new("RGBA", (max(top.width, bottom.width), top.height + bottom.height + 9))
    canvas.alpha_composite(top, ((canvas.width - top.width) // 2, 0))
    canvas.alpha_composite(bottom, ((canvas.width - bottom.width) // 2, top.height + 9))
    return canvas


def compact(size):
    # A 16 px se conserva la silueta y se separan los seis puntos con una tinta oscura.
    image = Image.new("RGBA", (size, size))
    d = ImageDraw.Draw(image)
    def box(inset):
        return (inset, inset, size - inset - 1, size - inset - 1)
    d.ellipse(box(0), fill=(47, 23, 29))
    d.ellipse(box(max(1, round(size * .055))), fill=GOLD)
    d.ellipse(box(max(2, round(size * .15))), fill=(107, 32, 50))
    d.ellipse(box(max(3, round(size * .23))), fill=BASE)
    inset = max(2, size // 8)
    for x, y, dx, dy in ((size//2, inset, 1, 0), (size//2, size-1-inset, 1, 0),
                         (inset, size//2, 0, 1), (size-1-inset, size//2, 0, 1)):
        length = max(1, size // 10)
        d.line((x-dx*length, y-dy*length, x+dx*length, y+dy*length),
               fill=MASK, width=max(1, size // 18))
    coords = [(round(x * (size-1)), round(y * (size-1))) for x, y in NODES]
    for a, b in edges:
        d.line((coords[a], coords[b]), fill=(165, 115, 49), width=max(1, size // 35))
    for x, y in coords:
        if size < 24:
            d.point((x, y), fill=MASK)
        else:
            radius = max(1, size // 26)
            d.polygon(((x, y-radius), (x+radius, y), (x, y+radius), (x-radius, y)), fill=MASK)
    return image


source = Image.open(sys.argv[1]).convert("RGBA")
if source.getchannel("A").getextrema()[0] > 20:
    raise ValueError("La ficha necesita transparencia real")
source = trim(source)
source.thumbnail((596, 596), Image.Resampling.LANCZOS)
raw = centered(source, 640, 640)
write("Ficha sin grafo", raw, "ficha-base.png")
mark = token_network(raw.copy())
write("Isotipo sin texto", mark, "isotipo.png")
name = text_line("GRAPH SYNDICATE", 74, 8)
write("Nombre transparente", name, "nombre.png")
stacked = join_title(text_line("GRAPH", 142, 15), text_line("SYNDICATE", 109, 9))
main = Image.new("RGBA", (960, 740))
crest = mark.resize((495, 495), Image.Resampling.LANCZOS)
stacked.thumbnail((850, 255), Image.Resampling.LANCZOS)
main.alpha_composite(crest, ((960 - crest.width) // 2, 0))
main.alpha_composite(stacked, ((960 - stacked.width) // 2, 494))
write("Principal transparente", trim(main), "principal.png")
horizontal = Image.new("RGBA", (1024, 298))
horizontal.alpha_composite(mark.resize((288, 288), Image.Resampling.LANCZOS), (0, 5))
word = stacked.copy()
word.thumbnail((690, 258), Image.Resampling.LANCZOS)
horizontal.alpha_composite(word, (312, (298 - word.height) // 2))
write("Horizontal transparente", trim(horizontal), "horizontal.png")
square = Image.new("RGBA", (512, 512), (17, 28, 27, 255))
stamp = main.copy()
stamp.thumbnail((468, 465), Image.Resampling.LANCZOS)
square.alpha_composite(stamp, ((512-stamp.width)//2, (512-stamp.height)//2))
write("Marca cuadrada", square, "cuadrado.png")
mono = ImageOps.colorize(ImageOps.grayscale(mark), "black", "white").convert("RGBA")
mono.putalpha(mark.getchannel("A"))
write("Isotipo monocromático", mono, "monocromatico.png")
write("Icono simplificado", compact(64), "simplificado.png")
icons = [16, 32, 48, 64, 128, 256, 512]
for size in icons:
    icon = compact(size) if size <= 64 else mark.resize((size, size), Image.Resampling.LANCZOS)
    write("Icono", icon, f"icon-{size}.png")
mark.save(OUT / "graph-syndicate.icns")
mark.save(OUT / "graph-syndicate.ico", sizes=[(n,n) for n in icons if n <= 256],
          append_images=[Image.open(OUT / f"icon-{n}.png") for n in icons if n <= 256])
