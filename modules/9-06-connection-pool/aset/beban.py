#!/usr/bin/env python3
"""Mengirim banyak request dan mencatat metrik pool selama itu.

  python3 beban.py <path> [jumlah] [serentak]
  python3 beban.py /api/produk 200 20

Path /api/bayar dikirim sebagai POST. Port diambil dari APP_PORT (bawaan 58960).
"""
import json
import os
import sys
import threading
import time
import urllib.error
import urllib.request
from collections import Counter
from concurrent.futures import ThreadPoolExecutor

if len(sys.argv) < 2:
    sys.exit("pakai: python3 beban.py <path> [jumlah] [serentak]")
dasar = f"http://localhost:{os.environ.get('APP_PORT', '58960')}"
path = sys.argv[1]
jumlah = int(sys.argv[2]) if len(sys.argv) > 2 else 100
serentak = int(sys.argv[3]) if len(sys.argv) > 3 else 20
selesai = threading.Event()
puncak = {"active": 0, "pending": 0}


def metrik(nama):
    with urllib.request.urlopen(f"{dasar}/actuator/metrics/hikaricp.connections.{nama}", timeout=5) as r:
        return json.load(r)["measurements"][0]["value"]


def pantau():
    while not selesai.is_set():
        for nama in puncak:
            try:
                puncak[nama] = max(puncak[nama], int(metrik(nama)))
            except (OSError, KeyError):
                pass
        time.sleep(0.05)


def kirim(_):
    metode = "POST" if path == "/api/bayar" else "GET"
    mulai = time.monotonic()
    try:
        with urllib.request.urlopen(urllib.request.Request(dasar + path, method=metode), timeout=60) as r:
            status = r.status
    except urllib.error.HTTPError as e:
        status = e.code
    except OSError:
        status = "tak-tersambung"
    return status, time.monotonic() - mulai


pemantau = threading.Thread(target=pantau, daemon=True)
pemantau.start()
awal = time.monotonic()
with ThreadPoolExecutor(max_workers=serentak) as ex:
    hasil = list(ex.map(kirim, range(jumlah)))
total = time.monotonic() - awal
selesai.set()
pemantau.join()
status = Counter(s for s, _ in hasil)
lama = sorted(d for _, d in hasil)
p95 = lama[min(len(lama) - 1, int(len(lama) * 0.95))]
lain = {k: v for k, v in status.items() if k != 200}
print(f"sukses={status[200]} gagal={jumlah - status[200]}" + (f" {lain}" if lain else ""))
print(f"request_per_detik={jumlah / total:.0f} p50={lama[len(lama) // 2] * 1000:.0f}ms p95={p95 * 1000:.0f}ms")
print(f"koneksi_aktif_puncak={puncak['active']} antrean_puncak={puncak['pending']}")
