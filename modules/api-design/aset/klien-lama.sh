#!/usr/bin/env bash
# Tiruan aplikasi ponsel yang SUDAH terpasang di HP pengguna: ia membaca field id dan judul.
curl -s "http://127.0.0.1:8640/api/pengumuman?size=5" | python3 -c '
import json, sys
for p in json.load(sys.stdin)["data"]:
    print(p["id"], "|", p.get("judul") or "(tanpa judul)")
'
