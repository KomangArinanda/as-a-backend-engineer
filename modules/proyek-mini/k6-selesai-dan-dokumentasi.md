# K6. Menyelesaikan dan mendokumentasikan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Aplikasi selesai bila orang lain dapat menjalankannya, tahu perilakunya, dan tahu batasnya, tanpa bertanya kepada pembuatnya.
- **Mekanisme:** Periksa dari database kosong, uji jalur gagal (bukan hanya jalur sukses), pastikan rahasia tidak ikut tersimpan, lalu tulis README: menjalankan, endpoint, aturan, keterbatasan.
- **Analogi:** Resep masakan: bahan yang harus disiapkan sendiri ditulis. Berhenti di sini: resep perangkat lunak bisa diuji dengan mengikutinya di folder bersih.
- **Contoh konkret:** Rekan menjalankan jar tanpa `.env`: `password authentication failed for user "idp"`.
- **Salah kaprah umum:** (1) "Di komputer saya jalan, berarti selesai." (2) "Keterbatasan sebaiknya disembunyikan."
- **Pendalaman:** [S] CI menjalankan pemeriksaan otomatis (Track 5).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Anda menambahkan satu field wajib pada request membuat buku. Bagian README mana yang perlu diperiksa, dan bagaimana Anda tahu contoh lamanya masih benar?
- **Pertanyaan varian:** Mengapa password tidak ditulis di README walau hanya untuk latihan, dan apa gantinya?
- **Kriteria tuntas:** Endpoint (contoh isi request) dan Aturan; contoh lama dijalankan ulang, kini ditolak `400`, lalu diperbarui. Varian: kebiasaan itu terbawa ke proyek nyata dan riwayat sulit dihapus; tulis nama variabel dan contoh kosong.
- **Jawaban keliru yang lazim:** "README tidak terpengaruh perubahan kode."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apa yang terjadi bila aplikasi dijalankan dari folder tanpa `.env`?
- **Perintah:**
  ```
  mati; mkdir -p ../coba-rekan && cp target/pinjam-0.0.1-SNAPSHOT.jar ../coba-rekan/
  (cd ../coba-rekan && java -Xmx256m -jar pinjam-0.0.1-SNAPSHOT.jar > run.log 2>&1)
  grep -m1 -o 'FATAL: password.*' ../coba-rekan/run.log
  ```
- **Hasil diharapkan:** Aplikasi berhenti sendiri; `grep` menampilkan `FATAL: password authentication failed for user "idp"`.
- **Gerbang 2:** Mentee menjelaskan apa yang harus ditulis di README agar rekan tidak mengalami itu.
