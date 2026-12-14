"""Compone las imágenes de la ficha de Play Store a partir de las capturas y emblemas generados en las pruebas.

Uso (desde la raíz del proyecto):
    ./gradlew testDebugUnitTest --tests '*ScreenshotTest*' --tests '*StoreAssetsTest*'
    python3 tools/prepare_icons.py
    python3 tools/store_assets.py
Resultado en play-store/graficos/.
"""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCREENS = os.path.join(ROOT, "app/build/screens")
STORE = os.path.join(ROOT, "app/build/store")
OUT = os.path.join(ROOT, "play-store/graficos")
FONT = os.path.join(ROOT, "app/src/main/res/font/orbitron.ttf")

ABYSS, NAVY, NAVY_L = (4, 10, 22), (10, 22, 48), (22, 48, 106)
BLUE, CYAN, ICE, MUTED = (61, 123, 255), (127, 212, 255), (220, 235, 255), (143, 166, 200)

# Capturas de la ficha, en orden, con su texto.
SHOTS = [
    ("1_inicio", "Tu entreno, hecho\nmisiones diarias"),
    ("16_descanso", "Registra cada serie\ncon temporizador"),
    ("12_nuevo_rango", "Sube de nivel\ny de rango"),
    ("11_mision_completada", "Completa tu misión\ny gana XP"),
    ("4_progreso", "Mira qué músculos\nhas trabajado"),
    ("5_ranking", "Compite en la\nliga semanal"),
    ("8_emblemas", "8 rangos por\nconquistar"),
    ("7_aprende", "76 ejercicios\nen casa o en el gym"),
]


def font(size):
    f = ImageFont.truetype(FONT, size)
    try:
        f.set_variation_by_axes([800])  # Orbitron variable: peso grueso
    except Exception:
        pass
    return f


def background(w, h):
    img = Image.new("RGB", (w, h), ABYSS)
    glow = Image.new("RGB", (w, h), ABYSS)
    d = ImageDraw.Draw(glow)
    r = max(w, h) * 0.6
    d.ellipse((w / 2 - r, h * 0.25 - r, w / 2 + r, h * 0.25 + r), fill=NAVY_L)
    glow = glow.filter(ImageFilter.GaussianBlur(max(w, h) / 5))
    img = Image.blend(img, glow, 0.85)
    d = ImageDraw.Draw(img, "RGBA")
    step = 60
    for x in range(0, w, step):
        d.line([(x, 0), (x, h)], fill=(61, 123, 255, 18))
    for y in range(0, h, step):
        d.line([(0, y), (w, y)], fill=(61, 123, 255, 18))
    return img


def rounded(img, radius):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, img.width - 1, img.height - 1), radius, fill=255)
    out = Image.new("RGBA", img.size)
    out.paste(img, (0, 0), mask)
    return out


def glow_frame(canvas, box, radius, color=BLUE, blur=28):
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).rounded_rectangle(box, radius, outline=color + (200,), width=14)
    canvas.alpha_composite(layer.filter(ImageFilter.GaussianBlur(blur)))


def phone_shot(name, caption):
    W, H = 1080, 1920
    img = background(W, H).convert("RGBA")
    d = ImageDraw.Draw(img)
    # Texto
    lines = caption.upper().split("\n")
    size = 64
    while size > 40 and max(font(size).getlength(l) for l in lines) > W - 200:
        size -= 2
    f = font(size)
    y = 110
    d.rectangle((90, y + 8, 98, y + 8 + 150), fill=CYAN)
    for line in lines:
        d.text((130, y), line, font=f, fill=ICE)
        y += 86
    # Captura
    shot = Image.open(os.path.join(SCREENS, name + ".png")).convert("RGB")
    target_h = H - 400
    s = target_h / shot.height
    tw = int(shot.width * s)
    if tw > W - 160:
        tw, target_h = W - 160, int(shot.height * (W - 160) / shot.width)
    shot = shot.resize((tw, target_h), Image.LANCZOS)
    x0, y0 = (W - tw) // 2, 360
    box = (x0, y0, x0 + tw, y0 + target_h)
    glow_frame(img, box, 44)
    img.alpha_composite(rounded(shot, 44), (x0, y0))
    ImageDraw.Draw(img).rounded_rectangle(box, 44, outline=CYAN, width=3)
    return img.convert("RGB")


def feature_graphic():
    W, H = 1024, 500
    img = background(W, H).convert("RGBA")
    d = ImageDraw.Draw(img)
    icon = Image.open(os.path.join(ROOT, "app/src/main/res/drawable-nodpi/ic_launcher_art.png")).convert("RGBA").resize((120, 120), Image.LANCZOS)
    img.alpha_composite(rounded(icon, 28), (64, 110))
    d.text((204, 118), "FITRANK", font=font(66), fill=ICE)
    d.text((207, 200), "ENTRENA. SUBE DE RANGO.", font=font(22), fill=CYAN)
    d.text((66, 290), "Misiones diarias  /  XP  /  8 rangos\nSobrecarga progresiva\nMapa muscular", font=font(20), fill=MUTED, spacing=14)
    # Emblemas
    for i, (rank, size, x, y) in enumerate([("oro", 190, 700, 160), ("diamante", 190, 930, 160), ("leyenda", 250, 815, 110)]):
        e = Image.open(os.path.join(STORE, f"emblem_{rank}.png")).convert("RGBA").resize((size, size), Image.LANCZOS)
        halo = Image.new("RGBA", img.size, (0, 0, 0, 0))
        halo.paste(e, (x - size // 2, y), e)
        img.alpha_composite(halo.filter(ImageFilter.GaussianBlur(18)))
        img.alpha_composite(e, (x - size // 2, y))
    return img.convert("RGB")


def main():
    os.makedirs(OUT, exist_ok=True)
    # El icono de 512 px lo prepara tools/prepare_icons.py a partir de tu ilustración.
    feature_graphic().save(os.path.join(OUT, "grafico_destacado_1024x500.png"))
    for i, (name, caption) in enumerate(SHOTS, 1):
        phone_shot(name, caption).save(os.path.join(OUT, f"captura_{i}_{name.split('_', 1)[1]}.png"))
    print("Listo:", sorted(os.listdir(OUT)))


if __name__ == "__main__":
    main()
