#!/usr/bin/env bash
# Kirim 12 permintaan produk sekaligus, lalu ukur /api/halo yang tidak memanggil siapa pun.
for i in $(seq 12); do
  curl -s -o /dev/null -m 45 localhost:59010/api/produk/1 &
done
sleep 1
curl -s -o /dev/null -m 10 -w 'halo:   status %{http_code}, %{time_total} detik\n' localhost:59010/api/halo
curl -s -o /dev/null -m 45 -w 'produk: status %{http_code}, %{time_total} detik\n' localhost:59010/api/produk/1
wait
