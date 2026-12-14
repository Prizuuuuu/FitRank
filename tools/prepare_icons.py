"""Prepara los iconos a partir de las ilustraciones originales de play-store/fuentes/.

- Rellena las esquinas negras (la ilustración ya venía redondeada) con el color de alrededor,
  porque Android y Play Store aplican su propia máscara.
- icono_app_sin_texto.png  -> icono de la app en el teléfono (res/drawable-nodpi/ic_launcher_art.png)
- icono_play_con_texto.png -> icono de la ficha de Play Store (play-store/graficos/icono_512.png)
"""
import os
from collections import deque
from PIL import Image, ImageFilter
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "play-store/fuentes")


def blur(a, radius):
    """Desenfoque gaussiano de una matriz float (PIL no desenfoca imágenes en coma flotante)."""
    k = np.exp(-0.5 * (np.arange(-3 * radius, 3 * radius + 1) / radius) ** 2)
    k /= k.sum()
    a = np.apply_along_axis(lambda r: np.convolve(r, k, mode="same"), 0, a)
    return np.apply_along_axis(lambda r: np.convolve(r, k, mode="same"), 1, a)


def fill_corners(path):
    im = np.asarray(Image.open(path).convert("RGB")).astype(np.float32)
    h, w, _ = im.shape
    dark = im.sum(axis=2) < 45
    # Región negra conectada a cada esquina (relleno por inundación).
    mask = np.zeros((h, w), bool)
    for sy, sx in [(0, 0), (0, w - 1), (h - 1, 0), (h - 1, w - 1)]:
        q = deque([(sy, sx)])
        while q:
            y, x = q.popleft()
            if 0 <= y < h and 0 <= x < w and dark[y, x] and not mask[y, x]:
                mask[y, x] = True
                q.extend([(y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)])
    # Se agranda un poco la máscara para tapar el borde antialiasado.
    m = Image.fromarray((mask * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(9))
    mask = np.asarray(m) > 0
    keep = (~mask).astype(np.float32)
    out = im.copy()
    # Convolución normalizada: cada píxel negro toma el color medio de la ilustración cercana.
    for radius in (12, 30, 70):
        num = np.stack([blur(im[..., c] * keep, radius) for c in range(3)], -1)
        den = blur(keep, radius)[..., None]
        fill = num / np.maximum(den, 1e-4)
        todo = mask & (den[..., 0] > 0.02)
        out[todo] = fill[todo]
        keep = np.maximum(keep, todo.astype(np.float32))
        im = out.copy()
        mask = mask & ~todo
    return Image.fromarray(out.clip(0, 255).astype(np.uint8))


def main():
    app = fill_corners(os.path.join(SRC, "icono_app_sin_texto.png"))
    app.resize((432, 432), Image.LANCZOS).save(os.path.join(ROOT, "app/src/main/res/drawable-nodpi/ic_launcher_art.png"), optimize=True)
    app.resize((256, 256), Image.LANCZOS).save(os.path.join(ROOT, "docs/icono.png"), optimize=True)
    store = fill_corners(os.path.join(SRC, "icono_play_con_texto.png"))
    os.makedirs(os.path.join(ROOT, "play-store/graficos"), exist_ok=True)
    store.resize((512, 512), Image.LANCZOS).save(os.path.join(ROOT, "play-store/graficos/icono_512.png"), optimize=True)
    print("Iconos listos")


if __name__ == "__main__":
    main()
