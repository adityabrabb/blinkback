# =====================================================================
# lens_data.py
# Training patches for the lens model. Each patch is 2 x 24 x 24
# bytes: the torch-on square then the torch-off square around one
# glint, exactly as LensCrop.kt cuts them on the phone.
#
# Two sources:
#   real       crops the app saved during labelled kill-test runs,
#              pulled with: adb shell run-as com.blinkback.app
#              tar c files/crops | tar x -C ml/data
#   synthetic  drawn here, so the pipeline runs before real data
#              exists. A lens is a tiny retro-reflection inside a dark
#              round barrel; glare is a point or streak with no barrel.
#              It teaches the idea, not the phone's real look.
# =====================================================================
import csv
import pathlib

import numpy as np

SIZE = 24                       # must match LensCrop.SIZE
CHANNELS = 2                    # torch on, torch off
LENS_LEVELS = {"LOCKED", "CONFIRMED"}
GLARE_LEVELS = {"NONE"}         # failed the step-aside: it slid
EMPTY_ROOM = "none"             # must match TestLabel.EMPTY_ROOM


# ---------------------------------------------------------------------
# Real crops under root/<run>/ with labels from label.csv and
# results.csv. A glint is a lens (1) if its step-aside test locked in
# a camera run, glare (0) if the test failed or the room was empty;
# crops with no verdict are left out rather than guessed.
# ---------------------------------------------------------------------
def load_real(root):
    xs, ys = [], []
    for run in sorted(pathlib.Path(root).glob("*/")):
        label_file = run / "label.csv"
        if not label_file.exists():
            continue
        target = next(csv.DictReader(label_file.open()))["target"]
        verdict = {}
        for r in csv.DictReader((run / "results.csv").open()):
            verdict[(r["spot"], r["id"])] = r["level"]
        for r in csv.DictReader((run / "index.csv").open()):
            y = _label(target, verdict.get((r["spot"], r["id"])))
            if y is None:
                continue
            raw = (run / r["file"]).read_bytes()
            xs.append(np.frombuffer(raw, np.uint8))
            ys.append(y)
    return _stack(xs, ys)


# ---------------------------------------------------------------------
# 1 for lens, 0 for glare, None when the run gives no answer.
# ---------------------------------------------------------------------
def _label(target, level):
    if target == EMPTY_ROOM:
        return 0
    if level in LENS_LEVELS:
        return 1
    if level in GLARE_LEVELS:
        return 0
    return None


# ---------------------------------------------------------------------
# n synthetic patches, half lens and half glare, from a fixed seed.
# ---------------------------------------------------------------------
def make_synthetic(n, seed=7):
    rng = np.random.default_rng(seed)
    xs, ys = [], []
    for i in range(n):
        is_lens = i % 2 == 0
        xs.append(_draw(rng, is_lens).reshape(-1))
        ys.append(1 if is_lens else 0)
    return _stack(xs, ys)


# ---------------------------------------------------------------------
# One synthetic on/off pair. Both share a textured background; the
# torch-on frame adds the glint, scaled by how bright the torch is.
# ---------------------------------------------------------------------
def _draw(rng, is_lens):
    yy, xx = np.mgrid[0:SIZE, 0:SIZE].astype(np.float32)
    cx = SIZE / 2 + rng.uniform(-1.5, 1.5)
    cy = SIZE / 2 + rng.uniform(-1.5, 1.5)
    base = rng.uniform(30, 150)
    tex = rng.normal(0, rng.uniform(2, 18), (SIZE, SIZE))
    grad = rng.uniform(-2, 2) * (xx - cx) + rng.uniform(-2, 2) * (yy - cy)
    off = base + tex + grad
    r2 = (xx - cx) ** 2 + (yy - cy) ** 2
    if is_lens:
        barrel = rng.uniform(2.5, 7.0)
        off = off * np.where(r2 < barrel ** 2, rng.uniform(0.15, 0.5), 1)
        spot = np.exp(-r2 / (2 * rng.uniform(0.5, 1.4) ** 2))
    else:
        spot = _glare(rng, xx - cx, yy - cy)
    on = off * rng.uniform(1.0, 1.3) + rng.uniform(80, 220) * spot
    on = on + rng.normal(0, 3, on.shape)
    off = off + rng.normal(0, 3, off.shape)
    pair = np.stack([on, off]).clip(0, 255)
    return pair.astype(np.uint8)


# ---------------------------------------------------------------------
# A glare shape: a tilted streak, a wide soft blob, or a hard point
# with no dark surround (a screw head or a water drop).
# ---------------------------------------------------------------------
def _glare(rng, dx, dy):
    kind = rng.integers(3)
    if kind == 0:
        a = rng.uniform(0, np.pi)
        u = dx * np.cos(a) + dy * np.sin(a)
        v = -dx * np.sin(a) + dy * np.cos(a)
        long_s, short_s = rng.uniform(3, 8), rng.uniform(0.6, 1.5)
        return np.exp(-(u / long_s) ** 2 / 2 - (v / short_s) ** 2 / 2)
    if kind == 1:
        s = rng.uniform(2.5, 6.0)
        return np.exp(-(dx ** 2 + dy ** 2) / (2 * s ** 2))
    s = rng.uniform(0.5, 1.4)
    return np.exp(-(dx ** 2 + dy ** 2) / (2 * s ** 2))


# ---------------------------------------------------------------------
# Lists to arrays: x as float32 (n, 2, 24, 24) in 0..1, y as float32.
# ---------------------------------------------------------------------
def _stack(xs, ys):
    if not xs:
        empty = np.zeros((0, CHANNELS, SIZE, SIZE), np.float32)
        return empty, np.zeros(0, np.float32)
    x = np.stack(xs).astype(np.float32) / 255.0
    return x.reshape(-1, CHANNELS, SIZE, SIZE), np.array(ys, np.float32)
# ===== end lens_data =====
