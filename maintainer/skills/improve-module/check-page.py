#!/usr/bin/env python3
"""Cek kelengkapan halaman konsep template v2. Pakai: check-page.py <halaman.html> ..."""
import re, sys

bad = 0
for path in sys.argv[1:]:
    t = open(path, encoding="utf-8").read()
    m = re.search(r"<main>(.*?)</main>", t, re.S)
    body = m.group(1) if m else ""
    heads = re.findall(r"<h2([^>]*)>(.*?)</h2>", body, re.S)
    words = len(re.sub(r"<[^>]+>", " ", body).split())
    bots = body.count('class="bot"')
    checks = {
        "template v2": 'name="idp-template" content="v2"' in t,
        "minimal 800 kata (sekarang %d)" % words: words >= 800,
        "section Cerita, Istilah baru, Rangkuman": all(any(x.startswith(n) for _, x in heads) for n in ("Cerita", "Istilah baru", "Rangkuman")),
        "section Studi kasus": any(x.startswith("Studi kasus") for _, x in heads),
        "ada kuis tebak dulu": 'class="quiz"' in body,
        "nasihat Bit 1-5 (sekarang %d)" % bots: 1 <= bots <= 5,
        "semua <h2> punya data-pip": bool(heads) and all("data-pip=" in a for a, _ in heads),
    }
    fails = [k for k, ok in checks.items() if not ok]
    bad += bool(fails)
    print(("FAIL " if fails else "ok   ") + path)
    for f in fails:
        print("     - " + f)
sys.exit(1 if bad else 0)
