#!/usr/bin/env python3
"""Mengirim banyak request sekaligus, bergantian ke instance A dan B.

  python3 tembak.py <nama-user> [jumlah]
"""
import sys
import urllib.error
import urllib.request
from collections import Counter
from concurrent.futures import ThreadPoolExecutor

PORT = (58950, 58951)


def kirim(i):
    req = urllib.request.Request(f"http://localhost:{PORT[i % 2]}/api/katalog", headers={"X-User": sys.argv[1]})
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            return r.status
    except urllib.error.HTTPError as e:
        return e.code
    except OSError:
        return "gagal"


if len(sys.argv) < 2:
    sys.exit("pakai: python3 tembak.py <nama-user> [jumlah]")
jumlah = int(sys.argv[2]) if len(sys.argv) > 2 else 50
with ThreadPoolExecutor(max_workers=jumlah) as pool:
    hasil = Counter(pool.map(kirim, range(jumlah)))
lain = {k: v for k, v in hasil.items() if k not in (200, 429)}
print(f"lolos={hasil[200]} ditolak={hasil[429]}" + (f" lain={lain}" if lain else ""))
