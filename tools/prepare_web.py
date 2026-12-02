#!/usr/bin/env python3
"""Copy the web app (web/) into the Android app's assets (app/src/main/assets/www/).

- admin.html (the weekly price editor) stays out of the app.
- If tools/fetch_fonts.py downloaded Vazirmatn, the Google Fonts links are swapped for the local copy.
Run before every Android build (the GitHub workflow does this for you)."""
import os
import re
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
SRC = os.path.join(ROOT, "web")
DST = os.path.join(ROOT, "app", "src", "main", "assets", "www")
FONTS = os.path.join(ROOT, "build", "fonts")
SKIP = {"admin.html"}

GOOGLE_LINKS = re.compile(r'[ \t]*<link[^>]+fonts\.(?:googleapis|gstatic)\.com[^>]*>\n?')
LOCAL_LINK = '<link rel="stylesheet" href="fonts/vazirmatn.css">\n'


def main():
    if os.path.isdir(DST):
        shutil.rmtree(DST)
    os.makedirs(DST)
    for dirpath, _, files in os.walk(SRC):
        rel = os.path.relpath(dirpath, SRC)
        for name in files:
            if rel == "." and name in SKIP:
                continue
            os.makedirs(os.path.join(DST, rel), exist_ok=True)
            shutil.copy2(os.path.join(dirpath, name), os.path.join(DST, rel, name))

    local = os.path.isfile(os.path.join(FONTS, "vazirmatn.css"))
    if local:
        shutil.copytree(FONTS, os.path.join(DST, "fonts"))
    for name in os.listdir(DST):
        if not name.endswith(".html"):
            continue
        p = os.path.join(DST, name)
        with open(p, encoding="utf-8") as f:
            html = f.read()
        if local and GOOGLE_LINKS.search(html):
            first = True

            def swap(_m):
                nonlocal first
                out = LOCAL_LINK if first else ""
                first = False
                return out

            html = GOOGLE_LINKS.sub(swap, html)
        with open(p, "w", encoding="utf-8") as f:
            f.write(html)

    count = sum(len(f) for _, _, f in os.walk(DST))
    print("web: %d files copied to assets/www (%s font)" % (count, "local" if local else "online"))


if __name__ == "__main__":
    main()
