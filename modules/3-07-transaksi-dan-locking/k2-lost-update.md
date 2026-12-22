# K2. Lost update dan oversell: baca, hitung, tulis [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Hampir semua kode pembelian ditulis begini: baca kuota, cek cukup atau
  tidak, hitung kuota baru, tulis. Untuk satu pembeli itu benar. Untuk dua pembeli
  bersamaan, keduanya membaca "sisa 5" sebelum salah satu menulis. Keduanya lolos
  cek, keduanya menjual. Itu **oversell**: tiket terjual lebih banyak dari stok.
  Kalau keduanya menulis nilai yang dihitung dari bacaan lama, tulisan yang kedua
  menimpa yang pertama. Itu **lost update**: satu perubahan hilang tanpa error.
- **Mekanisme:** Ada dua bentuk. (1) **Tulis nilai absolut:** `UPDATE ... SET quota
  = 2` (aplikasi menghitung 5 - 3). Dua pembeli sama-sama menulis 2: kuota 2, padahal
  6 tiket terjual dari 5. (2) **Cek dulu, kurangi relatif:** `UPDATE ... SET quota =
  quota - 3` setelah cek `quota >= 3` di perintah terpisah. Keduanya lolos cek, kuota
  jadi `-1`. Dua-duanya punya akar yang sama: **jarak antara membaca dan menulis**,
  dan di jarak itu data yang kamu pegang sudah usang (**stale**). Membungkus semuanya
  dengan `BEGIN ... COMMIT` **tidak** memperbaiki ini di isolation level bawaan
  (Read Committed): transaksi tidak mengunci apa yang kamu baca. Di tes satu pengguna
  tidak ada orang kedua, jadi jarak itu tidak pernah dimanfaatkan. Di produksi,
  jarak itu hanya beberapa milidetik, jadi bug muncul acak dan sering hanya di beban
  tinggi. Skrip di bawah memakai `pg_sleep(1)` di tengah untuk **memperlebar jarak**
  supaya selalu terjadi, bukan sebagai bagian perbaikan. Dua cara yang terbukti
  tidak membantu: menaruh `sleep` atau retry acak di aplikasi (hanya menggeser
  waktunya), dan memperbesar stok (menutupi gejala).
- **Analogi:** Dua kasir membaca papan "sisa 5 kursi" yang sama, lalu masing-masing
  menjual 3 dan menulis angka baru di papan. Analogi ini berhenti di satu titik:
  papan bisa dilihat semua orang, sedangkan di database setiap sesi punya pandangannya
  sendiri sampai data di-commit.
- **Salah kaprah umum:** (1) "Pakai transaksi saja sudah aman." Transaksi menjamin
  semua atau tidak sama sekali, bukan bahwa data yang kamu baca tidak berubah.
  (2) "Peluangnya kecil, jadi aman." Flash sale justru membuat peluangnya besar.
  (3) "Kalau tidak ada error, tidak ada bug." Lost update tidak menghasilkan error.
- **Pendalaman:** [S] Kuota negatif bisa dicegah `CHECK (available_quota >= 0)` sebagai
  jaring pengaman, tetapi itu hanya mengubah oversell diam-diam menjadi error 500. [B]
  Pola yang sama muncul di cache, counter, dan "baca profil lalu simpan".

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sisa 5 tiket, dua pembeli masing-masing membeli 3 dengan pola
  baca-hitung-tulis absolut. Berapa kuota akhir dan berapa tiket terjual? Kalau
  polanya cek dulu lalu `quota = quota - 3`, berapa kuota akhirnya, dan kenapa
  berbeda?
- **Pertanyaan varian:** Rekan bilang "kami bungkus semuanya dengan `@Transactional`,
  jadi aman." Atau: "kami tambahkan `Thread.sleep(random)` supaya request tidak
  bertabrakan." Apa tanggapanmu, dan bagaimana kamu membuktikannya dengan dua sesi?
- **Kriteria tuntas:** Absolut: kuota 2, terjual 6 (lost update plus oversell).
  Relatif: kuota -1, terjual 6. Bedanya: yang pertama menimpa dengan nilai usang,
  yang kedua menjumlahkan dua pengurangan yang lolos cek yang sama. Varian: transaksi
  biasa tidak mengunci bacaan, jadi hasilnya sama persis (buktikan dengan `BEGIN ...
  COMMIT` di sekeliling skrip). `sleep` acak hanya mengubah peluang, tidak
  menghapus jendela balapan. Bukti: jalankan skrip dengan jeda berbeda.
