# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/db` (dari 3-01), database `idpconc` (dibuat di `index.md`). Ini Lab 3.8, 3.17,
dan 3.18 di draf, jadi tiga bagian. Fungsi `pc` dari `index.md` dan skrip K2 sampai K5
(`beli_salah.sql`, `iso_baca.sql`, dan seterusnya) sudah ada di `sql/`. Kalau hilang,
tulis ulang dari berkas K-nya. Tabel di `idpconc` boleh direset kapan saja: `pc -f
/sql/konkuren.sql`.

## Hasil akhir
Tiga berkas di `~/labs/db`: `sql/beli_fix.sql` (skrip pembelian yang benar),
`ISOLATION.md` (tabel anomali tiap isolation level hasil percobaanmu sendiri), dan
`ADR.md` (keputusan strategi untuk flash sale 500 tiket, 2.000 pembeli). Bukti di
database: tier Festival habis terjual tepat (kuota 0, terjual 100, 10 order), ada
`CHECK` yang melarang kuota negatif, dan tidak ada sesi yang tertinggal
`idle in transaction`.

## Langkah
1. **Titik awal.** `pc -f /sql/konkuren.sql`. Periksa ada lima tabel (`ticket_orders`,
   `event_ticket_tiers`, `accounts`, `shift_staff`, `job_queue`; `processed_event` baru
   ada kalau kamu mengerjakan K6) dan tier Festival berkuota 100.
2. **Reproduksi (3.8).** Flash sale kecil: 12 pembeli (P1 sampai P12) membeli 10 tiket
   Festival (kuota 100) **pada saat yang sama**. Bahan yang diberikan:
   ```
   cd ~/labs/db
   flash() { # $1 = skrip, $2 = jeda
     pc -f /sql/konkuren.sql
     for n in $(seq 1 12); do pc -v buyer=P$n -v tier=3 -v qty=10 -v jeda=$2 -f /sql/$1.sql > /dev/null & done
     wait
     pc -At -c "SELECT 'kuota=' || available_quota || ' version=' || version FROM event_ticket_tiers WHERE id = 3" \
            -c "SELECT 'terjual=' || coalesce(sum(qty), 0) || ' order=' || count(*) FROM ticket_orders WHERE tier_id = 3"
   }
   ```
   Jalankan `flash beli_salah 2` dan `flash beli_cek 2` masing-masing tiga kali. Catat
   kuota dan jumlah terjual. Terjual 120 dari stok 100 adalah bukti oversell. Lalu
   jawab: kenapa hasil tiga kali itu sama, padahal di produksi tidak akan begitu?
3. **Perbaiki (3.8).** Tulis `sql/beli_fix.sql` dengan **satu** strategi dari K3 (atomic
   `UPDATE`, `FOR UPDATE`, atau `version`), variabel tetap `tier`, `buyer`, `qty`,
   `jeda`, dan cetak `BERHASIL` atau `DITOLAK` per pembeli. Jalankan `flash beli_fix 1`
   **tiga kali berturut-turut**. Syarat: tiap kali `kuota=0`, `terjual=100 order=10`,
   dan tepat dua pembeli `DITOLAK` (hapus `> /dev/null` sementara untuk melihatnya).
   Alasan memilih strategi itu nanti kamu tulis di `ADR.md` (langkah 7).
4. **Jaring pengaman.** Setelah run terakhir (jangan reset sesudahnya), tambahkan
   `ALTER TABLE event_ticket_tiers ADD CONSTRAINT quota_tidak_negatif CHECK
   (available_quota >= 0)`. Buktikan ia menolak: `UPDATE ... SET available_quota = -1`
   harus error. Catat nama constraint dari pesan error.
5. **Isolation (3.17).** Jalankan percobaan K4 (baca dua kali, `UPDATE` bersamaan, write
   skew) pada tiga level, dan tulis `ISOLATION.md`: tabel anomali (non-repeatable
   read, phantom, `UPDATE` bersamaan pada baris yang sama, write skew) kali tiga level,
   isinya hasil **percobaanmu**, termasuk kode error (`40001`) bila ada. Di bawah tabel
   tulis, kata sendiri: satu perbedaan PostgreSQL dari standar SQL yang kamu buktikan;
   apa yang aplikasi wajib lakukan saat `40001`; dan kenapa write skew lolos di
   Repeatable Read. Ulangi percobaan tiga kali supaya yakin hasilnya sama.
