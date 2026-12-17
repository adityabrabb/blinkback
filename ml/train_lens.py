# =====================================================================
# train_lens.py
# Trains the small lens-vs-glare model and writes it into the app as
# app/src/main/assets/lens.tflite, with lens.json saying what it was
# trained on. The model takes the 2 x 24 x 24 on/off patch from
# LensCrop.kt (values 0..1) and gives one number: how lens-like the
# glint looks, 0..1. It only adds confidence on the verdict; the lock
# rule never depends on it.
#
# Run:  ml/.venv/Scripts/python ml/train_lens.py [--data ml/data]
# =====================================================================
import argparse
import json
import pathlib

import numpy as np
import tensorflow as tf

import lens_data

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"
SYNTHETIC = 4000          # patches drawn when real data is short
MIN_REAL = 200            # below this, real crops only add to synthetic
EPOCHS = 25
BATCH = 64
VAL_SHARE = 0.2
PARITY_TOL = 1e-4         # TFLite vs Keras output, per sample
SEED = 7


# ---------------------------------------------------------------------
# Conv net small enough for any phone: about 4 k weights. Input is
# channel-first like LensCrop; Permute turns it channel-last for Conv.
# ---------------------------------------------------------------------
def build_model():
    s, c = lens_data.SIZE, lens_data.CHANNELS
    inp = tf.keras.Input((c, s, s), name="crop")
    x = tf.keras.layers.Permute((2, 3, 1))(inp)
    x = tf.keras.layers.Conv2D(8, 3, padding="same", activation="relu")(x)
    x = tf.keras.layers.MaxPooling2D()(x)
    x = tf.keras.layers.Conv2D(16, 3, padding="same", activation="relu")(x)
    x = tf.keras.layers.MaxPooling2D()(x)
    x = tf.keras.layers.Conv2D(16, 3, padding="same", activation="relu")(x)
    x = tf.keras.layers.GlobalAveragePooling2D()(x)
    out = tf.keras.layers.Dense(1, activation="sigmoid", name="lens")(x)
    return tf.keras.Model(inp, out)


# ---------------------------------------------------------------------
# Splits off a validation share, shuffled with a fixed seed.
# ---------------------------------------------------------------------
def split(x, y, rng):
    idx = rng.permutation(len(x))
    cut = int(len(x) * (1 - VAL_SHARE))
    return (x[idx[:cut]], y[idx[:cut]]), (x[idx[cut:]], y[idx[cut:]])


# ---------------------------------------------------------------------
# Share of patches scored on the right side of 0.5.
# ---------------------------------------------------------------------
def accuracy(model, x, y):
    if len(x) == 0:
        return None
    p = model.predict(x, verbose=0).reshape(-1)
    return float(np.mean((p >= 0.5) == (y >= 0.5)))


# ---------------------------------------------------------------------
# Converts to TFLite and checks it gives the same scores as Keras.
# ---------------------------------------------------------------------
def export(model, sample):
    blob = tf.lite.TFLiteConverter.from_keras_model(model).convert()
    it = tf.lite.Interpreter(model_content=blob)
    it.allocate_tensors()
    i, o = it.get_input_details()[0], it.get_output_details()[0]
    worst = 0.0
    for x in sample:
        it.set_tensor(i["index"], x[None])
        it.invoke()
        got = it.get_tensor(o["index"])[0, 0]
        want = model.predict(x[None], verbose=0)[0, 0]
        worst = max(worst, abs(float(got) - float(want)))
    if worst > PARITY_TOL:
        raise SystemExit(f"TFLite differs from Keras by {worst}")
    return blob, list(i["shape"]), worst


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--data", default=str(ROOT / "ml" / "data"))
    args = ap.parse_args()
    tf.keras.utils.set_random_seed(SEED)
    rng = np.random.default_rng(SEED)

    xr, yr = lens_data.load_real(args.data)
    (xr_tr, yr_tr), (xr_va, yr_va) = split(xr, yr, rng)
    xs, ys = lens_data.make_synthetic(SYNTHETIC)
    (xs_tr, ys_tr), (xs_va, ys_va) = split(xs, ys, rng)
    if len(xr) >= MIN_REAL:
        x_tr, y_tr = xr_tr, yr_tr
        source = "real"
    else:
        x_tr = np.concatenate([xs_tr, xr_tr])
        y_tr = np.concatenate([ys_tr, yr_tr])
        source = "synthetic" if len(xr) == 0 else "synthetic+real"

    model = build_model()
    model.compile("adam", "binary_crossentropy", metrics=["accuracy"])
    model.fit(x_tr, y_tr, epochs=EPOCHS, batch_size=BATCH, verbose=2)

    blob, shape, worst = export(model, xs_va[:32])
    ASSETS.mkdir(parents=True, exist_ok=True)
    (ASSETS / "lens.tflite").write_bytes(blob)
    report = {
        "source": source,
        "real_crops": int(len(xr)),
        "real_lens": int(yr.sum()),
        "val_acc_real": accuracy(model, xr_va, yr_va),
        "val_acc_synthetic": accuracy(model, xs_va, ys_va),
        "input_shape": [int(d) for d in shape],
        "tflite_bytes": len(blob),
        "tflite_max_diff": worst,
    }
    (ASSETS / "lens.json").write_text(json.dumps(report, indent=1))
    print(json.dumps(report, indent=1))


if __name__ == "__main__":
    main()
# ===== end train_lens =====
