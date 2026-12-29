"""Pengguna tiruan: mengirim request lewat Nginx sampai berkas beban.stop muncul."""
import collections
import json
import os
import threading
import time
import urllib.error
import urllib.request

ALAMAT = "http://127.0.0.1:59028"
hasil = collections.Counter()
kunci = threading.Lock()


def kirim(metode, jalur):
    try:
        req = urllib.request.Request(ALAMAT + jalur, method=metode)
        with urllib.request.urlopen(req, timeout=10) as r:
            tanda = "ok " + json.load(r)["versi"]
    except urllib.error.HTTPError as e:
        tanda = f"gagal {metode} {e.code}"
    except Exception as e:
        tanda = f"gagal {metode} {type(e).__name__}"
    with kunci:
        hasil[tanda] += 1


def pengguna():
    batas = time.time() + 300
    while not os.path.exists("beban.stop") and time.time() < batas:
        kirim("GET", "/api/produk/1")
        kirim("POST", "/api/pesanan?produk=1")
        time.sleep(0.05)


if os.path.exists("beban.stop"):
    os.remove("beban.stop")
orang = [threading.Thread(target=pengguna) for _ in range(4)]
for t in orang:
    t.start()
    time.sleep(0.25)
for t in orang:
    t.join()
for tanda, n in sorted(hasil.items()):
    print(f"{n:5}  {tanda}")
print("total:", sum(hasil.values()), "gagal:", sum(n for t, n in hasil.items() if t.startswith("gagal")))
