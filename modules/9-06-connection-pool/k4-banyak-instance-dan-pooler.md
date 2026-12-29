# K4. Total koneksi lintas instance dan pooler [W/S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Tiap cabang toko memesan sepuluh kursi dari gedung yang sama,
  dan kursi gedung itu terbatas.
- **Inti:** Database melihat jumlah koneksi dari semua instance dan alat lain.
  Total = jumlah instance x ukuran pool, ditambah alat admin dan job.
- **Istilah:** *`max_connections`* (batas koneksi database), *slot cadangan*
  (disisihkan untuk superuser), *pooler* [S] (program perantara yang menampung
  banyak koneksi aplikasi dan memakai sedikit koneksi database).
- **Analogi:** Parkiran gedung bersama. Analogi berhenti di sini: koneksi yang
  menganggur pun tetap menempati tempat.
- **Mekanisme:**
  1. Kurangi `max_connections` dengan slot cadangan dan jatah alat lain.
  2. Bagi sisanya dengan jumlah instance paling banyak yang mungkin hidup.
  3. Pool HikariCP bawaan menjaga semua koneksinya tetap terbuka.
- **Contoh konkret:** dua instance berpool 10 pada batas 20 dengan 3 cadangan.
- **Salah kaprah umum:** "Instance yang sepi tidak memakai koneksi." "Naikkan
  saja `max_connections`"; tiap koneksi memakai memori database.
- **Pendalaman [S]:** pooler seperti PgBouncer mode transaction meminjamkan
  koneksi database hanya selama satu transaksi, sehingga pengaturan per sesi
  (`SET`) tidak bisa diandalkan. Lab ini tidak menjalankannya. TODO(verify)
- **Rangkuman:** jumlahkan semua; sisakan cadangan; pooler bila instance banyak.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Database melayani dua aplikasi berbeda. Aplikasi pertama 3 instance berpool 8, aplikasi kedua akan ditambah. Batas database 50 dengan 3 cadangan. Informasi apa yang Anda perlukan sebelum menentukan pool aplikasi kedua?
- **Pertanyaan varian:** Seorang rekan memasang `minimum-idle=0` pada semua instance. Apakah risiko kehabisan koneksi hilang?
- **Kriteria tuntas:** Pemakaian aplikasi pertama 24, sisa 23; perlu jumlah instance terbanyak aplikasi kedua (termasuk saat bertambah), alat admin dan job, serta kebutuhan menurut hukum Little. Varian: tidak; saat ramai setiap pool tetap tumbuh sampai maksimum.
- **Jawaban keliru yang lazim:** "Setiap aplikasi boleh 47, karena batasnya 50."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Batas database 20, 3 di antaranya cadangan superuser. Dua instance berpool bawaan menyala tanpa request. Berapa koneksi milik masing-masing?
- **Perintah:**
  ```
  nyala2; sleep 2
  pm -At -c "select application_name, count(*) from pg_stat_activity where usename='kasir' group by 1 order by 1"
  docker compose exec -T -e PGPASSWORD="$DB_PASSWORD" db psql -h 127.0.0.1 -U kasir -d idplab -c 'select 1'
  mati
  ```
- **Hasil diharapkan:** `kasir-58960|10` dan `kasir-58961|7`, lalu `psql` ditolak dengan `remaining connection slots are reserved for roles with the SUPERUSER attribute`.
- **Gerbang 2:** Tanpa satu request pun, jatah untuk pengguna biasa (17) sudah habis, dan instance B tidak mendapat penuh.
