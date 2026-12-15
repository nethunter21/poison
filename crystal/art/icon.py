# XX Crystal icon: glowing faceted crystal on a dark glass tile.
import sys, math
from PIL import Image, ImageDraw, ImageFilter
N = 1024
def make(size):
    S = N
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    # tile
    tile = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(tile)
    d.rounded_rectangle((40, 40, S - 40, S - 40), 220, fill=(14, 12, 24, 255))
    # inner gradient
    grad = Image.new("RGBA", (S, S))
    gd = ImageDraw.Draw(grad)
    for y in range(S):
        t = y / S
        gd.line([(0, y), (S, y)], fill=(int(40 * (1 - t) + 10 * t), int(20 * (1 - t) + 8 * t), int(70 * (1 - t) + 20 * t), 255))
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle((40, 40, S - 40, S - 40), 220, fill=255)
    tile = Image.composite(grad, tile, mask)
    img.alpha_composite(tile)
    # glow
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((S * .22, S * .2, S * .78, S * .8), fill=(180, 92, 255, 170))
    glow = glow.filter(ImageFilter.GaussianBlur(110))
    img.alpha_composite(Image.composite(glow, Image.new("RGBA", (S, S)), mask))
    # crystal (octahedron facets)
    cx, cy, w, h = S / 2, S / 2, S * .24, S * .36
    top, bot, l, r, mid = (cx, cy - h), (cx, cy + h), (cx - w, cy), (cx + w, cy), (cx + w * .15, cy + h * .05)
    d = ImageDraw.Draw(img)
    d.polygon([top, l, mid], fill=(214, 150, 255, 255))
    d.polygon([top, mid, r], fill=(255, 90, 240, 255))
    d.polygon([l, bot, mid], fill=(120, 50, 220, 255))
    d.polygon([mid, bot, r], fill=(170, 40, 200, 255))
    d.line([top, l, bot, r, top], fill=(255, 255, 255, 200), width=10, joint="curve")
    d.line([top, mid, bot], fill=(255, 255, 255, 110), width=6)
    d.line([l, mid, r], fill=(255, 255, 255, 110), width=6)
    # sparkle
    sx, sy = cx - w * .35, cy - h * .45
    d.polygon([(sx, sy - 50), (sx + 12, sy - 12), (sx + 50, sy), (sx + 12, sy + 12), (sx, sy + 50), (sx - 12, sy + 12), (sx - 50, sy), (sx - 12, sy - 12)], fill=(255, 255, 255, 235))
    # border
    ImageDraw.Draw(img).rounded_rectangle((40, 40, S - 40, S - 40), 220, outline=(255, 255, 255, 50), width=8)
    return img.resize((size, size), Image.LANCZOS)
out = sys.argv[1]
make(int(sys.argv[2])).save(out)
