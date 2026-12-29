#!/usr/bin/env python3
"""Panaskan cache, beri beban stabil, lalu hitung query database per detik dari app.log.

  python3 beban.py                 # 100 produk, 30 detik
  python3 beban.py --produk 1      # satu kunci yang sangat ramai
"""
import argparse, collections, os, random, re, threading, time, urllib.request
from concurrent.futures import ThreadPoolExecutor

ap = argparse.ArgumentParser()
ap.add_argument("--produk", type=int, default=100)
ap.add_argument("--detik", type=int, default=30)
ap.add_argument("--paralel", type=int, default=20)
ap.add_argument("--log", default="app.log")
a = ap.parse_args()
base = f"http://localhost:{os.environ.get('APP_PORT', '58920')}/api/produk/"
gagal = 0


def satu(i):
    global gagal
    try:
        with urllib.request.urlopen(base + str(i), timeout=30) as r:
            r.read()
    except OSError:
        gagal += 1


with ThreadPoolExecutor(a.paralel) as ex:
    list(ex.map(satu, range(1, a.produk + 1)))
awal = os.path.getsize(a.log)
print(f"cache dipanaskan: {a.produk} produk, beban berjalan {a.detik} detik")
selesai = time.time() + a.detik
jumlah = 0
kunci = threading.Lock()


def pekerja():
    global jumlah
    while time.time() < selesai:
        satu(random.randint(1, a.produk))
        with kunci:
            jumlah += 1
        time.sleep(0.05)


ts = [threading.Thread(target=pekerja) for _ in range(a.paralel)]
for t in ts:
    t.start()
for t in ts:
    t.join()
time.sleep(1)
per_detik = collections.Counter()
with open(a.log, errors="replace") as f:
    f.seek(awal)
    for baris in f:
        if "FROM produk p LEFT JOIN" in baris and re.match(r"\d{4}-", baris):
            per_detik[baris[11:19]] += 1
print(f"request={jumlah} gagal={gagal} query_database={sum(per_detik.values())} "
      f"puncak_query_per_detik={max(per_detik.values(), default=0)}")
for detik, n in sorted(per_detik.items()):
    print(f"  {detik} {n:4d} {'#' * min(n // 2 + 1, 50)}")
