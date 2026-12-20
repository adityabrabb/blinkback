"""Builds the demo video from real phone recordings: a caption panel on
the left, the recording on the right. Only the camera preview is
brightened (it is nearly black in a dimmed room), and the panel says so.
Usage: python build.py stills | python build.py film"""
import json
import subprocess
import sys
from pathlib import Path

import cv2
import numpy as np
import soundfile as sf
from playwright.sync_api import sync_playwright

HERE = Path(__file__).parent
TEAM = HERE.parent / 'team'
WORK = TEAM / 'work' / 'demo'
sys.path.insert(0, str(TEAM))
import render as team  # noqa: E402  (score() is shared with the team film)

FPS, PHONE_W, PHONE_H, PHONE_X, PHONE_Y = 30, 450, 1000, 1330, 40
LEAD, GAP = 0.25, 0.5
SWEEP, REPORT = 'lens2-raw.mp4', 'verdict-raw.mp4'   # previous design
ROOM = 'room-sweep.mp4'                              # new design
SWEEP_END = 67.25     # second the sweep screen gives way to the report
# Per line: heading, tag, recording, from second, to second, least length.
OLD = 'LENS TEST, PREVIOUS DESIGN'
SCENES = [
    ('Your room,<br><i>drawn.</i>', 'NEW DESIGN', ROOM, 0, 3.6, 0),
    ('The torch<br><i>blinks.</i>', 'NEW DESIGN', ROOM, 8, 8, 0),
    ('Lens-like is<br><i>not enough.</i>', OLD + ', SPED UP', SWEEP, 0, 55, 0),
    ('Step aside.<br><i>Locked.</i>', OLD, SWEEP, 55, 69.4, 14.4),
    ('', 'EVIDENCE PHOTO, ENLARGED', SWEEP, 69.3, 69.4, 0),
    ('It shows<br>its <i>working.</i>', OLD, REPORT, 0, 11.4, 11.4),
    ('Then, what<br>to <i>do.</i>', 'NEW DESIGN', 'after', 0, 0, 0),
    ('Not done<br><i>yet.</i>', 'WHAT IS STILL MISSING', 'home', 0, 0, 0),
]
SAY = {'one one two': '112', 'one eight one': '181'}
CSS = '''@font-face{font-family:Nu;src:url(FONT/nunito.ttf);
font-weight:200 1000}*{margin:0;box-sizing:border-box}
body{width:1920px;height:1080px;background:#FBF4EC;color:#33302E;
font-family:Nu;overflow:hidden}h1{position:absolute;left:100px;top:200px;
font:800 132px/1.08 Nu;letter-spacing:-2px}i{font-style:normal;
color:#B93525}.k{position:absolute;left:100px;top:96px;font:800 28px Nu;
letter-spacing:1px;color:#35705F}p{position:absolute;left:100px;
bottom:130px;width:1100px;font:600 38px/1.4 Nu}.n{position:absolute;
left:100px;bottom:56px;font:600 24px Nu;color:#6B5F57}.b{
position:absolute;left:1316px;top:26px;width:478px;height:1028px;
background:#33302E;border-radius:40px}img{position:absolute;left:100px;
top:150px;height:560px;border-radius:24px}'''


def timings():
    """Start, length and caption of each scene."""
    out, t = [], 0.0
    for i, line in enumerate(json.loads((HERE / 'lines.json').read_text())):
        for a, b in SAY.items():
            line = line.replace(a, b)
        voice = sf.info(WORK / f'vo/{i}.wav').duration + LEAD + GAP
        out.append(dict(start=t, dur=max(voice, SCENES[i][5]), cap=line))
        t += out[-1]['dur']
    out[-1]['dur'] += 2
    return out, t + 2


def panels(lines):
    """Draws the still left-hand panel of every scene."""
    css = CSS.replace('FONT', (TEAM / 'work').as_uri())
    result = []
    with sync_playwright() as p:
        page = p.chromium.launch(channel='msedge').new_page(
            viewport=dict(width=1920, height=1080))
        for i, line in enumerate(lines):
            head, tag = SCENES[i][:2]
            art = '' if head else '<img src="lock.png">'
            note = ('Camera preview brightened for this video'
                    if 1 <= i < 4 else 'BlinkBack prototype, 20 Dec 2026')
            html = (f'<style>{css}</style><div class=b></div><div class=k>'
                    f'{tag}</div><h1>{head}</h1>{art}<p>{line["cap"]}</p>'
                    f'<div class=n>{note}</div>')
            (WORK / 'panel.html').write_text(html, encoding='utf-8')
            page.goto((WORK / 'panel.html').as_uri())
            page.evaluate('document.fonts.ready')
            png = np.frombuffer(page.screenshot(), np.uint8)
            result.append(cv2.imdecode(png, cv2.IMREAD_COLOR))
    return result


