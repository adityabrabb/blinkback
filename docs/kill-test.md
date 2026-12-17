# Kill-test protocol

The pass bar is fixed before any run, and every run is kept, misses included.

| Condition | Runs | Pass bar |
|---|---|---|
| Camera hidden at 1 m, room dimmed | 10 | at least 8 lock |
| Camera hidden at 2 m, room dimmed | 10 | at least 6 lock |
| Empty room (no camera), dimmed | 10 | at most 1 false lock |
| Camera at 1 m, lights on | 5 | reported, no bar |

## Labelling a run

Each test sweep is started over adb with its ground truth, so the app never
has to guess whether a camera was there:

```sh
# camera run: target name, distance in metres, room light
adb shell am start -S -n com.blinkback.app/.MainActivity \
  --es target charger-cam --es distance 1.0 --es light DIMMED

# empty-room control run
adb shell am start -S -n com.blinkback.app/.MainActivity \
  --es target none --es light DIMMED
```

`light` is one of `DARK`, `DIMMED` or `LIGHTS_ON`. If you leave it out, the
app uses its own reading. A sweep started without `target` is an ordinary
sweep and stays out of the test table.

## Getting the results

```sh
adb shell run-as com.blinkback.app cat files/runs.csv > docs/runs.csv
```

Columns: run id, time (UTC), target, distance, lighting, result, checks
passed, fps, battery start and end, temperature start and end, notes,
seconds to lock.

## Retraining the lens model on real crops

Labelled runs also save on/off glint crops to `files/crops/`. After the
kill-test:

```sh
adb shell "run-as com.blinkback.app tar c files/crops" > ml/crops.tar
mkdir -p ml/data && tar xf ml/crops.tar -C ml/data --strip-components=2
python -m venv ml/.venv && ml/.venv/Scripts/pip install -r ml/requirements.txt
ml/.venv/Scripts/python ml/train_lens.py
```

The script writes `app/src/main/assets/lens.tflite` and `lens.json`. The
verdict reads `lens.json`, so it says whether the model learned from real
crops or only from drawn examples.
