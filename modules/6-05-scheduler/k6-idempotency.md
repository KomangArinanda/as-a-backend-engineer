# K6. Idempotency dan pemulihan sesudah mati di tengah job [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Anggap job bisa mati kapan saja dan bisa jalan lagi. Aman kalau menjalankannya ulang tidak
  mengubah apa-apa untuk data yang sudah beres.
- **Mekanisme:** (1) Ubah status dengan syarat: `... WHERE id = ? AND status = 'NEW'`. (2) Efek lanjutannya
  hanya kalau ada baris yang kena. (3) Status dan efek ada di **satu transaksi** (4-08). (4) Transaksi
  kecil per order atau per batch, supaya kemajuan tersimpan.
- **Analogi:** Mencoret daftar belanja **saat** barang masuk troli, bukan sesudah sampai rumah. Bedanya:
  di database, coret dan ambil bisa dibuat terjadi bersamaan atau tidak sama sekali.
- **Contoh konkret:** Hands-on: kembalikan stok, dijalankan dua kali.
- **Salah kaprah umum:** (1) "Sudah pakai ShedLock, tidak perlu idempotent." Kunci bisa habis dan proses
  bisa mati. (2) "Cek dulu dengan `SELECT`, baru `UPDATE`." Di antara keduanya data bisa berubah; taruh
  syaratnya di `UPDATE`. (3) "Transaksi membatalkan email yang sudah terkirim." Tidak.
- **Pendalaman:** [S] Efek ke luar (email, pembayaran) butuh kunci idempotency atau tabel outbox. [B]
  `FOR UPDATE SKIP LOCKED` membagi pekerjaan ke beberapa worker (3-07).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Job: kembalikan stok semua order kedaluwarsa, commit, lalu ubah status semuanya. Proses
  mati di antara keduanya. Apa yang terjadi saat jalan lagi?
- **Pertanyaan varian:** Urutannya dibalik: status dulu, commit, lalu stok. Sudah aman?
- **Kriteria tuntas:** Stok dikembalikan dua kali. Varian: tidak; kalau mati di tengah, order sudah batal
  tetapi stok tidak pernah kembali. Keduanya harus satu transaksi.
- **Jawaban keliru yang lazim:** "Tinggal jalankan ulang."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Stok mulai 1000 dan ada 200 order kedaluwarsa. Berapa stoknya
  sesudah job rapuh mati di tengah lalu diulang? Berapa dengan versi aman, dijalankan dua kali?
- **Perintah:**
  ```
  cd ~/labs/spring/6-05 && mati
  cat > stok.sql <<'EOF'
  UPDATE products SET stock = stock + (SELECT coalesce(sum(qty), 0) FROM orders
    WHERE status = 'NEW' AND expires_at <= now()) WHERE id = 1;
  EOF
  cat > status.sql <<'EOF'
  UPDATE orders SET status = 'CANCELLED' WHERE status = 'NEW' AND expires_at <= now();
  EOF
  cat > aman.sql <<'EOF'
  WITH batal AS (
    UPDATE orders SET status = 'CANCELLED' WHERE status = 'NEW' AND expires_at <= now() RETURNING qty)
  UPDATE products SET stock = stock + (SELECT coalesce(sum(qty), 0) FROM batal) WHERE id = 1;
  EOF
  stok() { sql -Atc 'SELECT stock FROM products WHERE id = 1'; }
  sql -q < $A/seed.sql
  sql -q < stok.sql                          # lalu "mati" sebelum status.sql
  sql -q < stok.sql; sql -q < status.sql     # diulang dari awal
  echo "rapuh: $(stok)"
  sql -q < $A/seed.sql
  (echo 'BEGIN;'; cat aman.sql) | sql -q     # koneksi putus sebelum COMMIT
  echo "mati di tengah: $(stok)"
  sql -q < aman.sql; sql -q < aman.sql
  echo "aman, dua kali: $(stok)"
  sql -q < $A/seed.sql; rm stok.sql status.sql aman.sql
  ```
- **Hasil diharapkan:** `rapuh: 1400`, `mati di tengah: 1000`, `aman, dua kali: 1200`.
- **Gerbang 2:** Minta mentee menunjuk klausa yang membuat eksekusi kedua tidak berbuat apa-apa.
