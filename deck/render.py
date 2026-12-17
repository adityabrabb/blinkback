"""Render deck.html: one PNG per slide, a contact sheet, and deck.pdf."""
import asyncio, pathlib
from playwright.async_api import async_playwright

HERE = pathlib.Path(__file__).parent
OUT = HERE / 'out'

async def main():
    OUT.mkdir(exist_ok=True)
    async with async_playwright() as p:
        b = await p.chromium.launch(channel='msedge')
        page = await b.new_page(viewport={'width': 1920, 'height': 1080})
        await page.goto((HERE / 'deck.html').as_uri(), wait_until='networkidle')
        await page.evaluate('document.fonts.ready')
        await page.wait_for_timeout(600)
        slides = await page.query_selector_all('.slide')
        for i, s in enumerate(slides, 1):
            await s.screenshot(path=str(OUT / f'slide-{i:02d}.png'))
        await page.add_style_tag(content='body{background:none}.slide{margin:0}')
        await page.pdf(path=str(HERE / 'blinkback-deck.pdf'), width='1920px',
                       height='1080px', print_background=True)
        # contact sheet
        imgs = ''.join(f'<img src="slide-{i:02d}.png">' for i in range(1, len(slides) + 1))
        sheet = OUT / 'sheet.html'
        sheet.write_text('<style>body{margin:0;background:#888;display:grid;grid-template-columns:repeat(5,384px);gap:8px;padding:8px}img{width:384px}</style>' + imgs)
        await page.set_viewport_size({'width': 1968, 'height': 470})
        await page.goto(sheet.as_uri())
        await page.wait_for_timeout(300)
        await page.screenshot(path=str(OUT / 'sheet.png'), full_page=True)
        await b.close()
        print(len(slides), 'slides')
    small_pdf(len(slides))


def small_pdf(n, quality=85):
    """Upload-size PDF: each slide PNG as a 1920x1080 JPEG on a 960x540 page."""
    import io
    import pymupdf
    from PIL import Image
    doc = pymupdf.open()
    for i in range(1, n + 1):
        buf = io.BytesIO()
        Image.open(OUT / f'slide-{i:02d}.png').convert('RGB').save(buf, 'JPEG', quality=quality)
        page = doc.new_page(width=960, height=540)
        page.insert_image(page.rect, stream=buf.getvalue())
    doc.save(HERE / 'blinkback-deck-small.pdf', garbage=4, deflate=True)
    doc.close()

asyncio.run(main())
