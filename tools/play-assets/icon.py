"""Dibuja el ícono de VSCL (mismas formas que vscl_launcher_foreground.xml) a 512 px para Play."""
# Uso: python3 tools/play-assets/icon.py "#1F6F9F" docs/play/vecino/icon-512.png  (Gestión: "#24394A")
import sys
from PIL import Image, ImageDraw

def render(bg, out, size=512, ss=4):
    S = size * ss
    k = S / 108.0  # lienzo de 108 dp, como el adaptive icon (Play recorta en su propio círculo/escuadra)
    # Play muestra el ícono completo: se escala la zona segura (66 dp) a ~80 % del lienzo.
    scale = (S * 0.80) / 66.0
    off = S / 2 - 54 * scale
    P = lambda x, y: (off + x * scale, off + y * scale)
    im = Image.new("RGBA", (S, S), bg)
    d = ImageDraw.Draw(im)
    cx, cy = P(66, 38); r = 7 * scale
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill="#F2C14E")
    d.polygon([P(22, 68), P(40, 44), P(50, 56), P(61, 42), P(86, 68)], fill="#8CC07A")
    import math
    def wave(x0, y0, n, last=12):
        pts = []
        segs = [12] * n + ([last] if last != 12 else [])
        x = x0
        for i, w in enumerate(segs):
            for t in range(0, 21):
                tt = t / 20
                pts.append(P(x + w * tt, y0 + (-3 if i % 2 == 0 else 3) * math.sin(math.pi * tt) * (2/3) * 1.5 * (2/3)))
            x += w
        d.line(pts, fill="white", width=int(3.5 * scale), joint="curve")
        for p in (pts[0], pts[-1]):
            rr = 3.5 * scale / 2
            d.ellipse([p[0] - rr, p[1] - rr, p[0] + rr, p[1] + rr], fill="white")
    wave(28, 76, 4)
    wave(38, 84, 2, last=8)
    im.resize((size, size), Image.LANCZOS).convert("RGB").save(out)

render(sys.argv[1], sys.argv[2])
