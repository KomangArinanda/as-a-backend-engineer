#!/usr/bin/env python3
"""Membuat home.html: navigasi di atas, halaman materi asli dimuat di frame (tanpa duplikasi isi)."""
import html, json, re, subprocess
from pathlib import Path

R = Path(__file__).resolve().parents[3]
TRACKS = {'0': 'Dasar', '1': 'Build tool', '2': 'Java', '3': 'Database', '4': 'Spring Boot', '5': 'Testing',
          '6': 'Siap produksi', '7': 'Kafka', '8': 'Traffic dan API', '9': 'Data store', '10': 'Arsitektur'}

# Hanya halaman yang sudah masuk index git, supaya modul yang masih ditulis tidak ikut.
files = subprocess.run(['git', 'ls-files', 'modules/*/pages/*.html'], cwd=R, capture_output=True, text=True, check=True).stdout.split()


def natural(text):
    return [int(x) if x.isdigit() else x for x in re.split(r'(\d+)', text)]


def first(pattern, text, fallback):
    found = re.search(pattern, text, re.S | re.M)
    return html.unescape(re.sub(r'<[^>]+>', '', found.group(1))).strip().strip('"') if found else fallback


modules = {}
for path in sorted(files, key=natural):
    page = R / path
    folder = page.parent.parent
    index = (folder / 'index.md').read_text()
    mid = first(r'^id:\s*(.+?)\s*(?:#.*)?$', index, folder.name)
    module = modules.setdefault(mid, {'id': mid, 'title': first(r'^title:\s*(.+?)\s*$', index, folder.name), 'pages': []})
    module['pages'].append({'key': f'{mid}/{page.stem.split("-")[0]}', 'title': first(r'<h1[^>]*>(.*?)</h1>', page.read_text(), page.stem), 'src': path})

tracks = []
for track, name in TRACKS.items():
    found = [m for mid, m in modules.items() if mid.split('-')[0] == track]
    if found:
        tracks.append({'id': track, 'name': name, 'modules': sorted(found, key=lambda m: natural(m['id']))})

data = json.dumps(tracks, ensure_ascii=False).replace('</', '<\\/')
template = (Path(__file__).parent / 'home-template.html').read_text()
(R / 'home.html').write_text(template.replace('/*DATA*/[]', data))
print(f'home.html: {len(modules)} modul, {len(files)} halaman')
