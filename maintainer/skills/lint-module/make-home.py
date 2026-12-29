#!/usr/bin/env python3
"""Membuat index.html dari jalur.md: navigasi di atas, halaman materi asli dimuat di frame (tanpa duplikasi isi)."""
import html, json, re, sys
from pathlib import Path
from jalur import R, load

phases, modules, problems, levels = load()
if problems:
    sys.exit('\n'.join('FAIL ' + p for p in problems))


def title(page):
    found = re.search(r'<h1[^>]*>(.*?)</h1>', page.read_text(), re.S)
    return html.unescape(re.sub(r'<[^>]+>', '', found.group(1))).strip() if found else page.stem


data, count = [], 0
for phase in phases:
    cards = []
    for item in phase['items']:
        module = modules[item['id']]
        pages = sorted((R / module['folder'] / 'pages').glob('k*.html'), key=lambda p: int(re.match(r'k(\d+)', p.stem)[1]))
        count += len(pages)
        cards.append({**item, 'title': module['title'], 'pages': [
            {'key': f"{item['id']}/{p.stem.split('-')[0]}", 'title': title(p), 'src': p.relative_to(R).as_posix(),
             'level': levels.get(f"{item['id']}/{p.stem.split('-')[0]}", item['label'])} for p in pages]})
    if cards:
        data.append({'id': phase['id'], 'name': phase['name'], 'modules': cards})

template = (Path(__file__).parent / 'home-template.html').read_text()
(R / 'index.html').write_text(template.replace('/*DATA*/[]', json.dumps(data, ensure_ascii=False).replace('</', '<\\/')))
print(f'index.html: {len(modules)} modul, {count} halaman')
