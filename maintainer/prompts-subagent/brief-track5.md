# Brief tambahan Track 5 (Testing)

Baca DULU `<REPO>/maintainer/prompts-subagent/brief-common.md` lalu `brief-track4.md` (konvensi proyek Spring, keselamatan,
port, lint). Untuk Track 5 pakai `track: 5` di frontmatter. Semua konvensi Track 4 berlaku kecuali yang diubah di bawah.
Slide sumber untuk Track 5 TIDAK ada: rancangan ada di `maintainer/roadmap-track-3-6.md` bagian "Track 5". Baca tabel level
di sana dan jadikan itu tulang punggung semua modul.

## Pesan utama yang harus konsisten di semua modul
| Level | Nyata | Di-mock | Menjawab |
|---|---|---|---|
| Unit service | logika service | repository, outbound | aturan bisnis |
| Unit controller (slice web) | routing, JSON, validasi, error | service | kontrak HTTP |
| Unit repository (slice data) | query, constraint, DB nyata (container) | tidak ada | SQL dan skema |
| Integration | semua layer, DB nyata | hanya outbound | layer bekerja bersama |
| Automation API | service berjalan di Compose, dipanggil lewat HTTP | tidak ada (atau stub outbound) | rilisan memenuhi kontrak |
Mock repository tidak menguji SQL. Tiap modul menyebut level-nya, apa yang nyata, apa yang di-mock, dan kapan dipilih.
Tiap Break-it Track 5 menunjukkan bug yang LOLOS di level yang salah dan TERTANGKAP di level yang benar.

## Aplikasi contoh
Domain: `customers`, `orders`, `order_items` (skema 3-02, lihat juga `modules/4-03-jpa-internals/aset/`), service pesanan dengan
aturan bisnis kecil (hitung total, diskon, transisi status), `PaymentClient` sebagai outbound HTTP. Tiap modul self-contained:
sediakan source aplikasi yang diperlukan di `aset/` (salin dari aset modul prasyarat Track 5 bila sudah ada, jangan
mengandalkan modul Track 4 yang mungkin belum ada). Target belajar (tes) ditulis mentee lewat `cat > ... <<'EOF'`.
Jaga jumlah berkas aset kecil. Folder kerja mentee: `~/labs/spring/<id>/`.

## Versi referensi: verifikasi, jangan percaya tutorial lama
Seri Boot referensi memakai starter test modular, paket baru untuk anotasi slice, `@MockitoBean` pengganti `@MockBean`,
Jackson baru, Testcontainers versi baru (nama kelas dan modul berubah), `@ServiceConnection`. Verifikasi nama dependency,
paket, dan anotasi dengan menjalankannya. Jangan menulis nomor versi di `.md`; versi dikelola BOM Boot. Bila Boot tidak
mengelola versi suatu library (mis. WireMock), tulis cara mentee mencari versi dan tandai TODO(verify).

## Keselamatan tambahan Track 5
- Testcontainers memakai Docker. Sebelum mulai catat `docker ps -a -q` dan `docker volume ls -q` dan `docker network ls -q`.
  Di akhir pastikan semua yang kamu buat hilang (container berlabel `org.testcontainers`, project `idp-lab-<id>`). Hapus HANYA
  yang tidak ada di daftar awal dan yang kamu buat sendiri. Jangan menyentuh container pengguna (`my-app`, `postgres`, `redis`,
  `brain-pgvector`, `mysql-local`, `postgres-db`), jangan port 5432/5433/6379.
- Modul tes tidak perlu DB dari 3-01. Pakai container PostgreSQL milik Testcontainers atau Compose `idp-lab-<id>`.
- Subagent lain mungkin berjalan paralel. Jangan menjalankan `make-catalog.sh` dan jangan mengubah `modules/index.md`,
  README, roadmap. Hanya sentuh `modules/<id modulmu>/`.
- Port: app `585<n>0` (5-01 -> 58510 ... 5-06 -> 58560), DB Compose `5645<n>`.

## Hal khusus Track 5
- Tiap modul memuat satu tes yang SENGAJA gagal (Break-it) dan menunjukkan pesan gagal yang dibaca mentee.
- Tes harus deterministik: tanpa `Thread.sleep` untuk menunggu, tanpa bergantung urutan tes, tanpa jam sistem (inject Clock).
- Hitung waktu eksekusi yang dilaporkan sebagai "kurang lebih" dan bergantung mesin.
- Tulis di `CATATAN.md` mentee: tabel "level, yang nyata, yang di-mock, kapan dipakai" yang diisi sendiri.
