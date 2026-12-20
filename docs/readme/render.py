"""Draws the README pictures from the app's own screens and colours.
Usage: python docs/readme/render.py"""
from pathlib import Path

from PIL import Image
from playwright.sync_api import sync_playwright

HERE = Path(__file__).parent
ROOT = HERE.parent.parent
FONT = (ROOT / 'app/src/main/res/font/nunito.ttf').as_uri()
SHEET = ROOT / 'design/ui-final-screens.png'
# Left edge of each screen on the sheet; all share one top and size.
SCREEN_X, SCREEN_Y, SCREEN_W, SCREEN_H = (16, 572, 1128, 1684), 16, 540, 1200
CSS = f'''@font-face{{font-family:Nu;src:url({FONT});font-weight:200 1000}}
*{{margin:0;box-sizing:border-box}}body{{width:1600px;background:#FBF4EC;
color:#33302E;font-family:Nu;overflow:hidden;position:relative}}
b{{color:#B93525}}img{{display:block}}'''
HERO = '''<style>body{height:760px;background:#BDD3CD}
h1{position:absolute;left:100px;top:150px;font:900 150px/1 Nu;
letter-spacing:-5px}p{position:absolute;left:106px;top:338px;width:720px;
font:700 46px/1.25 Nu}.s{position:absolute;left:106px;top:510px;
width:660px;font:600 28px/1.45 Nu;color:#4a4641}
img{position:absolute;right:110px;top:70px;width:540px;
border:12px solid #33302E;border-radius:56px}</style>
<h1>BlinkBack</h1><p>Your torch blinks.<br>A hidden lens <b>blinks back.</b></p>
<div class=s>Check a hotel room, PG or trial room for hidden cameras
with just your phone. Nothing leaves it.</div><img src="s0.png">'''
SCREENS = '''<style>body{height:960px;padding:60px 50px;display:flex;
gap:36px}figure{width:348px}img{width:348px;border:8px solid #33302E;
border-radius:36px}figcaption{font:800 25px/1.3 Nu;padding:20px 6px 0}
</style>''' + ''.join(
    f'<figure><img src="s{i}.png"><figcaption>{t}</figcaption></figure>'
    for i, t in enumerate(('See every place to check', 'Sweep it, guided',
                           'Get a clear answer', 'Know what to do')))
TEST = '''<style>body{height:620px;background:#211D1A;color:#FBF4EC}
img{height:620px}p{position:absolute;left:860px;top:150px;width:640px;
font:800 50px/1.2 Nu}.s{position:absolute;left:862px;top:390px;width:600px;
font:600 27px/1.5 Nu;color:#d2c5b8}</style>
<img src="LOCK"><p>This dot is a phone camera, shining back at the torch.</p>
<div class=s>From a real test on 20 December. The ring is where BlinkBack
locked. Brightened and enlarged.</div>'''.replace('LOCK', (
    ROOT / 'video/team/work/demo/lock.png').as_uri())


def main():
    """Cuts the four screens out of the sheet, then draws each picture."""
    sheet = Image.open(SHEET)
    for i, x in enumerate(SCREEN_X):
        sheet.crop((x, SCREEN_Y, x + SCREEN_W, SCREEN_Y + SCREEN_H)).save(
            HERE / f's{i}.png')
    with sync_playwright() as p:
        page = p.chromium.launch(channel='msedge').new_page(
            viewport=dict(width=1600, height=760))
        for name, body in (('hero', HERO), ('screens', SCREENS),
                           ('test', TEST)):
            draft = HERE / 'draft.html'
            draft.write_text(f'<meta charset=utf-8><style>{CSS}</style>'
                             f'<body>{body}', encoding='utf-8')
            page.goto(draft.as_uri())
            page.evaluate('document.fonts.ready')
            page.locator('body').screenshot(path=str(HERE / f'{name}.png'))
    for part in [draft, *(HERE / f's{i}.png' for i in range(4))]:
        part.unlink()


if __name__ == '__main__':
    main()
