# K2. Sync, async, dan replication lag [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** Anda mengirim pesan ke grup, lalu langsung menutup ponsel.
  Belum tentu teman sudah menerimanya, apalagi membacanya.
- **Inti:** Secara bawaan primary menjawab "berhasil" tanpa menunggu replica
  (*async*). Jarak antara primary dan replica disebut *replication lag*. Mode
  *sync* membuat primary menunggu konfirmasi replica.
- **Istilah:** *commit* (perubahan dinyatakan jadi), *async* dan *sync*, *lag*,
  *LSN* (nomor posisi di WAL).
- **Analogi:** Surat biasa dibandingkan surat dengan tanda terima. Analogi
  berhenti di sini: pada replikasi, ribuan "surat" lewat tiap detik.
- **Mekanisme:**
  1. WAL ditulis di primary, dikirim, diterima, ditulis, lalu diterapkan replica.
  2. Async: jawaban ke aplikasi keluar sesudah primary menyimpan WAL.
  3. Sync: `synchronous_standby_names` menunjuk replica yang ditunggu.
  4. `synchronous_commit` menentukan sejauh mana ditunggu: `on` sampai WAL
     tersimpan di replica, `remote_apply` sampai sudah diterapkan.
- **Contoh konkret:** hands-on di bawah.
- **Salah kaprah umum:** "Sync berarti data langsung terlihat di replica."
  (hanya bila `remote_apply`). "Lag selalu nol bila jaringannya cepat."
- **Rangkuman:** async cepat tetapi bisa tertinggal; sync menunggu; ukur lag.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah toko memakai sync dengan satu replica agar tidak ada pesanan yang hilang. Tengah malam server replica mati. Apa yang dialami pelanggan yang memesan, dan mengapa?
- **Pertanyaan varian:** Laporan penjualan kemarin dibaca sekali tiap pagi dari replica. Apakah lag beberapa detik menjadi masalah?
- **Kriteria tuntas:** Pemesanan menggantung karena primary menunggu konfirmasi yang tidak akan datang; sync dengan satu replica menukar ketersediaan dengan keamanan data. Varian: tidak, data kemarin sudah lama sampai.
- **Jawaban keliru yang lazim:** "Tidak apa-apa, primary masih hidup."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila replica berhenti menerapkan perubahan sebentar, berapa baris yang terlihat di masing-masing server sesudah satu sisipan?
- **Perintah:**
  ```
  pr -c "select pg_wal_replay_pause()"
  pp -c "insert into pesanan (pemesan, menu_id) values ('Lina', 1)"
  pp -Atc "select count(*) from pesanan"; pr -Atc "select count(*) from pesanan"
  pp -c "select state, pg_wal_lsn_diff(sent_lsn, replay_lsn) as byte_belum_diterapkan from pg_stat_replication"
  pr -c "select pg_wal_replay_resume()"
  sleep 1; pr -Atc "select count(*) from pesanan"
  ```
- **Hasil diharapkan:** Primary punya satu baris lebih banyak daripada replica. `streaming` dengan selisih byte lebih dari `0`. Sesudah `resume`, jumlahnya sama.
- **Gerbang 2:** Data sudah dikirim tetapi belum diterapkan. Itulah lag.

Percobaan kedua (waktu tunggu `remote_apply`):
  ```
  pp -c "alter system set synchronous_standby_names = 'replica1'" -c "select pg_reload_conf()"
  pr -c "alter system set recovery_min_apply_delay = '3s'" -c "select pg_reload_conf()"
  printf "\\\\timing on\ninsert into pesanan (pemesan,menu_id) values ('a',1);\nset synchronous_commit = remote_apply;\ninsert into pesanan (pemesan,menu_id) values ('b',1);\n" | pp
  pr -c "alter system reset recovery_min_apply_delay" -c "select pg_reload_conf()"
  pp -c "alter system reset synchronous_standby_names" -c "select pg_reload_conf()"
  ```
`recovery_min_apply_delay` sengaja menunda penerapan. Sisipan pertama selesai
dalam beberapa milidetik, yang kedua kurang lebih 3 detik.