- **Jawaban keliru yang lazim:** "Naikkan stok jadi 10 supaya cukup." "Tambahkan
  index di kolom kuota." "Karena database lambat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pembeli Ayu dan Budi masing-masing membeli 3
  VIP (sisa 5). Sebelum menjalankan, tulis tebakanmu: kuota akhir dan jumlah tiket
  terjual untuk skrip pertama dan kedua. Dan kalau keduanya dijalankan **berurutan**
  (bukan bersamaan), apa hasilnya?
- **Perintah:** (di `~/labs/db`) Versi dua terminal dulu. T1 dan T2:
  `docker compose exec db psql -U idp -d idpconc`. Lalu bergantian: T1
  `SELECT available_quota FROM event_ticket_tiers WHERE id = 1;` T2 sama. T1
  `UPDATE event_ticket_tiers SET available_quota = 2 WHERE id = 1;` dan
  `INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (1, 'Ayu', 3);` T2 sama
  dengan buyer 'Budi'. Cek: `SELECT available_quota FROM event_ticket_tiers WHERE id = 1;`
  dan `SELECT sum(qty) FROM ticket_orders;`. Versi skrip yang selalu sama:
  ```
  cd ~/labs/db
  cat > sql/beli_salah.sql <<'EOF'
  -- Aplikasi yang salah: baca kuota, hitung di aplikasi, tulis hasilnya.
  -- Variabel: tier, buyer, qty, jeda (detik antara baca dan tulis).
  SELECT available_quota AS q, (available_quota >= :qty) AS cukup
    FROM event_ticket_tiers WHERE id = :tier \gset
  SELECT pg_sleep(:jeda) \g /dev/null
  \if :cukup
    UPDATE event_ticket_tiers SET available_quota = :q - :qty, updated_at = now() WHERE id = :tier;
    INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (:tier, :'buyer', :qty);
    \echo :buyer BERHASIL beli :qty (kuota yang dibaca: :q)
  \else
    \echo :buyer DITOLAK (kuota yang dibaca: :q)
  \endif
  EOF
  cat > sql/beli_cek.sql <<'EOF'
  -- Varian 2: cek dulu, lalu kurangi secara relatif.
  SELECT (available_quota >= :qty) AS cukup FROM event_ticket_tiers WHERE id = :tier \gset
  SELECT pg_sleep(:jeda) \g /dev/null
  \if :cukup
    UPDATE event_ticket_tiers SET available_quota = available_quota - :qty WHERE id = :tier;
    INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (:tier, :'buyer', :qty);
    \echo :buyer BERHASIL beli :qty
  \else
    \echo :buyer DITOLAK
  \endif
  EOF
  (echo "BEGIN;"; cat sql/beli_salah.sql; echo "COMMIT;") > sql/beli_tx.sql
  beli() { pc -v buyer=$1 -v tier=1 -v qty=3 -v jeda=1 -f /sql/$2.sql; }
  st() { pc -At -c "SELECT 'kuota=' || available_quota FROM event_ticket_tiers WHERE id = 1" -c "SELECT 'terjual=' || coalesce(sum(qty), 0) FROM ticket_orders WHERE tier_id = 1"; }
  for s in beli_salah beli_cek beli_tx; do
    echo "=== $s, bersamaan"; pc -f /sql/konkuren.sql
    beli Ayu $s & sleep 0.3; beli Budi $s; wait; st
  done
  echo "=== beli_salah, berurutan"; pc -f /sql/konkuren.sql
  beli Ayu beli_salah; beli Budi beli_salah; st
  ```
  Ulangi bagian `for` tiga kali. Hasilnya harus selalu sama.
- **Hasil diharapkan:** `beli_salah` bersamaan: `Ayu BERHASIL beli 3 (kuota yang
  dibaca: 5)`, `Budi BERHASIL beli 3 (kuota yang dibaca: 5)`, `kuota=2`, `terjual=6`.
  `beli_cek`: kedua `BERHASIL`, `kuota=-1`, `terjual=6`. `beli_tx` (dibungkus
  `BEGIN`/`COMMIT`): sama persis dengan `beli_salah`, `kuota=2`, `terjual=6`. Berurutan:
  Ayu `BERHASIL`, Budi `DITOLAK (kuota yang dibaca: 2)`, `kuota=2`, `terjual=3`: di
  "staging" satu pengguna, kode ini tampak benar. Urutan baris `BERHASIL` bisa
  tertukar, angka akhirnya tidak.
- **Gerbang 2:** Kalau mentee menyangka `beli_tx` aman: minta ia membaca kolom
  "kuota yang dibaca" pada kedua pembeli dan menjelaskan apa yang tidak dikunci.
