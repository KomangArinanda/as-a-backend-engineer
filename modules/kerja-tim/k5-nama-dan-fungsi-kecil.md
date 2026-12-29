# K5. Penamaan dan fungsi kecil [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** nama yang menyatakan maksud dan fungsi yang mengerjakan satu hal membuat kode bisa dipahami tanpa bertanya kepada penulisnya.
- **Mekanisme:** ganti nama samar (`x`, `f`, `data2`) dengan nama yang menyebut isi atau tindakan; beri nama pada angka yang punya arti; pisahkan menghitung dari mencetak; setelah merapikan, jalankan masukan yang sama dan bandingkan hasilnya (*refactoring*: mengubah susunan, bukan perilaku).
- **Analogi:** label pada stoples dapur. Bedanya: nama di kode juga dipakai komputer, sehingga semua pemakainya harus ikut diganti.
- **Salah kaprah umum:** (1) "Kode pendek selalu lebih bersih." (2) "Komentar panjang bisa menggantikan nama yang buruk." (3) "Merapikan boleh sekalian mengubah perilaku."
- **Pendalaman:** [S] Pisahkan commit merapikan dari commit mengubah perilaku.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Sebuah fungsi parkir bernama `proses` membaca jam, menghitung tarif dengan angka `2000` dan `15000`, mencetak karcis, dan menulis catatan. Rancang pembagiannya dan nama-namanya, lalu jelaskan cara memastikan hasilnya tidak berubah.
- **Pertanyaan varian:** Teman memecah fungsi enam baris menjadi enam fungsi satu baris bernama `a` sampai `f`. Apakah kode itu kini lebih bersih? Jelaskan.
- **Kriteria tuntas:** fungsi terpisah per pekerjaan dengan nama tindakan, angka diberi nama, pemeriksaan dengan menjalankan masukan yang sama sebelum dan sesudah. Varian: tidak, ukuran kecil tidak berguna bila nama tidak menyatakan maksud dan pekerjaan terpecah tanpa alasan.
- **Jawaban keliru yang lazim:** "Cukup tambahkan komentar di atas `proses`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah nama diganti, apakah keluaran program berubah?
- **Perintah:**
  ```
  mkdir -p ~/labs/dasar/kerja-tim/coba-k5
  cd ~/labs/dasar/kerja-tim/coba-k5
  printf 'f() { echo $(( $1 * 2000 )); }\nf 3\n' > parkir.sh
  sh parkir.sh
  printf 'TARIF_PER_JAM=2000\nhitung_tarif() { echo $(( $1 * TARIF_PER_JAM )); }\nhitung_tarif 3\n' > parkir.sh
  sh parkir.sh
  ```
- **Hasil diharapkan:** keduanya mencetak `6000`.
- **Gerbang 2:** Mentee menjelaskan informasi apa yang kini terbaca dari kode tanpa bertanya.
