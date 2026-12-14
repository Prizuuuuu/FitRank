#!/usr/bin/env python3
"""
Genera los efectos de sonido de FitRank por síntesis (sin muestras de terceros).

Uso:  python3 tools/generate_sounds.py   (requiere numpy y ffmpeg)
Salida: app/src/main/res/raw/sfx_*.ogg
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")
rng = np.random.default_rng(42)


def note(n: str) -> float:
    """Frecuencia de una nota tipo 'C5', 'G#4'."""
    names = {"C": 0, "C#": 1, "D": 2, "D#": 3, "E": 4, "F": 5, "F#": 6, "G": 7, "G#": 8, "A": 9, "A#": 10, "B": 11}
    name, octave = n[:-1], int(n[-1])
    midi = 12 * (octave + 1) + names[name]
    return 440.0 * 2 ** ((midi - 69) / 12)


def silence(dur):
    return np.zeros(int(SR * dur))


def bell(freq, dur, decay=4.0, bright=1.0, amp=1.0):
    """Campana: parciales armónicos e inarmónicos con caída exponencial."""
    t = np.arange(int(SR * dur)) / SR
    partials = [(1.0, 1.0, 1.0), (2.0, 0.45 * bright, 1.6), (3.01, 0.22 * bright, 2.2), (4.2, 0.12 * bright, 3.0), (5.4, 0.06 * bright, 3.8)]
    s = sum(a * np.sin(2 * np.pi * freq * m * t) * np.exp(-t * decay * d) for m, a, d in partials)
    attack = np.minimum(1, t / 0.004)
    return amp * s * attack


def pluck(freq, dur, decay=7.0, amp=1.0):
    """Tono corto tipo 'moneda' (onda cuadrada suavizada)."""
    t = np.arange(int(SR * dur)) / SR
    s = np.tanh(3 * np.sin(2 * np.pi * freq * t)) * np.exp(-t * decay)
    return amp * s * np.minimum(1, t / 0.002)


def sweep(f0, f1, dur, amp=1.0):
    """Barrido ascendente con trémolo (efecto 'carga de energía')."""
    t = np.arange(int(SR * dur)) / SR
    f = f0 * (f1 / f0) ** (t / dur)
    phase = 2 * np.pi * np.cumsum(f) / SR
    trem = 0.75 + 0.25 * np.sin(2 * np.pi * 18 * t)
    env = np.minimum(1, t / 0.02) * (0.4 + 0.6 * t / dur)
    return amp * (np.sin(phase) + 0.3 * np.sin(2 * phase)) * trem * env


def sparkles(dur, count, lo="C7", hi="C8", amp=0.18):
    out = silence(dur)
    for _ in range(count):
        f = rng.uniform(note(lo), note(hi))
        start = int(rng.uniform(0, dur - 0.25) * SR)
        b = bell(f, 0.25, decay=14, bright=0.3, amp=amp * rng.uniform(0.5, 1))
        out[start:start + len(b)] += b[: len(out) - start]
    return out


def place(base, clip, at):
    i = int(at * SR)
    end = min(len(base), i + len(clip))
    base[i:end] += clip[: end - i]
    return base


def reverb(x, amount=0.25):
    """Reverberación sencilla con varios ecos decrecientes."""
    out = np.concatenate([x, silence(0.6)])
    for delay, g in [(0.043, 0.5), (0.071, 0.4), (0.109, 0.3), (0.157, 0.22), (0.233, 0.14)]:
        d = int(delay * SR)
        out[d:d + len(x)] += x * g * amount * 2
    return out


def finish(x, peak=0.85):
    x = reverb(x)
    # Recorta el silencio final y aplica un fundido
    nz = np.where(np.abs(x) > 1e-3)[0]
    x = x[: (nz[-1] + 1) if len(nz) else len(x)]
    fade = min(len(x), int(0.05 * SR))
    x[-fade:] *= np.linspace(1, 0, fade)
    return x / (np.max(np.abs(x)) + 1e-9) * peak


# ------------------------------------------------------------------ efectos

def sfx_mission():
    """Objetivo de misión completado: dos notas ascendentes brillantes."""
    x = silence(0.7)
    place(x, bell(note("E6"), 0.5, decay=6), 0.0)
    place(x, bell(note("B6"), 0.6, decay=5), 0.09)
    return finish(x)


def sfx_task():
    """Ejercicio completado: 'ding' corto."""
    x = silence(0.5)
    place(x, bell(note("A5"), 0.45, decay=7, bright=0.7), 0)
    place(x, bell(note("A6"), 0.3, decay=10, amp=0.3), 0.01)
    return finish(x, 0.7)


def sfx_achievement():
    """Logro / récord: arpegio rápido con destellos."""
    x = silence(1.0)
    for i, n in enumerate(["C6", "E6", "G6", "C7"]):
        place(x, bell(note(n), 0.6, decay=5, amp=0.8), i * 0.06)
    x += sparkles(1.0, 8, amp=0.12)
    return finish(x)


def sfx_quest_complete():
    """Misión diaria completada: fanfarria de arpegio + acorde final con brillo."""
    x = silence(2.4)
    for i, n in enumerate(["C5", "E5", "G5", "C6", "E6", "G6"]):
        place(x, bell(note(n), 0.5, decay=5, amp=0.7), i * 0.085)
    chord_at = 6 * 0.085 + 0.05
    for n in ["C5", "G5", "C6", "E6", "G6", "C7"]:
        place(x, bell(note(n), 1.8, decay=1.6, amp=0.45), chord_at)
    place(x, sparkles(1.6, 18, amp=0.14), chord_at)
    return finish(x)


def sfx_level_up():
    """Subida de nivel: barrido de energía y acorde mayor triunfal."""
    x = silence(2.6)
    place(x, sweep(220, 1320, 0.55, amp=0.35), 0)
    at = 0.55
    for i, n in enumerate(["G5", "B5", "D6"]):
        place(x, bell(note(n), 0.35, decay=8, amp=0.6), at + i * 0.07)
    chord = at + 0.25
    for n in ["G4", "D5", "G5", "B5", "D6", "G6"]:
        place(x, bell(note(n), 1.8, decay=1.5, amp=0.5), chord)
    place(x, sparkles(1.5, 14, amp=0.12), chord)
    return finish(x)


def sfx_rank_up():
    """Nuevo rango: fanfarria más larga en dos frases."""
    x = silence(3.4)
    place(x, sweep(165, 1650, 0.7, amp=0.35), 0)
    phrase1 = ["C5", "E5", "G5"]
    for i, n in enumerate(phrase1):
        place(x, bell(note(n), 0.4, decay=6, amp=0.7), 0.7 + i * 0.12)
    for i, n in enumerate(["F5", "A5", "C6"]):
        place(x, bell(note(n), 0.4, decay=6, amp=0.7), 1.1 + i * 0.12)
    chord = 1.55
    for n in ["C4", "G4", "C5", "E5", "G5", "C6", "E6", "G6"]:
        place(x, bell(note(n), 1.9, decay=1.3, amp=0.42), chord)
    place(x, sparkles(1.8, 26, amp=0.13), chord)
    return finish(x)


def sfx_claim():
    """Reclamar recompensa: cascada de 'monedas'."""
    x = silence(0.9)
    for i, n in enumerate(["B5", "E6", "B5", "E6", "G#6"]):
        place(x, pluck(note(n), 0.18, decay=14, amp=0.5), i * 0.07)
    place(x, bell(note("E7"), 0.5, decay=6, amp=0.4), 0.35)
    return finish(x, 0.75)


def sfx_rest():
    """Fin del descanso: tres pulsos ascendentes, claros incluso con ruido de gimnasio."""
    x = silence(0.95)
    for i, n in enumerate(["E6", "E6", "A6"]):
        place(x, bell(note(n), 0.35 if i < 2 else 0.6, decay=9 if i < 2 else 5, bright=1.2), i * 0.16)
    place(x, bell(note("A5"), 0.6, decay=5, amp=0.35), 0.32)
    return finish(x, 0.85)


SOUNDS = {
    "sfx_mission": sfx_mission,
    "sfx_task": sfx_task,
    "sfx_achievement": sfx_achievement,
    "sfx_quest_complete": sfx_quest_complete,
    "sfx_level_up": sfx_level_up,
    "sfx_rank_up": sfx_rank_up,
    "sfx_claim": sfx_claim,
    "sfx_rest": sfx_rest,
}


def write_ogg(name, samples):
    os.makedirs(OUT, exist_ok=True)
    pcm = (np.clip(samples, -1, 1) * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        with wave.open(tmp.name, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes(pcm.tobytes())
        dest = os.path.join(OUT, f"{name}.ogg")
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp.name, "-c:a", "libvorbis", "-q:a", "5", dest], check=True)
    os.unlink(tmp.name)
    print(f"{dest}  {len(samples) / SR:.2f}s")


if __name__ == "__main__":
    import sys
    only = set(sys.argv[1:])  # p. ej.: python3 tools/generate_sounds.py sfx_rest
    for name, fn in SOUNDS.items():
        if only and name not in only:
            continue
        write_ogg(name, fn())
