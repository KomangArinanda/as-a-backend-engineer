# K4. JIT, warm-up, dan class loading [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** JVM tidak langsung cepat. Di awal ia menjalankan bytecode dengan
  **interpreter** (langsung jalan tapi lambat). Ia menghitung seberapa sering
  tiap method dipanggil, lalu mengompilasi method yang **panas** menjadi kode
  mesin dengan **JIT compiler** (Just-In-Time). Karena itu service yang baru
  start paling lambat di menit pertama, lalu makin cepat. Itu disebut **warm-up**.
  Pasangannya adalah **class loading**: kelas dimuat saat pertama kali
  dibutuhkan, bukan semua di awal, dan dicari di **classpath**.
- **Mekanisme:** Alur sebuah method: dipanggil beberapa kali (interpreter),
  lalu dikompilasi cepat tanpa banyak optimasi, lalu yang paling panas
  dikompilasi lagi dengan optimasi penuh. Class loader mencari kelas di
  classpath (folder atau jar). Kalau kelas ada saat compile tetapi tidak ada di
  runtime: `NoClassDefFoundError`. Kalau kelasnya ada tetapi versinya berbeda
  dan method yang dicari tidak ada: `NoSuchMethodError`. Dua error ini hampir
  selalu masalah classpath atau konflik versi, bukan bug logika.
- **Analogi:** koki baru membaca resep pelan-pelan di hari pertama. Setelah
  hafal, ia memasak cepat tanpa membuka resep. Analogi ini berhenti di satu
  hal: JVM menghafal dari data nyata yang sedang berjalan, jadi hasil
  optimasinya bergantung pada trafik yang kamu kirim.
- **Contoh konkret:** setelah deploy, health check langsung lulus dan load
  balancer mengirim trafik penuh. Satu-dua menit pertama p99 latensi tinggi,
  lalu turun sendiri tanpa error apa pun. Itu warm-up, bukan bug.
- **Salah kaprah umum:** (1) "Lambat setelah deploy berarti ada bug."
  Bandingkan: warm-up membaik sendiri, leak memburuk seiring waktu. (2) "Semua
  kelas dimuat saat start." Dimuat saat pertama dipakai, jadi request pertama
  yang menyentuh fitur baru bisa lebih lambat. (3) "`NoClassDefFoundError` itu
  kode salah." Biasanya jar atau classpath yang berbeda antara build dan
  server (cek `1-01`: scope dan fat jar).
- **Pendalaman:** [S] mengurangi warm-up: request pemanasan sebelum menerima
  trafik, naikkan trafik bertahap (ramp-up). [B] Class Data Sharing dan native
  image untuk start lebih cepat.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Setelah deploy, selama dua menit pertama p99 latensi tiga
  detik, lalu turun jadi 200 ms dan stabil. Tidak ada error. Satu rekan bilang
  "ada memory leak", rekan lain bilang "ada bug performa". Apa dugaanmu dan
  bagaimana kamu membedakannya dari leak?
- **Pertanyaan varian:** Di server muncul `NoClassDefFoundError` untuk kelas
  yang jelas ada saat build. Apa penyebab yang paling mungkin, dan bagaimana
  kamu menyelidikinya?
- **Kriteria tuntas:** Warm-up JIT: kode awal masih diinterpretasi, lalu
  dikompilasi saat panas. Pembeda dari leak: warm-up membaik sendiri dan memori
  stabil, leak memburuk seiring waktu dan titik terendah memori naik. Mitigasi:
  request pemanasan atau ramp-up trafik. Varian: kelas ada saat compile tetapi
  tidak ada di classpath runtime (jar tidak lengkap, scope dependency salah,
  atau konflik). Selidiki dengan melihat isi jar dan log pemuatan kelas.
- **Jawaban keliru yang lazim:** "Restart service lagi." "Tambah thread."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Method yang sama dipanggil 100.000 kali
  per ronde, delapan ronde berturut-turut. Apakah waktu tiap ronde sama? Lalu
  apa yang terjadi kalau JIT dimatikan dengan `-Xint`?
- **Perintah:**
  ```
  cd ~/labs/jvm-lab && mkdir -p warm && cd warm
  ```
  Simpan `Warm.java`: method `hitung(int x)` berisi loop 50 iterasi
  (`h = h * 31 + (x ^ i)`), dipanggil 100.000 kali per ronde, 8 ronde, cetak
  waktu per ronde dalam mikrodetik (`System.nanoTime()`), dan pakai hasilnya
  supaya tidak dihapus compiler. Lalu:
  ```
  javac Warm.java
  java Warm
  java -Xint Warm | head -2
  ```
  Untuk class loading, buat dua kelas: `Main` memanggil `Util.salam()`.
  ```
  javac Main.java Util.java && java Main
  rm Util.class
  java Main
  java -Xlog:class+load:file=load.log Main; wc -l load.log
  ```
- **Hasil diharapkan:** `Warm`: ronde pertama paling lambat, ronde berikutnya
  turun dan stabil (kurang lebih 30-50% lebih lambat di ronde pertama; angka
  berbeda per mesin). Dengan `-Xint` tiap ronde jauh lebih lambat (belasan kali
  lipat) dan tidak membaik. Setelah `Util.class` dihapus, `java Main` gagal
  dengan `NoClassDefFoundError: Util`. Log pemuatan kelas berisi ratusan
  baris. TODO(verify): ulang di VPS 1-2 CPU.
- **Gerbang 2:** Kalau mentee memprediksi semua ronde sama: tanya apa yang
  JVM ketahui di ronde pertama dan apa yang ia ketahui di ronde kelima.
  Untuk `NoClassDefFoundError`: "Kapan kelas `Util` dicari, saat `javac` atau
  saat `java` berjalan?" Keduanya, dan classpath yang berbeda memberi hasil
  berbeda.
