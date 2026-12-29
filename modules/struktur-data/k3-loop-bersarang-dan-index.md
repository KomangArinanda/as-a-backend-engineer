# K3. Loop bersarang dan index [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Loop di dalam loop mengalikan biaya. Pencarian linear di dalam loop menjadi O(n × m). **Index** pada database adalah struktur tambahan agar pencarian tidak memeriksa semua baris.
- **Mekanisme:** Bila loop dalam hanya mencari pasangan, bangun `Map` atau `Set` sekali sebelum loop luar, lalu cari di dalamnya: O(n + m). Pemanggilan seperti `contains`, `indexOf`, dan `stream().filter` juga loop walau tidak terlihat. Index database menyimpan nilai kolom secara terurut berbentuk pohon (B-tree pada PostgreSQL), dengan biaya tempat dan penulisan tambahan. TODO(verify): perilaku index di database tidak dijalankan di modul ini (diukur pada Track 3).
- **Analogi:** Mencari alamat tiap tamu dengan membuka seluruh buku alamat dari halaman pertama, dibandingkan membuat daftar berabjad sekali. Analogi berhenti di pembaruan: index database diperbarui otomatis saat data berubah.
- **Salah kaprah umum:** (1) "Hanya ada satu `for`, jadi O(n)." Periksa isi method yang dipanggil. (2) "Semua loop bersarang buruk." Bila memang harus mengolah tiap pasangan, hasilnya sebanyak itu pula. (3) "Index dipasang di semua kolom saja."

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Method mencetak nama kota untuk tiap pesanan dengan `daftarKota.stream().filter(...).findFirst()` di dalam loop pesanan. Ada 5 ribu kota dan 20 ribu pesanan. Berapa perkiraan langkah terburuknya, dan bagaimana mengubahnya?
- **Pertanyaan varian:** Program mencetak jadwal setiap tim melawan setiap tim lain. Apakah loop bersarangnya perlu diganti Map? Mengapa?
- **Kriteria tuntas:** Sekitar 100 juta (20 ribu × 5 ribu; rata-rata separuhnya). Bangun `Map<idKota, Kota>` sekali, sekitar 5 ribu + 20 ribu langkah. Varian: tidak, semua pasangan memang keluaran yang diminta.
- **Jawaban keliru yang lazim:** "20 ribu + 5 ribu langkah" untuk kode lama. "Stream otomatis cepat."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sesudah menjalankan program sekali, mentee akan mengganti `20_000` menjadi `40_000`. Berapa kira-kira jumlah perbandingan loop bersarang dan cek Set untuk ukuran itu?
- **Perintah:**
  ```
  mkdir -p ~/labs/struktur-data/coba
  cd ~/labs/struktur-data/coba
  cp <path-repo>/modules/struktur-data/aset/contoh/Pasangan.java .
  java -Xmx256m Pasangan.java
  ```
- **Hasil diharapkan:** kolom hitungan persis: `499500`/`1000`, `49995000`/`10000`, `199990000`/`20000`; sesudah diganti `40_000`: `799980000`/`40000`. Waktu (ms) berbeda antar mesin; loop bersarang tumbuh kira-kira empat kali saat data dua kali lipat, walau hasil waktunya tidak selalu pas.
- **Gerbang 2:** Mentee menghitung rasio kolom `loop-bersarang` antara 10.000 dan 20.000 dan menjelaskan asalnya.
