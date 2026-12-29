"""Pemindai dependency sederhana: mencocokkan daftar pustaka proyek dengan basis data OSV (osv.dev).

Yang dikirim ke internet hanya nama dan versi pustaka.
Keluar dengan status 1 bila ada temuan, 2 bila pemindaian gagal.
"""
import json
import re
import subprocess
import sys
import urllib.request

subprocess.run(["./mvnw", "-q", "dependency:list", "-DincludeScope=runtime", "-DoutputFile=deps.txt"], check=True)
pustaka = []
for baris in open("deps.txt"):
    cocok = re.match(r"\s+([\w.\-]+):([\w.\-]+):jar:(?:[\w.\-]+:)?([\w.\-]+):(compile|runtime)", baris)
    if cocok:
        pustaka.append((cocok[1] + ":" + cocok[2], cocok[3]))
if not pustaka:
    sys.exit("daftar pustaka kosong, pemindaian dibatalkan")
badan = {"queries": [{"package": {"ecosystem": "Maven", "name": n}, "version": v} for n, v in pustaka]}
try:
    permintaan = urllib.request.Request("https://api.osv.dev/v1/querybatch", json.dumps(badan).encode(),
                                        {"Content-Type": "application/json"})
    hasil = json.load(urllib.request.urlopen(permintaan, timeout=30))["results"]
except OSError as galat:
    print("pemindaian gagal, tidak bisa menghubungi osv.dev:", galat)
    sys.exit(2)
temuan = 0
for (nama, versi), h in zip(pustaka, hasil):
    nomor = [v["id"] for v in h.get("vulns", [])]
    if nomor:
        temuan += 1
        print(f"TEMUAN {nama} versi {versi}: {', '.join(nomor)}")
print(f"{len(pustaka)} pustaka diperiksa, {temuan} punya celah yang sudah diketahui")
sys.exit(1 if temuan else 0)
