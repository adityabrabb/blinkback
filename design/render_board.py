"""Render a design board HTML (default ui-options.html) to a full-page PNG."""
import asyncio, pathlib
from playwright.async_api import async_playwright
HERE = pathlib.Path(__file__).parent
import sys
NAME = sys.argv[1] if len(sys.argv) > 1 else 'ui-options.html'
async def main():
    async with async_playwright() as p:
        b = await p.chromium.launch(channel='msedge')
        page = await b.new_page(viewport={'width': 1920, 'height': 1200})
        await page.goto((HERE / NAME).as_uri(), wait_until='networkidle')
        await page.evaluate('document.fonts.ready')
        await page.wait_for_timeout(500)
        await page.screenshot(path=str(HERE / NAME.replace('.html', '.png')), full_page=True)
        await b.close()
asyncio.run(main())
