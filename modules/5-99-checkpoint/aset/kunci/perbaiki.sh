#!/usr/bin/env bash
# Kunci jawaban: menerapkan kelima perbaikan acuan ke folder lab. Pakai: perbaiki.sh <folder lab> [B1 B2 ...]
# Tanpa daftar bug, semua diperbaiki. Dipakai untuk memverifikasi modul, bukan oleh mentee.
set -euo pipefail
L="${1:?pakai: perbaiki.sh <folder lab> [bug...]}"; shift || true
BUGS="${*:-B1 B2 B3 B4 B5}"
J="$L/toko/src/main/java/lab/idp/toko"
for b in $BUGS; do
  case $b in
    B1) sed -i.bak 's/compareTo(BATAS_DISKON) > 0/compareTo(BATAS_DISKON) >= 0/' "$J/OrderService.java" ;;
    B2) sed -i.bak 's/@NotEmpty List<ItemRequest> items/@NotEmpty @Valid List<ItemRequest> items/' "$J/BuatOrderRequest.java" ;;
    B3) sed -i.bak 's/select o from Order o where o.createdAt/select o from Order o where o.status = lab.idp.toko.Order.Status.BARU and o.createdAt/' "$J/OrderRepository.java" ;;
    B4) sed -i.bak 's/@Transactional(noRollbackFor = PembayaranGagalException.class)/@Transactional/' "$J/OrderService.java" ;;
    B5) sed -i.bak 's/      PAYMENT_TIMEOUT: /      PAYMENT_TIMEOUT_MS: /' "$L/toko/compose.yaml" ;;
    *) echo "bug tidak dikenal: $b"; exit 1 ;;
  esac
done
find "$L/toko" -name '*.bak' -not -path '*/target/*' -delete
