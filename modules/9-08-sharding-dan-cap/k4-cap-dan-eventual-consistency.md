# K4. CAP theorem dan eventual consistency [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Masalahnya:** dua cabang toko mencatat stok, lalu teleponnya putus.
- **Inti:** saat jaringan terbelah (*partition*), sistem bersalinan harus memilih:
  menjaga jawaban selalu terbaru (*consistency*) atau tetap menjawab
  (*availability*). Di luar gangguan, pilihan itu tidak muncul.
- **Istilah:** *replica* (ingatkan 9-07), *network partition*, *consistency*,
  *availability*, *eventual consistency*.
- **Analogi:** dua buku stok di dua cabang. Analogi berhenti di sini: komputer
  tidak bisa membedakan server mati dari jaringan putus.
- **Mekanisme:**
  1. Perubahan di `s0` dikirim ke `s1` lewat jaringan khusus.
  2. Jaringan putus: `s0` menerima tulisan, `s1` masih menjawab dengan data lama.
  3. Jaringan tersambung: `s1` mengambil yang tertinggal.
  4. Alternatif: tulisan ditahan sampai salinan mengonfirmasi (*sync*).
- **Salah kaprah umum:** "Pilih dua dari tiga, lalu buang P." (partisi tidak bisa
  dipilih untuk tidak terjadi). "Consistency di CAP sama dengan C di ACID."
- **Rangkuman:** partisi pasti mungkin; pilih per jenis data; eventual consistency
  menjamin salinan akhirnya sama bila tulisan berhenti dan jaringan pulih.

Hands-on memakai *logical replication* (menyalin perubahan baris tabel tertentu),
berbeda dari replikasi penuh di 9-07. TODO(mentor): tambahkan contoh PACELC bila perlu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pemesanan kursi bioskop punya salinan di dua kota dan sambungan antarkota putus. Apakah kedua kota boleh terus menjual kursi film yang sama? Jelaskan pilihan Anda dan biayanya.
- **Pertanyaan varian:** Bagaimana dengan penghitung jumlah penonton tayangan video?
- **Kriteria tuntas:** Kursi: pilih consistency, satu pihak menolak penjualan agar kursi tidak terjual dua kali; biayanya ada pelanggan yang ditolak. Penghitung: boleh tetap menerima dan disamakan kemudian.
- **Jawaban keliru yang lazim:** "Pilih consistency dan availability sekaligus."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Jaringan replikasi diputus, lalu diskon di `s0` diubah. Apa yang dibaca dari `s1`, dan apakah perubahan di `s0` ditolak?
- **Perintah:**
  ```
  q0 -c "insert into promo values ('HEMAT', 10)"; sleep 2; q1 -c "select * from promo"
  docker network disconnect idp-lab-9-08_repl "$(docker compose ps -q s1)"
  q0 -c "update promo set diskon = 25 where kode = 'HEMAT'"
  q0 -Atc "select diskon from promo"; q1 -Atc "select diskon from promo"
  docker network connect idp-lab-9-08_repl "$(docker compose ps -q s1)"
  sleep 10; q1 -Atc "select diskon from promo"
  ```
- **Hasil diharapkan:** Awalnya `s1` menampilkan `10`. Saat terputus, `UPDATE 1` berhasil, `s0` menjawab `25`, `s1` menjawab `10`. Sesudah tersambung, `s1` menjawab `25` (kurang lebih dalam beberapa detik).
- **Gerbang 2:** `s1` tetap menjawab, tetapi dengan data lama. Itu pilihan availability.
