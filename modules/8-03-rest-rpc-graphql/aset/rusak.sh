#!/bin/sh
# Sabotase Break-it. Jalankan dari folder lab: sh $A/rusak.sh 1|2|pulih
[ -f src/main/proto/pesanan.proto ] || { echo "jalankan dari folder lab"; exit 1; }
P=src/main/proto/pesanan.proto
R=src/main/java/lab/idp/pesanan/PesananRpc.java
urai() { echo "$1" | base64 -d; }
case "$1" in
  1) curl -sf -X POST 'http://127.0.0.1:58830/lab/pesanan?jumlah=200' >/dev/null || { echo "aplikasi belum jalan"; exit 1; } ;;
  2) mkdir -p cadangan && cp $P cadangan/pesanan.proto && cp $R cadangan/PesananRpc.java || exit 1
     sed -i.bak "$(urai L15tZXNzYWdlIFBlc2FuYW4gey8sL159LyBzL2ludDY0IHRvdGFsID0gNDsvaW50NjQgb25na29zX2tpcmltID0gNDsv)" $P
     sed -i.bak "$(urai cy9cLnNldFRvdGFsKGJcLnRvdGFsKCkpLy5zZXRPbmdrb3NLaXJpbSgxNTAwMCkv)" $R
     rm $P.bak $R.bak
     # tim server tidak membawa klien uji lama; salinannya sudah ada di klien-lama/
     rm -f src/main/java/lab/idp/pesanan/KlienGrpc.java
     if cmp -s $P cadangan/pesanan.proto || cmp -s $R cadangan/PesananRpc.java; then
       echo "sabotase gagal: proto atau PesananRpc.java berbeda dari konsep gRPC"; exit 1
     fi ;;
  pulih)
     # cp (bukan mv) supaya Maven melihat berkas berubah dan membuat ulang kelasnya
     if [ -f cadangan/pesanan.proto ]; then
       cp cadangan/pesanan.proto $P && cp cadangan/PesananRpc.java $R || exit 1
       [ -n "$A" ] && cp "$A/java/KlienGrpc.java" src/main/java/lab/idp/pesanan/
     fi ;;
  *) echo "pakai: rusak.sh 1|2|pulih"; exit 1 ;;
esac
echo "selesai"
