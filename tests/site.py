"""Local Chromium smoke tests. No outside requests or real accounts."""
from pathlib import Path
from playwright.sync_api import sync_playwright
from shutil import which

root = Path(__file__).resolve().parents[1] / 'web'
with sync_playwright() as playwright:
    browser = playwright.chromium.launch(executable_path=which('chromium'))
    for width in (320, 360, 412, 768, 1440):
        page = browser.new_page(viewport={'width': width, 'height': 820}, reduced_motion='reduce')
        errors = []
        page.on('pageerror', lambda error: errors.append(str(error)))
        def local_asset(route):
            asset = root / route.request.url.partition('?')[0].split('/')[-1]
            if asset.is_file() and asset.parent == root:
                route.fulfill(path=asset)
            else:
                route.abort()
        page.route('**/*', local_asset)
        for name in ('index', 'privacy', 'terms', 'oauth-callback'):
            page.goto('http://localhost/' + name + '.html')
            assert page.locator('h1').is_visible()
            assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'), (name, width)
            if name in ('index','privacy','terms'):
                assert 'socialwhispercontact@gmail.com' in page.locator('body').inner_text()
            if name == 'index':
                for url in ('https://facebook.com/SocialWhisperOfficial',
                            'https://www.youtube.com/@SocialWhisper_Official',
                            'https://www.instagram.com/social__whisper',
                            'mailto:socialwhispercontact@gmail.com'):
                    scope = 'footer nav ' if url.startswith('https:') else ''
                    link = page.locator(f'{scope}a[href="{url}"]')
                    assert link.is_visible(), url
                    if scope:
                        assert link.bounding_box()['width'] >= 48
                        link.click(trial=True)
                assert page.locator('img').evaluate('el=>el.naturalWidth>0')
                page.locator('.cta').click()
                assert page.url.endswith('#guide')
                page.go_back()
                assert page.url.endswith('index.html')
                page.locator('#language').click()
                assert page.locator('html').get_attribute('lang') == 'hi'
                assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
                page.locator('summary').first.click()
                assert page.locator('details p').first.is_visible()
                page.locator('#language').click()
                assert page.locator('h1').inner_text() == 'One line at a time.'
                for link in ('privacy', 'terms'):
                    page.locator(f'footer [href="{link}.html"]').click()
                    assert page.url.endswith(link + '.html')
                    page.locator('header [href="index.html"]').last.click()
                    assert page.url.endswith('index.html')
            if name == 'oauth-callback':
                assert page.locator('#open').is_hidden()
                page.goto('http://localhost/oauth-callback.html?state=test')
                assert page.locator('#open').is_hidden()
                assert 'did not finish' in page.locator('#msg').inner_text()
                assert '?' not in page.url
        assert not errors, errors
        page.close()
        print('Passed', width)
    browser.close()
