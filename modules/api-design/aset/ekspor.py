#!/usr/bin/env python3
"""Klien ekspor: mengunduh seluruh pengumuman, halaman demi halaman.
Selagi ia bekerja, admin menerbitkan satu pengumuman (sesudah halaman pertama)
dan menghapus satu pengumuman lama (sesudah halaman kedua).
Pakai: python3 ekspor.py offset   atau   python3 ekspor.py cursor"""
import json, sys, urllib.request

URL = "http://127.0.0.1:8640/api/pengumuman"


def panggil(path="", data=None, metode="GET"):
    req = urllib.request.Request(URL + path, method=metode, data=data and json.dumps(data).encode(),
                                 headers={"Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=20) as r:
        isi = r.read()
        return json.loads(isi) if isi else None


def semua_id():
    ids, c = [], None
    while True:
        h = panggil("/feed?size=50" + (f"&cursor={c}" if c else ""))
        ids += [p["id"] for p in h["data"]]
        c = h["berikutnya"]
        if not c:
            return ids


def main(mode):
    awal = [p for p in semua_id()]
    unduh, halaman, c, korban = [], 0, None, None
    while True:
        if mode == "offset":
            h = panggil(f"?page={halaman}&size=5")
            data, habis = h["data"], halaman + 1 >= h["totalHalaman"]
        else:
            h = panggil("/feed?size=5" + (f"&cursor={c}" if c else ""))
            data, c = h["data"], h["berikutnya"]
            habis = not c
        ids = [p["id"] for p in data]
        unduh += ids
        print(f"halaman {halaman + 1}: {ids}")
        if halaman == 0:
            panggil("", {"judul": "Susulan", "isi": "Terbit saat ekspor berjalan", "kategori": "AKADEMIK"}, "POST")
            print("  (admin menerbitkan 1 pengumuman)")
        if halaman == 1:
            korban = ids[0]
            panggil(f"/{korban}", metode="DELETE")
            print(f"  (admin menghapus pengumuman {korban})")
        halaman += 1
        if habis:
            break
    dobel = sorted({i for i in unduh if unduh.count(i) > 1})
    terlewat = sorted(set(awal) - set(unduh) - {korban})
    print(f"diunduh {len(unduh)} baris, unik {len(set(unduh))}")
    print(f"dobel: {dobel}")
    print(f"terlewat: {terlewat}")


if __name__ == "__main__":
    if len(sys.argv) != 2 or sys.argv[1] not in ("offset", "cursor"):
        sys.exit("pakai: python3 ekspor.py offset|cursor")
    main(sys.argv[1])
