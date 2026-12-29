#!/usr/bin/env python3
"""Ukur latency GET /api/produk/{id}. Contoh: python3 ukur.py --jumlah 400 --paralel 10"""
import argparse, os, random, time, urllib.request
from concurrent.futures import ThreadPoolExecutor

ap = argparse.ArgumentParser()
ap.add_argument("--jumlah", type=int, default=400, help="jumlah request")
ap.add_argument("--paralel", type=int, default=10, help="request serentak")
ap.add_argument("--produk", type=int, default=20, help="produk yang diminta: id 1 sampai N")
a = ap.parse_args()
base = f"http://localhost:{os.environ.get('APP_PORT', '58920')}/api/produk/"
acak = random.Random(1)
ids = [acak.randint(1, a.produk) for _ in range(a.jumlah)]


def satu(i):
    t = time.perf_counter()
    try:
        with urllib.request.urlopen(base + str(i), timeout=30) as r:
            r.read()
        ok = True
    except OSError:
        ok = False
    return (time.perf_counter() - t) * 1000, ok


mulai = time.perf_counter()
with ThreadPoolExecutor(a.paralel) as ex:
    hasil = list(ex.map(satu, ids))
total = time.perf_counter() - mulai
ms = sorted(h[0] for h in hasil)
print(f"request={len(ms)} gagal={sum(not h[1] for h in hasil)} request_per_detik={len(ms)/total:.0f} "
      f"p50_ms={ms[len(ms)//2]:.1f} p95_ms={ms[int(len(ms)*0.95)]:.1f}")
