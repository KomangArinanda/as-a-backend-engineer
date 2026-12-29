# K4. Invalidasi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Jadwal ujian diubah di bagian akademik, tetapi foto jadwal
  lama masih beredar di grup chat.
- **Inti:** Setiap kali sumber berubah, buang salinannya. Namanya invalidasi.
- **Istilah:** *stale* atau basi (salinan sudah berbeda dari sumber), *commit*
  (saat perubahan database sah dan terlihat oleh yang lain), *rollback*
  (perubahan dibatalkan), *jalur tulis* (setiap bagian yang bisa mengubah data).
- **Analogi:** Mencabut pengumuman lama. Analogi berhenti di sini: bisa ada
  orang yang sedang menyalin pengumuman lama dan menempelkannya lagi.
- **Mekanisme:**
  1. Ubah database.
  2. Tunggu commit.
  3. `DEL` key.
  4. Pembaca berikutnya miss dan mengambil nilai baru.
- **Mengapa membuang, bukan mengganti:** dua pengubah bisa sampai ke cache
  dalam urutan terbalik. `DEL` tidak membawa nilai.
- **Mengapa sesudah commit:** bila `DEL` dilakukan sebelumnya, pembaca bisa
  mengisi cache lagi dengan nilai lama.
- **Celah:** pembaca yang sudah memegang nilai lama bisa menyimpannya sesudah
  `DEL`. Karena itu TTL tetap dipasang.
- **Di Spring:** bila perubahan berada dalam method `@Transactional` (commit
  terjadi saat method selesai), jalankan `DEL` pada `afterCommit`.
- **Salah kaprah:** "TTL saja cukup." "Hanya aplikasi yang mengubah data."
- **Rangkuman:** commit, lalu buang; semua jalur tulis; TTL sebagai batas.
- **Pendalaman:** [B] Invalidasi lewat outbox atau change data capture.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Key sudah di-`DEL`, lalu perubahan di database ternyata
  di-rollback. Apa akibatnya bagi pembeli? Bandingkan dengan program yang sudah
  menyimpan harga baru ke cache sebelum rollback.
- **Pertanyaan varian:** Salinan disimpan dengan TTL 10 menit. Empat menit
  kemudian harga berubah, tetapi `DEL` gagal karena Redis tidak bisa dihubungi
  sesaat. Isi Redis tidak hilang. Paling lama berapa menit lagi harga lama
  tampil?
- **Kriteria tuntas:** `DEL` hanya menimbulkan satu miss tambahan; menyimpan
  harga baru membuat cache menampilkan harga yang tidak pernah sah. Varian: 6
  menit.
- **Jawaban keliru yang lazim:** "Hapus seluruh isi Redis setiap ada perubahan."

## Hands-on
- **Persiapan penjelasan:** satu terminal memerankan dua orang: pembaca yang
  lambat dan pengubah harga. `lama=$(...)` menyimpan hasil query ke variabel.
- **Prediksi (pertanyaan ke mentee):** Pembaca mengambil harga lama. Pengubah
  mengubah database dan membuang key. Baru kemudian pembaca menyimpan. Berapa
  lama lagi salinan itu bisa bertahan, dan perintah apa yang menunjukkannya?
- **Perintah:**
  ```
  lama=$(pm -At -c "SELECT harga FROM produk WHERE id = 8")    # pembaca: miss, baca database
  pm -q -c "UPDATE produk SET harga = 9999 WHERE id = 8"       # pengubah: commit
  rc DEL latihan:harga:8                                       # pengubah: invalidasi
  rc SET latihan:harga:8 "$lama" EX 300                        # pembaca: terlambat menyimpan
  pm -At -c "SELECT harga FROM produk WHERE id = 8"
  rc GET latihan:harga:8
  rc TTL latihan:harga:8
  ```
- **Kembalikan data:**
  ```
  pm -q -c "UPDATE produk SET harga = 10800 WHERE id = 8"
  rc DEL latihan:harga:8
  ```
- **Hasil diharapkan:** database `9999.00`, cache `10800.00`, `TTL` paling
  banyak `300`. `DEL` pertama menjawab `0` bila key belum ada.
- **Gerbang 2:** Invalidasi mempersempit waktu basi, tidak selalu menutupnya.
  Putuskan berapa lama basi yang masih dapat diterima.
