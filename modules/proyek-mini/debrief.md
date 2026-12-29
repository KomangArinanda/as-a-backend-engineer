# Debrief

## Jelaskan balik
1. Ceritakan perjalanan satu request pinjam buku, dari `curl` sampai baris tersimpan.
2. Mengapa perubahan skema ditulis sebagai migrasi, bukan diketik langsung di `psql`?
3. Bagian mana yang paling lama Anda kerjakan, dan apa yang akan Anda lakukan lebih dulu lain kali?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Klinik kampus meminta aplikasi janji temu. Dokter punya jadwal, tiap jadwal punya jumlah
  kursi, mahasiswa memesan dan boleh membatalkan. Klinik ingin tahu riwayat pembatalan." Rancang tabelnya,
  daftar endpoint-nya, dan sebutkan aturan mana Anda letakkan di validasi input, di service, dan di database.
- **Kriteria tuntas:** (1) Jadwal dan pemesanan menjadi tabel terpisah dengan foreign key; pembatalan
  ditandai (kolom waktu atau status), bukan menghapus baris. (2) Endpoint memakai kata benda dan metode yang
  sesuai; pembatalan dan pemesanan penuh punya status gagal yang dibedakan (`404`, `409`, `400`). (3) Format
  input di DTO, aturan yang bergantung pada data tersimpan (kursi habis, batal dua kali) di service, dan
  batas yang tidak boleh dilanggar dari jalur mana pun di constraint database. (4) Menyebut satu
  keterbatasan atau pertanyaan yang harus ditanyakan ke klinik. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Semua poin [W] di `review.md` lolos.
- Dua skenario Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.