6. **Uji beban (bahan ADR).** Pembeli 2.000 orang, 500 tiket Regular, 50 koneksi
   bersamaan. Skrip `pgbench` yang diberikan (satu per strategi, tiap transaksi membeli
   satu tiket):
   ```
   cat > sql/fs_salah.pgb <<'EOF'
   \set b random(1, 1000000)
   SELECT available_quota AS q FROM event_ticket_tiers WHERE id = 2 \gset
   \if :q > 0
   UPDATE event_ticket_tiers SET available_quota = :q - 1 WHERE id = 2;
   INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (2, 'b' || :b, 1);
   \endif
   EOF
   cat > sql/fs_atomic.pgb <<'EOF'
   \set b random(1, 1000000)
   WITH u AS (UPDATE event_ticket_tiers SET available_quota = available_quota - 1 WHERE id = 2 AND available_quota >= 1 RETURNING id)
   INSERT INTO ticket_orders (tier_id, buyer, qty) SELECT id, 'b' || :b, 1 FROM u;
   EOF
   cat > sql/fs_lock.pgb <<'EOF'
   \set b random(1, 1000000)
   BEGIN;
   SELECT available_quota AS q FROM event_ticket_tiers WHERE id = 2 FOR UPDATE \gset
   \if :q > 0
   UPDATE event_ticket_tiers SET available_quota = :q - 1 WHERE id = 2;
   INSERT INTO ticket_orders (tier_id, buyer, qty) VALUES (2, 'b' || :b, 1);
   \endif
   COMMIT;
   EOF
   cat > sql/fs_opt.pgb <<'EOF'
   \set b random(1, 1000000)
   SELECT available_quota AS q, version AS v FROM event_ticket_tiers WHERE id = 2 \gset
   WITH u AS (UPDATE event_ticket_tiers SET available_quota = :q - 1, version = version + 1 WHERE id = 2 AND version = :v AND :q > 0 RETURNING id)
   INSERT INTO ticket_orders (tier_id, buyer, qty) SELECT id, 'b' || :b, 1 FROM u;
   EOF
   for f in fs_salah fs_atomic fs_lock fs_opt; do
     echo "=== $f"; pc -f /sql/konkuren.sql
     docker compose exec -T db pgbench -U idp -d idpconc -n -c 50 -j 4 -t 40 -f /sql/$f.pgb 2>&1 | grep -E "latency average|^tps"
     pc -At -c "SELECT 'kuota=' || available_quota || ' version=' || version FROM event_ticket_tiers WHERE id = 2" -c "SELECT 'terjual=' || coalesce(sum(qty), 0) FROM ticket_orders WHERE tier_id = 2"
   done
   ```
   Catat tiap strategi: terjual, kuota akhir, dan kurang lebih `tps`. Catatan: `fs_opt`
   hanya mencoba **sekali** per pembeli (tanpa mengulang), jadi ia menjual kurang dari
   500 dan sisanya adalah konflik yang di aplikasi nyata akan diulang.
7. **ADR (3.18).** Tulis `ADR.md` dengan empat bagian bertajuk `## Konteks`,
   `## Keputusan`, `## Alternatif`, `## Konsekuensi`. Konteks: flash sale 500 tiket,
   2.000 pembeli bersamaan, satu baris tier yang diperebutkan. Bandingkan tiga strategi
   (pessimistic, optimistic, atomic `UPDATE`) memakai angka langkah 6. Keputusan:
   pilih satu dan sebut alasannya. Konsekuensi: apa yang aplikasi wajib lakukan (retry,
   pemeriksaan jumlah baris, `CHECK`), dan kapan kamu meninjau ulang keputusan.
8. **Keadaan akhir.** `flash beli_fix 1` untuk terakhir kali (reset ada di dalamnya),
   lalu ulangi langkah 4 (constraint). Pastikan tidak ada `psql` yang masih berjalan
   (`pc -At -c "SELECT count(*) FROM pg_stat_activity WHERE datname = 'idpconc' AND
   state LIKE 'idle in%'"` hasilnya `0`).

## Petunjuk khusus modul
- Langkah 2 macet: "Skrip `beli_salah` membaca kuota, lalu tidur dua detik, lalu
  menulis. Apa yang dibaca pembeli kedua belas, dan kapan?"
- Langkah 3 macet, memilih strategi: "Aturan pembelian kamu cukup dinyatakan di satu
  `WHERE`? Kalau ya, strategi mana yang paling sedikit bagian bergerak?"
- Langkah 3, atomic: "Setelah `UPDATE`, bagaimana kamu tahu apakah ada baris yang
  berubah? Di psql ada variabel `ROW_COUNT`. Dan apa yang terjadi pada `INSERT` order
  kalau kamu lupa memeriksanya?"
- Langkah 3, `FOR UPDATE`: "Pembeli yang menunggu membaca angka lama atau baru? Lihat
  pesan `DITOLAK` mereka."
- Langkah 3, `version`: "Kalau `UPDATE ... WHERE version = :v` mengubah 0 baris,
  apa yang harus dilakukan, dan di mana kamu menaruhnya?"
- Langkah 3, hasil tidak sama tiap kali: "Apakah kamu me-reset sebelum tiap run? Apakah
  ada pembeli yang belum selesai saat kamu membaca hasil (`wait`)?"
- Langkah 5 macet: "Kolom tabel adalah level; barisnya anomali. Untuk tiap sel:
  jalankan skrip, lihat output, lalu tulis `terjadi`, `tidak`, atau `40001`."
- Langkah 5, `UPDATE` bersamaan: "Di Read Committed sesi 1 menghitung ulang dari nilai
  terbaru. Di level lain, apa yang dikatakan database?"
- Langkah 7 macet: "ADR bukan laporan hasil. Mulai dari kalimat 'Kami memilih X
  karena ...'. Lalu tanya: apa yang kita bayar dengan pilihan itu?"
- Langkah 8, ada sesi tertinggal: "`pg_stat_activity` menunjukkan pid-nya. Cari tahu
  siapa yang membukanya sebelum kamu menutupnya dengan `pg_terminate_backend`."
