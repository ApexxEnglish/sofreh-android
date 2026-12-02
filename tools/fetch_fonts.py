#!/usr/bin/env python3
"""Download the Vazirmatn font (SIL Open Font License) from Google Fonts into build/fonts/,
so the app has its font offline and never depends on Google being reachable in Iran.
If the download fails the build still works: the app then loads the font online, or falls back to the phone's font."""
import os
import re
import sys
import urllib.request

CSS_URL = "https://fonts.googleapis.com/css2?family=Vazirmatn:wght@400;500;700&display=swap"
UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
OUT = os.path.join(os.path.dirname(__file__), "..", "build", "fonts")


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=30) as r:
        return r.read()


def main():
    try:
        css = get(CSS_URL).decode("utf-8")
        urls = re.findall(r"url\((https://fonts\.gstatic\.com/[^)]+)\)", css)
        if not urls:
            raise RuntimeError("no font files in the CSS")
        os.makedirs(OUT, exist_ok=True)
        names = {}
        for u in urls:
            if u in names:
                continue
            name = "vazirmatn-%d.woff2" % (len(names) + 1)
            with open(os.path.join(OUT, name), "wb") as f:
                f.write(get(u))
            names[u] = name
        for u, n in names.items():
            css = css.replace(u, n)
        with open(os.path.join(OUT, "vazirmatn.css"), "w", encoding="utf-8") as f:
            f.write(css)
        print("fonts: %d files saved" % len(names))
    except Exception as e:  # never fail the build over the font
        print("fonts: download failed (%s); the app will use the online font" % e, file=sys.stderr)


if __name__ == "__main__":
    main()
