#!/usr/bin/env sh
# pakai: sh alert.sh <url dasar> <detik jendela>
# Membaca http.server.requests dua kali, lalu menilai rasio error 5xx di antara keduanya.
U=$1
baca() { n=$(curl -s -m 10 "$U/actuator/metrics/http.server.requests?tag=uri:/pesanan$1" | grep -o '"COUNT","value":[0-9]*' | grep -o '[0-9]*$'); echo "${n:-0}"; }
t0=$(baca ''); e0=$(baca '&tag=outcome:SERVER_ERROR')
sleep "${2:-10}"
t=$(($(baca '') - t0)); e=$(($(baca '&tag=outcome:SERVER_ERROR') - e0))
persen=$((t > 0 ? e * 100 / t : 0))
# bunyi hanya kalau sampelnya cukup (20) dan rasionya di atas 5 persen
if [ "$t" -ge 20 ] && [ "$persen" -gt 5 ]; then status=BUNYI; else status=diam; fi
echo "request=$t error=$e rasio=$persen% alert=$status"
