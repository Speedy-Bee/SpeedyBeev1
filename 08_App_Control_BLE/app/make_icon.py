import os, sys
from PIL import Image, ImageDraw

root = sys.argv[1]
src = sys.argv[2] if len(sys.argv) > 2 else os.path.join(root, "logo_src.png")
logo = Image.open(src).convert("RGBA")
W = logo.size[0]
k = W / 2000.0  # coordenadas medidas sobre la version de 2000 px

# 1) Logo completo para la pantalla de inicio
os.makedirs(os.path.join(root, "res", "drawable-nodpi"), exist_ok=True)
logo.resize((900, 900), Image.LANCZOS).save(os.path.join(root, "res", "drawable-nodpi", "logo.png"), optimize=True)

# 2) Icono de la app: solo la abeja, sobre circulo blanco con borde ambar
bee = logo.crop((int(420 * k), int(330 * k), int(1560 * k), int(1230 * k)))

def icon(S):
    s = 4
    N = S * s
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.ellipse([0, 0, N - 1, N - 1], fill=(238, 180, 41, 255))
    b = int(N * 0.045)
    d.ellipse([b, b, N - 1 - b, N - 1 - b], fill=(255, 255, 255, 255))
    bw = int(N * 0.70)
    bh = int(bw * bee.size[1] / bee.size[0])
    bb = bee.resize((bw, bh), Image.LANCZOS)
    im.alpha_composite(bb, ((N - bw) // 2, (N - bh) // 2 + int(N * 0.02)))
    return im.resize((S, S), Image.LANCZOS)

sizes = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for name, S in sizes.items():
    p = os.path.join(root, "res", "mipmap-" + name)
    os.makedirs(p, exist_ok=True)
    icon(S).save(os.path.join(p, "ic_launcher.png"))
icon(512).save(os.path.join(root, "icon_preview.png"))
print("ok")
