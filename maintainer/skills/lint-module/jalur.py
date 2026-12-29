#!/usr/bin/env python3
"""Membaca jalur.md dan memeriksanya terhadap modul yang dilacak git. Keluar dengan kode 1 bila ada masalah."""
import re, subprocess, sys
from pathlib import Path

R = Path(__file__).resolve().parents[3]
PHASE = re.compile(r'^## Fase (\d+): (.+?)\s*$')
LEVELS = ('core', 'intermediate', 'advanced')
ENTRY = re.compile(r'^- (core|intermediate|advanced) `([a-z0-9-]+)`')
PLANNED = re.compile(r'^- rencana (core|intermediate|advanced) `([a-z0-9-]+)` (.+?)\s*$')


def modules():
    files = subprocess.run(['git', 'ls-files', 'modules/*/index.md'], cwd=R, capture_output=True, text=True, check=True).stdout.split()
    found = {}
    for name in files:
        text = (R / name).read_text()

        def field(key):
            match = re.search(rf'^{key}:[ \t]*(.*?)(?:[ \t]+#.*)?$', text, re.M)
            return match.group(1).strip().strip('"') if match else ''

        found[field('id')] = {'title': field('title'), 'folder': Path(name).parent,
                              'prereqs': re.findall(r'[a-z0-9-]+', field('prereqs'))}
    return found


def load():
    """Kembalikan (fase, modul, daftar masalah)."""
    mods, phases, problems, order = modules(), [], [], {}
    for line in (R / 'jalur.md').read_text().splitlines():
        if match := PHASE.match(line):
            phases.append({'id': match[1], 'name': match[2], 'items': []})
        elif match := ENTRY.match(line):
            label, mid = match.groups()
            if not phases or mid in order or mid not in mods:
                problems.append(f'{mid}: ' + ('tercantum dua kali' if mid in order else 'modul tidak ada'))
                continue
            order[mid] = (len(order) + 1, label)
            phases[-1]['items'].append({'id': mid, 'label': label, 'number': len(order)})
        elif phases and line.startswith('- ') and not PLANNED.match(line):
            problems.append(f'baris tidak dikenali: {line}')
    problems += [f'{mid}: belum masuk jalur.md' for mid in mods if mid not in order]
    for mid, (position, label) in order.items():
        for need in mods[mid]['prereqs']:
            if need not in order:
                problems.append(f'{mid}: prasyarat {need} tidak ada di jalur')
            elif order[need][0] > position:
                problems.append(f'{mid}: prasyarat {need} berada di urutan sesudahnya')
            elif LEVELS.index(order[need][1]) > LEVELS.index(label):
                problems.append(f'{mid} ({label}): prasyaratnya {need} berlevel lebih tinggi ({order[need][1]})')
    return phases, mods, problems


if __name__ == '__main__':
    phases, mods, problems = load()
    if problems:
        sys.exit('\n'.join('FAIL ' + p for p in problems))
    print(f'ok    jalur.md: {len(mods)} modul dalam {len(phases)} fase')
