<img src="docs/readme/hero.png" alt="BlinkBack: your torch blinks, a hidden lens blinks back. The app's home screen draws a room and marks nine places to check.">

<p align="center">
  <a href="https://github.com/adityabrabb/blinkback/releases/tag/v0.2.0"><b>Get the app</b></a> &nbsp;·&nbsp;
  <a href="https://drive.google.com/file/d/1i2Lf9gqZ6FCgJxd1Bc3uPlV-mY0BpeLL/view"><b>Watch the demo</b></a> &nbsp;·&nbsp;
  <a href="https://drive.google.com/file/d/1y5mM5TqmtsR2zAGIgXD9hP-33zFSi3Uv/view"><b>Who made it</b></a> &nbsp;·&nbsp;
  <a href="https://drive.google.com/file/d/1lAcmoVaS0ziEu2bf_8Jpz1ZcKg_g4lk6/view"><b>Pitch deck</b></a>
</p>

I built BlinkBack because I thought it might be useful in India and the other
places we stay when we travel. It checks a hotel room, PG, hostel or trial
room for hidden cameras, and all it needs is your phone.

The torch blinks, and the app looks for a tiny point that blinks back in
time with it. Then it asks you to step to the side. A shiny tap or door
handle usually slides or disappears when you move; a lens stays where it is.
The app has no internet permission, so nothing it sees can leave the phone.

<img src="docs/readme/test.png" alt="Enlarged photo from a real test: a ring marks the bright dot of a spare phone's camera lens.">

<img src="docs/readme/screens.png" alt="Four app screens: the room with every place to check, the guided sweep, the result, and what to do next.">

<sub>The screens above use sample data. Built for the iQOO Builders Cup, India Edition (Round 2, December 2026).</sub>

---

## The problem

Hidden cameras keep turning up in Indian hotels, PGs, hostels, trial rooms
and washrooms. In several of the reported cases the person who planted the
camera was an owner, a staff member or a co-resident, so asking staff to
check is not a real option. The only check a guest can trust is one she runs
herself.

Detector apps exist, but most of them look for magnetic fields or list Wi-Fi
devices, and lens-scan apps leave the judging to the user's eyes. None of
them say what they did *not* check.

## How it works

1. **Setup (once per phone).** A TV-remote test finds which camera can see
   infrared. A 3-second torch test measures how fast this phone's torch
   switches, and turns on slow flash if it needs to.
2. **Guided sweep.** The app walks you to the spots a camera would point at:
   bed, shower, mirror, then sockets and chargers at 0.5–1.5 m. The rotation
   sensor counts how much of each turn you have covered.
3. **Chamak (glint) detection.** Exposure is locked and the torch pulses in
   short bursts. Torch-off frames are subtracted from torch-on frames, sorted
   by the brightness they actually caught rather than by timing. A lens is a
   retro-reflector, so it shows up as a small point that blinks with the
   torch.
4. **Step-aside test.** When a glint has blinked enough times, the app asks
   you to move a hand-width to the side, then to raise the phone. A lens stays
   pinned to its object both times and keeps blinking. Glare from a shiny
   surface slides, and glare on a polished edge slides on one of the two moves.
   The motion sensor tells a real move from a turn of the phone: if the phone
   only turned or stayed still, the test does not count and nothing can lock.
5. **Verdict.** The app lists every check, what it found, and what it skipped
   and why. It never says "room safe".
6. **After a find.** Don't touch it, don't tell staff, step out. One tap opens
   the dialler with 112 or 181 filled in (it never dials by itself). The
   evidence folder and a drafted complaint can be shared through Android's
   share sheet.

### The lock rule

| Level | What it takes | What the screen says |
|---|---|---|
| **Locked** | blinks with the torch + point-sized + stays pinned on two moves in different directions | Lens found |
| **Confirmed** | Locked + infrared glow at the same spot, or a camera-like radio signal | Lens found and confirmed |
| **Lens-like** | some of the optical checks pass | Check by hand |
| **None** | too few checks pass | Not a lens, with the reason |

Radio hits and the lens model can raise confidence, but they **never lock a
camera on their own**.

---

## Innovation

- **Blink-and-pin instead of "look for a red dot".** The lock needs three
  independent optical signs: torch sync, point size, and parallax from the
  step-aside test. Each one rules out a different kind of false alarm.
- **Honest verdicts.** Every check is reported as ran, skipped or
  unavailable, with the reason. A partial match is shown as "check by hand"
  instead of being hidden or overclaimed.
- **Evidence that holds up.** Photos, the blink frames and the readings are
  SHA-256 hashed and signed with a hardware-backed Android Keystore key. A
  complaint is drafted in English and Hindi.

## Mobile relevance

The phone is the only device that has the torch right beside the lens,
plus a rotation sensor, a secure key store and an on-device accelerator,
all in one hand. BlinkBack uses all of them:

