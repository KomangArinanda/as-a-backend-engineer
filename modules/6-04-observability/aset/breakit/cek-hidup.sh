#!/bin/sh
# "Liveness" buatan rekan: gagal 3 kali berturut-turut, proses dimatikan supaya dihidupkan lagi.
# Pengganti liveness probe orkestrator. Gagal saat masih start tidak dihitung.
if curl -fs -m 8 http://localhost:8080/actuator/health > /dev/null; then
    echo 0 > /tmp/gagal
    touch /tmp/pernah-sehat
    exit 0
fi
[ -f /tmp/pernah-sehat ] || exit 1
n=$(($(cat /tmp/gagal) + 1))
echo "$n" > /tmp/gagal
if [ "$n" -ge 3 ]; then
    rm -f /tmp/pernah-sehat
    kill 1
fi
exit 1
