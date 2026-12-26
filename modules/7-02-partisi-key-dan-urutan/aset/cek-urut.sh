#!/bin/sh
# Baca keluaran console consumer (print.partition=true) dari stdin. Hitung order yang statusnya
# terbaca mundur (SHIPPED sebelum PAID, dan seterusnya). Pakai: ... | sh $A/cek-urut.sh
sed -n 's/^Partition:\([0-9]*\).*"orderId":"\([^"]*\)","status":"\([A-Z]*\)".*/\1 \2 \3/p' | awk '
BEGIN { r["CREATED"] = 1; r["PAID"] = 2; r["SHIPPED"] = 3 }
{ n++; o = $2; if (o in last && r[$3] < last[o]) { if (!(o in rusak)) { rusak[o] = 1; k++ } } last[o] = r[$3]; p[o, $1] = 1 }
END {
  for (x in last) { c = 0; for (i = 0; i < 20; i++) if ((x, i) in p) c++; if (c > 1) banyak++ }
  printf "record=%d order_terbaca_mundur=%d order_di_lebih_dari_satu_partisi=%d\n", n, k + 0, banyak + 0
}'
