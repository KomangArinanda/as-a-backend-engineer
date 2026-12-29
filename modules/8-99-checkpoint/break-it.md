# Break-it

Hanya di lab (`~/labs/track8/8-99`, project Compose `idp-lab-8-99`). Mentor menjalankan skill `preflight`
(kategori Break-it) dulu dan memastikan tugas mandiri sudah lolos review hasil. Muat perkakas:
`. $A/bantu.sh`. Jangan membuka `rusak.sh` sebelum selesai mendiagnosis.

## Skenario: "Saya menekan Pesan sekali, pesanannya dua"
- **Prasyarat:** kedua instance terdaftar di pintu depan, sehat, dan `siap` berhasil.
- **Sabotase (perintah):** seorang rekan memasang perubahan sesudah perbaikan Anda. Baris pertama menghitung
  pesanan Rina sebelum perubahan.
  ```
  pm -tAc "SELECT count(*) FROM pesanan WHERE pemilik = 'rina'"
  sh $A/rusak.sh 1
  for i in 1 2 3 4; do curl -s -w ' %{http_code}\n' -X POST -H "$RINA" $G/api/pesanan; done
  sleep 3
  pm -tAc "SELECT count(*) FROM pesanan WHERE pemilik = 'rina'"
  ```
  Beri tahu mentee: "Empat kali menekan Pesan, semua berhasil. Hitung sendiri pesanannya." Jika `rusak.sh`
  melaporkan konfigurasi ditolak, mentee sudah punya `location = /api/pesanan` sendiri; ganti namanya sementara.
- **Gejala:** empat jawaban `201`, tetapi jumlah pesanan bertambah lebih dari empat (biasanya lima). Salah satu
  jawaban datang sesudah kurang lebih 2 detik.
- **Petunjuk 1 (penuntun):** Untuk request yang lambat, berapa instance yang menerimanya?
  (`docker compose logs web --tail 10`)
- **Petunjuk 2 (arah):** Cari konfigurasi pintu depan yang baru, termasuk di folder `nginx/tambahan/`. Apa yang
  dilakukan Nginx ketika sebuah instance terlalu lama menjawab?
- **Akar masalah:** batas diam 2 detik lebih pendek daripada waktu kerja instance yang lambat, dan
  `non_idempotent` mengizinkan Nginx mengirim ulang `POST`. Instance pertama tetap menyelesaikan pekerjaannya,
  sehingga satu permintaan menghasilkan dua pesanan. Batas waktu habis tidak berarti pekerjaan batal.
- **Perbaikan benar:** jangan izinkan pengulangan otomatis untuk request yang tidak idempotent. Hapus kata itu,
  lalu ulangi buktinya.
  ```
  sed -i.bak 's/ non_idempotent//' nginx/tambahan/tambahan.conf && rm nginx/tambahan/tambahan.conf.bak
  muat
  pm -tAc "SELECT count(*) FROM pesanan WHERE pemilik = 'rina'"
  for i in 1 2 3 4; do curl -s -o /dev/null -w '%{http_code}\n' -X POST -H "$RINA" $G/api/pesanan; done
  sleep 3
  pm -tAc "SELECT count(*) FROM pesanan WHERE pemilik = 'rina'"
  ```
  Jumlahnya bertambah tepat empat, tetapi satu jawaban `504`, padahal pesanannya tetap tersimpan. Client yang
  menekan lagi akan membuat pesanan ganda. Perbaikan lengkap: batas waktu yang masuk akal dan kunci
  `Idempotency-Key` yang dikenali server (modul 6-06). Cukup dijelaskan, tidak perlu ditulis.
  **Bukan perbaikan:** menonaktifkan tombol di aplikasi, atau mematikan instance yang lambat saja.
- **Pemulihan lab:**
  ```
  sh $A/rusak.sh pulih
  ```
- **Pertanyaan pencegahan:** "Request mana di toko ini yang aman dikirim dua kali, dan bagaimana Anda
  memeriksanya sebelum mengubah aturan pengulangan?"
