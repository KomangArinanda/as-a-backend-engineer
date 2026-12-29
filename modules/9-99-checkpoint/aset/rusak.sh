#!/bin/sh
# Perusak lab 9-99. Jangan dibaca sebelum selesai mendiagnosis. Pakai: sh $A/rusak.sh 1|pulih
[ -f compose.yaml ] || { echo "jalankan dari folder proyek lab"; exit 1; }
rc() { docker compose exec -T redis redis-cli "$@" < /dev/null; }
case "$1" in
  1)
    pakai=$(rc INFO memory | tr -d '\r' | sed -n 's/^used_memory://p')
    rc CONFIG SET maxmemory $((pakai + 1000000)) >/dev/null
    rc CONFIG SET maxmemory-policy allkeys-lru >/dev/null
    # Beri jarak agar kunci lama benar-benar lebih lama tidak dipakai.
    sleep 2
    awal=1
    while [ $awal -le 20000 ]; do
      rc EVAL "for i=$awal,$awal+999 do redis.call('SET','promo:'..i,string.rep('x',200),'EX',600) end return 1" 0 >/dev/null
      awal=$((awal + 1000))
    done
    echo "data promo selesai dimuat"
    ;;
  pulih)
    rc CONFIG SET maxmemory 0 >/dev/null
    rc CONFIG SET maxmemory-policy noeviction >/dev/null
    rc EVAL "for i=1,20000 do redis.call('UNLINK','promo:'..i) end return 1" 0 >/dev/null
    echo "lab dipulihkan"
    ;;
  *) echo "pakai: sh \$A/rusak.sh 1|pulih"; exit 1 ;;
esac
