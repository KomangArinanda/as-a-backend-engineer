#!/usr/bin/env bash
# Pemeriksa per tahap. Jalankan dari folder proyek, aplikasi harus menyala: bash $A/uji.sh <1-6>
# Membuat data uji sendiri, sehingga boleh diulang.
T=${1:?pakai: bash \$A/uji.sh <nomor tahap 0 sampai 6>}
[ -f compose.yaml ] || { echo "jalankan dari folder proyek lab"; exit 2; }
URL=http://127.0.0.1:8630
J='Content-Type: application/json'
GAGAL=0
pm() { docker compose exec -T db psql -U idp -d pinjam -tAqc "$1" < /dev/null 2>&1; }
cek() { # nama harapan hasil
  if [ "$2" = "$3" ]; then echo "lulus  $1"; else echo "gagal  $1 (harapan: $2, hasil: ${3:-kosong})"; GAGAL=1; fi
}
kirim() { # metode path [json]  -> isi di $BODY, status di $KODE, tipe di $TIPE
  local out
  if [ $# -ge 3 ]; then out=$(curl -s -m 20 -X "$1" -H "$J" -d "$3" -w '\n%{http_code} %{content_type}' "$URL$2")
  else out=$(curl -s -m 20 -X "$1" -w '\n%{http_code} %{content_type}' "$URL$2"); fi
  BODY=${out%$'\n'*}; local ekor=${out##*$'\n'}; KODE=${ekor%% *}; TIPE=${ekor#* }
}
angka() { echo "$BODY" | grep -o "\"$1\":-\?[0-9]*" | head -1 | cut -d: -f2; }
buku() { # stok -> membuat buku uji, mencetak id
  pm "INSERT INTO buku (judul, penulis, stok) VALUES ('Buku Uji', 'Penguji', $1) RETURNING id"
}
stok() { pm "SELECT stok FROM buku WHERE id = $1"; }

kirim GET /api/buku
[ "$KODE" = 200 ] || { echo "aplikasi belum menjawab; jalankan: nyala"; exit 2; }

t0() {
  cek "daftar buku menjawab 200" 200 "$KODE"
  cek "buku contoh ada" 1 "$(echo "$BODY" | grep -c 'Laskar Pelangi')"
}

t1() {
  cek "migrasi versi 2 tercatat sukses" t "$(pm "SELECT success FROM flyway_schema_history WHERE version = '2'")"
  cek "lima kolom peminjaman" "buku_id,dikembalikan_pada,dipinjam_pada,id,peminjam" \
    "$(pm "SELECT string_agg(column_name, ',' ORDER BY column_name) FROM information_schema.columns WHERE table_name = 'peminjaman'")"
  cek "hanya dikembalikan_pada yang boleh kosong" dikembalikan_pada \
    "$(pm "SELECT string_agg(column_name, ',') FROM information_schema.columns WHERE table_name = 'peminjaman' AND is_nullable = 'YES'")"
  cek "buku_id menunjuk tabel buku" 1 \
    "$(pm "SELECT count(*) FROM pg_constraint WHERE contype = 'f' AND conrelid = to_regclass('peminjaman') AND confrelid = to_regclass('buku')")"
  cek "ddl-auto memakai validate" 1 "$(grep -c '^spring.jpa.hibernate.ddl-auto=validate' src/main/resources/application.properties)"
  kirim GET /api/peminjaman
  cek "daftar peminjaman menjawab 200" 200 "$KODE"
}

t2() {
  local id; id=$(buku 2)
  kirim PUT /api/buku/$id '{"judul":"Judul Baru","penulis":"Penguji","stok":7}'
  cek "ubah buku menjawab 200" 200 "$KODE"
  cek "perubahan tersimpan" "Judul Baru|7" "$(pm "SELECT judul, stok FROM buku WHERE id = $id")"
  kirim PUT /api/buku/999999999 '{"judul":"X","penulis":"Y","stok":1}'
  cek "ubah buku yang tidak ada: 404" 404 "$KODE"
  kirim DELETE /api/buku/$id
  cek "hapus buku menjawab 204" 204 "$KODE"
  kirim GET /api/buku/$id
  cek "sesudah dihapus: 404" 404 "$KODE"
  kirim DELETE /api/buku/999999999
  cek "hapus buku yang tidak ada: 404" 404 "$KODE"
}

t3() {
  local id p; id=$(buku 1)
  kirim POST /api/peminjaman "{\"bukuId\":$id,\"peminjam\":\"Sari\"}"
  cek "pinjam menjawab 201" 201 "$KODE"; p=$(angka id)
  cek "stok berkurang menjadi 0" 0 "$(stok $id)"
  kirim POST /api/peminjaman "{\"bukuId\":$id,\"peminjam\":\"Budi\"}"
  cek "pinjam saat stok habis: 409" 409 "$KODE"
  cek "stok tetap 0" 0 "$(stok $id)"
  cek "tidak ada peminjaman tambahan" 1 "$(pm "SELECT count(*) FROM peminjaman WHERE buku_id = $id")"
  kirim POST /api/peminjaman '{"bukuId":999999999,"peminjam":"Sari"}'
  cek "pinjam buku yang tidak ada: 404" 404 "$KODE"
  kirim PUT /api/peminjaman/${p:-0}/kembali
  cek "kembalikan menjawab 200" 200 "$KODE"
  cek "stok kembali 1" 1 "$(stok $id)"
  cek "waktu kembali tercatat" t "$(pm "SELECT dikembalikan_pada IS NOT NULL FROM peminjaman WHERE id = ${p:-0}")"
  kirim PUT /api/peminjaman/${p:-0}/kembali
  cek "kembalikan dua kali: 409" 409 "$KODE"
  cek "stok tidak bertambah lagi" 1 "$(stok $id)"
  kirim PUT /api/peminjaman/999999999/kembali
  cek "kembalikan yang tidak ada: 404" 404 "$KODE"
  kirim DELETE /api/buku/$id
  cek "hapus buku yang pernah dipinjam: 409" 409 "$KODE"
}

tolak() { # nama field metode path json
  kirim "$3" "$4" "$5"
  cek "$1: 400 problem+json" "400 application/problem+json" "$KODE $TIPE"
  cek "$1: errors menyebut $2" 1 "$(echo "$BODY" | grep -c "\"field\":\"$2\"")"
}

t4() {
  local id sebelum p; id=$(buku 2)
  sebelum=$(pm "SELECT (SELECT count(*) FROM buku), (SELECT count(*) FROM peminjaman)")
  p=$(printf 'a%.0s' $(seq 151))
  tolak "judul kosong" judul POST /api/buku '{"judul":" ","penulis":"A","stok":1}'
  tolak "judul 151 huruf" judul POST /api/buku "{\"judul\":\"$p\",\"penulis\":\"A\",\"stok\":1}"
  tolak "penulis hilang" penulis POST /api/buku '{"judul":"A","stok":1}'
  tolak "penulis 101 huruf" penulis POST /api/buku "{\"judul\":\"A\",\"penulis\":\"${p:0:101}\",\"stok\":1}"
  tolak "stok negatif" stok POST /api/buku '{"judul":"A","penulis":"B","stok":-1}'
  tolak "stok hilang" stok POST /api/buku '{"judul":"A","penulis":"B"}'
  tolak "ubah stok negatif" stok PUT /api/buku/$id '{"judul":"A","penulis":"B","stok":-5}'
  tolak "bukuId hilang" bukuId POST /api/peminjaman '{"peminjam":"Sari"}'
  tolak "peminjam kosong" peminjam POST /api/peminjaman "{\"bukuId\":$id,\"peminjam\":\"\"}"
  tolak "peminjam 101 huruf" peminjam POST /api/peminjaman "{\"bukuId\":$id,\"peminjam\":\"${p:0:101}\"}"
  cek "tidak ada data buruk tersimpan" "$sebelum" "$(pm "SELECT (SELECT count(*) FROM buku), (SELECT count(*) FROM peminjaman)")"
  kirim POST /api/buku '{"judul":"Stok Nol Sah","penulis":"B","stok":0}'
  cek "stok 0 tetap diterima" 201 "$KODE"
}

t5() {
  local id
  cek "migrasi versi 3 tercatat sukses" t "$(pm "SELECT success FROM flyway_schema_history WHERE version = '3'")"
  kirim POST /api/buku '{"judul":"Tahun","penulis":"B","stok":1,"tahunTerbit":1999}'
  cek "buku dengan tahunTerbit: 201" 201 "$KODE"; id=$(angka id)
  kirim GET /api/buku/${id:-0}
  cek "tahunTerbit dibaca kembali" 1999 "$(angka tahunTerbit)"
  kirim PUT /api/buku/${id:-0} '{"judul":"Tahun","penulis":"B","stok":1,"tahunTerbit":2001}'
  kirim GET /api/buku/${id:-0}
  cek "tahunTerbit dapat diubah" 2001 "$(angka tahunTerbit)"
  kirim POST /api/buku '{"judul":"Tanpa Tahun","penulis":"B","stok":1}'
  cek "tanpa tahunTerbit tetap 201" 201 "$KODE"
  tolak "tahun 1200" tahunTerbit POST /api/buku '{"judul":"A","penulis":"B","stok":1,"tahunTerbit":1200}'
  cek "buku lama tetap bisa dibaca" 1 "$(curl -s $URL/api/buku/1 | grep -c '"id":1,')"
}

t6() {
  local h
  for h in "Menjalankan" "Endpoint" "Aturan" "Keterbatasan"; do
    cek "README.md punya bagian $h" 1 "$(grep -c "^## $h" README.md 2>/dev/null)"
  done
  cek "README.md menyebut semua path" 3 \
    "$(for h in '/api/buku' '/api/peminjaman' '/kembali'; do grep -q "$h" README.md 2>/dev/null && echo x; done | wc -l | tr -d ' ')"
  cek "password tidak tertulis di README.md" 0 "$(grep -c "$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)" README.md 2>/dev/null)"
  echo "-- uji ulang tahap sebelumnya"
  t1; t2; t3; t4; t5
}

case $T in [0-6]) t$T ;; *) echo "tahap 0 sampai 6"; exit 2 ;; esac
if [ $GAGAL = 0 ]; then echo "TAHAP $T LULUS"; else echo "TAHAP $T BELUM LULUS"; exit 1; fi
