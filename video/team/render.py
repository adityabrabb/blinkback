"""Builds the team film: timings from the narration, a small score in
D minor, browser frames of film.html, then one MP4.
Usage: python render.py stills | python render.py film"""
import json, math, subprocess, sys
from pathlib import Path

import numpy as np
import soundfile as sf
from playwright.sync_api import sync_playwright

HERE = Path(__file__).parent
WORK = HERE / 'work'
FPS, SR, LEAD, GAP, TAIL = 30, 48000, 0.25, 0.45, 2.2
# Scene shown for each narration line.
SCENES = [0, 1, 2, 3, 10, 4, 5, 6, 7, 8, 9]
SAY = {"P G's": 'PGs', 'A I ': 'AI ', 'one one two': '112'}


def timings():
    """Start, length and caption of each narration line."""
    out, t = [], 0.0
    for i, line in enumerate(json.loads((HERE / 'lines.json').read_text())):
        for a, b in SAY.items():
            line = line.replace(a, b)
        voice = sf.info(WORK / f'vo/{i}.wav').duration
        out.append(dict(start=t, dur=voice + LEAD + GAP, cap=line,
                        sc=SCENES[i]))
        t += out[-1]['dur']
    out[-1]['dur'] += TAIL
    return out, t + TAIL


def note(midi, secs, attack=0.01, decay=3.0):
    """One soft sine note with a quiet octave."""
    t = np.arange(int(secs * SR)) / SR
    f = 440 * 2 ** ((midi - 69) / 12)
    body = np.sin(2 * np.pi * f * t) + 0.25 * np.sin(4 * np.pi * f * t)
    return body * np.minimum(t / attack, 1) * np.exp(-decay * t / secs)


def add(mix, sound, at, gain):
    """Side effect: adds a sound into the mix at a time."""
    i = int(at * SR)
    n = min(len(sound), len(mix) - i)
    if n > 0:
        mix[i:i + n] += gain * sound[:n]


def score(lines, total):
    """Music and effects, ducked under the voice, then the voice."""
    music = np.zeros(int(total * SR))
    chords = [(38, 53, 57), (34, 50, 58), (41, 53, 60), (36, 52, 55)]
    beat = 0.6
    for b in range(int(total / beat)):
        c = chords[(b // 8) % 4]
        if b % 8 == 0:
            for m in c:
                add(music, note(m, 5.4, 0.9, 1.2), b * beat, 0.10)
        if b % 2 == 0:
            add(music, note(c[0], 0.9, 0.008, 5), b * beat, 0.20)
        add(music, note(c[1 + b % 2] + 12, 0.5, 0.005, 6), b * beat, 0.05)
    voice = np.zeros_like(music)
    for i, l in enumerate(lines):
        a, rate = sf.read(WORK / f'vo/{i}.wav')
        n = int(len(a) * SR / rate)
        a = np.interp(np.arange(n) * rate / SR, np.arange(len(a)), a)
        add(voice, a, l['start'] + LEAD, 1.0)
        if i:
            add(music, note(74, 0.5, 0.004, 7), l['start'], 0.10)
    env = np.convolve(np.abs(voice), np.ones(9600) / 9600, 'same')
    music *= 1 - 0.5 * np.clip(env * 12, 0, 1)
    fade = np.minimum(1, (total - np.arange(len(music)) / SR) / 2)
    mix = voice * 0.9 + music * fade * 0.8
    sf.write(WORK / 'mix.wav', mix / max(1, np.abs(mix).max() / 0.95), SR)


def page_html():
    """film.html with the commit list and clip length filled in."""
    log = subprocess.run(['git', 'log', '--format=%h  %s'], cwd=HERE,
                         capture_output=True, text=True, encoding='utf-8')
    commits = [c[:40].replace('<', '') for c in log.stdout.splitlines()]
    clip = len(list((WORK / 'clip').glob('*.jpg')))
    html = (HERE / 'film.html').read_text(encoding='utf-8')
    html = html.replace('__COMMITS__', json.dumps(commits))
    path = HERE / 'film.built.html'
    path.write_text(html.replace('__NCLIP__', str(clip)), encoding='utf-8')
    return path


def main(mode):
    lines, total = timings()
    print('total', round(total, 2))
    with sync_playwright() as p:
        page = p.chromium.launch(channel='msedge').new_page(
            viewport=dict(width=1920, height=1080))
        page.on('pageerror', lambda e: print('PAGE ERROR', e))
        page.goto(page_html().as_uri())
        page.evaluate('t => boot(t)', lines)
        if mode == 'stills':
            for i, l in enumerate(lines):
                for j, part in enumerate((0.35, 0.9)):
                    page.evaluate('t=>seek(t)', l['start'] + l['dur'] * part)
                    page.screenshot(path=WORK / f'still_{i}_{j}.png')
            return
        score(lines, total)
        out = HERE / 'blinkback-team-film.mp4'
        enc = subprocess.Popen(
            ['ffmpeg', '-v', 'error', '-y', '-f', 'image2pipe', '-c:v', 'mjpeg',
             '-r', str(FPS), '-i', '-', '-i', str(WORK / 'mix.wav'), '-c:v',
             'libx264', '-crf', '19', '-preset', 'fast', '-pix_fmt', 'yuv420p',
             '-af', 'loudnorm=I=-15:TP=-1.5', '-ar', '48000', '-c:a', 'aac',
             '-b:a', '192k', '-shortest', '-movflags', '+faststart', str(out)],
            stdin=subprocess.PIPE)
        for f in range(math.ceil(total * FPS)):
            # Frame 0 is the poster: the settled hook.
            page.evaluate('t => seek(t)', 2.8 if f == 0 else f / FPS)
            enc.stdin.write(page.screenshot(type='jpeg', quality=93))
        enc.stdin.close()
        print('encoder exit', enc.wait())


if __name__ == '__main__':
    main(sys.argv[1])