| Phone part | Used for |
|---|---|
| Camera2 with locked exposure | on/off frame pairs at 640×480 |
| Torch | the blink signal, strobed through the capture request |
| Rotation sensor (game rotation vector) | coverage of each turn, and a "too fast" warning |
| IR-sensitive camera (if any) | lights-off pass for night-vision LEDs |
| Wi-Fi / Bluetooth scan | camera setup hotspots and device names |
| Android Keystore | signing the evidence folder |
| GPU (LiteRT) | the lens model, with a CPU fallback |

## Feasibility

- Native Kotlin and Jetpack Compose. minSdk 29 (Android 10), so it runs on
  most phones in use in India.
- **498 unit tests** run on the computer. The vision code works on plain
  brightness arrays, so every rule is tested with made-up frames, and every
  screen is rendered in screenshot tests.
- Lens model: a conv net with about 3,700 weights, 18 KB as TFLite, run with LiteRT on the
  GPU. It currently learns from drawn examples (97.8% on held-out drawn
  patches) and is retrained on real crops from the kill-test. The verdict
  says which.
- The kill-test protocol and its pass bar are fixed in advance:
  [docs/kill-test.md](docs/kill-test.md).

## Impact

Free, offline, and usable by anyone with an Android phone: guests,
students, hostel wardens, PG residents and the police. The after-find flow
puts safety first (step out, call 112 or 181), and the signed evidence and
drafted complaint make it easier to file an FIR.

---

## Problem → feature map

| Problem | Feature |
|---|---|
| The person who planted it may be the staff | runs alone on your phone, no account, no internet |
| Glare looks like a lens | step-aside test: glare slides, a lens stays pinned |
| Users don't know where to look | guided spots with coverage meters |
| Apps overclaim "room safe" | every check listed with ran / skipped / why |
| Evidence gets questioned | hashed, hardware-signed evidence folder |
| What to do after a find | fixed safety steps, 112 / 181 dialler, complaint draft |
| Phones differ | torch self-test, IR check, GPU-or-CPU model |

## Test results

The kill-test runs on a Samsung Galaxy A23 against a hidden charger camera
and stand-in lenses, plus empty-room control runs. It has not been run yet;
when it is, every run will be listed.

Selected early runs on the phone, in a dimmed room, are shown below. In the
first two (19 December 2026) the phone was held still and there was no camera
to find. In the other two (20 December) a spare phone's rear camera stood in
for a hidden one. Distances are estimates:

| Run | Build | Result | What happened |
|---|---|---|---|
| run-001 | before the fix | **False lock** after 6.9 s | Shine on a varnished door passed the step-aside test because the phone never moved |
| run-002 | after the fix | No lock in over 60 s, 6 spots marked "check by hand" | With no movement the step-aside test is not judged, so nothing can lock |
| run-003 | after the fix | **Missed the lens**, 2 places marked "check by hand" | Spare phone well over 1 m away, next to a shiny cable and foil; it was often out of frame |
| run-004 | after the fix | **Lens locked** after 63 s, 4 other points marked "check by hand" | Spare phone about an arm's length away. The step-aside only counted once the phone really moved |

The fix: the object must shift at least 15 pixels between the two frames, or
the step-aside test does not count.

For run-004 we traced the lock point back into the saved evidence photo: it
lands on the glint of one of the spare phone's lenses, about 3 pixels off.
That is one lock at close range, not a success rate. The app has not yet been
tested against a real hidden camera.

---

<details>
<summary><b>Build it yourself, and the code map</b></summary>

## Build and run

```sh
./gradlew assembleDebug          # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # all unit and screenshot tests
```

JDK 17. The APK is built for arm64-v8a phones.

## Code map

| Package | Job |
|---|---|
| `camera/` | Camera2 session, torch strobe, frame grabbing, JPEG snapshots |
| `vision/` | on/off sorting, diff map, blob finding, blink tracking, step-aside, IR glow, lock rules |
| `sweep/` | spot planner, coverage from the rotation sensor, sweep log |
| `radio/` | Wi-Fi and Bluetooth snapshot, camera name and maker-code lists |
| `evidence/` | hashing, Keystore signing, English and Hindi complaint |
| `capability/` | IR check, torch self-test, lighting advice |
| `telemetry/` | fps, battery and temperature; the test-run CSV |
| `flow/` | wires it together: setup, sweep loop, lock flow, lens model, verdict |
| `ui/` | Compose screens: setup, sweep, verdict, after-find, test table |
| `ml/` | lens-model training script (TensorFlow → TFLite) |

</details>

## Limits

- A camera with no lens facing you (a card-only recorder) cannot blink
  back. It may still be flagged as lens-like, but it can be missed.
- Detection works best in a dimmed room. In bright light the app says so.
- The radio check only sees camera setup hotspots and Bluetooth names. A
  camera on the hotel's own Wi-Fi is invisible to it.
- The lens model only adds confidence. It is never the reason for a lock. It
  is trained on drawn examples so far, and it still mistakes some door shine
  for a lens.
- The step-aside test needs the phone's rotation sensor. Without one, spots
  stay at "check by hand".
- A very small round shiny thing, like a polished knob, can hold its glare in
  place on both moves and could still pass.
- The two-move test is new and has only been run in unit tests so far, not on
  the phone. The runs above are from before it.
- Shiny rooms can give several "check by hand" spots.