def brighten_room(frame):
    """The same, for the new design: full width, down to the sheet."""
    frame = frame.copy()
    box = frame[100:944, :712] / 255.0
    frame[100:944, :712] = np.clip(box ** 0.45 * 350, 0, 255)
    return frame


def brighten(frame):
    """Brightens the camera preview only; other pixels are untouched."""
    margin = frame[700, 3].astype(int)
    tall = abs(frame[945, 40:680].astype(int) - margin).sum(1).mean() > 12
    x0, x1, y1 = (14, 702, 964) if tall else (30, 690, 925)
    box = frame[109:y1, x0:x1] / 255.0
    frame = frame.copy()
    frame[109:y1, x0:x1] = np.clip(box ** 0.45 * 350, 0, 255)
    return frame


class Clip:
    """Reads a recording forward, giving the frame shown at a time."""

    def __init__(self, name):
        self.cap = cv2.VideoCapture(str(TEAM / 'work' / name))
        self.frame, self.at = self.cap.read()[1], 0.0

    def seek(self, second):
        """The last frame at or before the given second."""
        while self.at < second:
            ok, frame = self.cap.read()
            if not ok:
                break
            self.frame = frame
            self.at = self.cap.get(cv2.CAP_PROP_POS_MSEC) / 1000
        return self.frame


def frames(lines, shots):
    """Yields (scene, scene time, finished frame) for the whole film."""
    clips = {n: Clip(n) for n in (SWEEP, REPORT, ROOM)}
    after = [cv2.imread(str(TEAM / f'work/room-a{k}.png')) for k in (1, 2)]
    for i, line in enumerate(lines):
        _, _, name, a, b, _ = SCENES[i]
        if i == 1:                     # real time
            b = a + line['dur']
        for f in range(round(line['dur'] * FPS)):
            u = f / FPS / line['dur']
            if i == 0 and f == 0:
                home = clips[ROOM].seek(0).copy()
            if name == 'home':
                phone = home
            elif name == 'after':
                phone = after[int(i == 6 and u > 0.55)]
            else:
                at = a + (b - a) * u
                phone = clips[name].seek(at)
                if name == SWEEP and at < SWEEP_END:
                    phone = brighten(phone)
                if i == 1:
                    phone = brighten_room(phone)
            out = shots[i].copy()
            small = cv2.resize(phone, (PHONE_W, PHONE_H),
                               interpolation=cv2.INTER_AREA)
            out[PHONE_Y:PHONE_Y + PHONE_H, PHONE_X:PHONE_X + PHONE_W] = small
            yield i, u, out


def main(mode):
    """Writes check stills, or the finished film."""
    lines, total = timings()
    print('total', round(total, 1))
    shots = panels(lines)
    if mode == 'stills':
        last = {}
        for i, u, out in frames(lines, shots):
            part = int(u > 0.3) + int(u > 0.85)
            if part and (i, part) not in last:
                last[i, part] = cv2.resize(out, (960, 540))
        rows = [np.hstack([last[i + k, p] for k in (0, 1) for p in (1, 2)])
                for i in range(0, len(lines), 2)]
        cv2.imwrite(str(WORK / 'sheet.png'), np.vstack(rows))
        return
    team.WORK = WORK
    team.score(lines, total)
    out = HERE / 'blinkback-demo.mp4'
    enc = subprocess.Popen(
        ['ffmpeg', '-v', 'error', '-y', '-f', 'rawvideo', '-pix_fmt',
         'bgr24', '-s', '1920x1080', '-r', str(FPS), '-i', '-', '-i',
         str(WORK / 'mix.wav'), '-c:v', 'libx264', '-crf', '20', '-preset',
         'fast', '-pix_fmt', 'yuv420p', '-af', 'loudnorm=I=-15:TP=-1.5',
         '-ar', '48000', '-c:a', 'aac', '-b:a', '192k', '-shortest',
         '-movflags', '+faststart', str(out)], stdin=subprocess.PIPE)
    for _, _, frame in frames(lines, shots):
        enc.stdin.write(frame.tobytes())
    enc.stdin.close()
    print('encoder exit', enc.wait())


if __name__ == '__main__':
    main(sys.argv[1])
