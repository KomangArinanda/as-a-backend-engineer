# K4. Titik jenuh, bottleneck, dan headroom [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
Sampaikan bertahap sesuai `protocol/explain.md`.
- **Masalahnya:** Satu kasir sanggup 2 pembeli per menit. Apa yang terjadi bila
  datang 3 per menit?
- **Inti:** Menambah beban menaikkan throughput sampai titik jenuh. Sesudahnya
  yang naik hanya antrean dan latency. Penyebab batas itu disebut bottleneck.
- **Istilah:** *titik jenuh* (throughput tidak naik lagi), *bottleneck* (bagian
  yang pertama penuh), *headroom* (kapasitas cadangan yang sengaja disisakan).
- **Analogi:** Leher botol. Analogi berhenti di sini: sesudah dilebarkan,
  leher sempit berikutnya muncul di tempat lain.
- **Mekanisme:**
  1. Naikkan concurrency bertahap, catat throughput dan latency.
  2. Cari sumber daya yang penuh: antrean pool, CPU aplikasi, CPU database.
  3. Ubah satu hal, ukur lagi.
  4. Tetapkan kapasitas = puncak / batas pemakaian.
- **Contoh konkret:** Puncak 140 per detik, batas pemakaian 70% = perlu sanggup 200.
- **Salah kaprah umum:** "Hitungan di kertas sudah cukup." "Kapasitas boleh
  dipakai 100%."
- **Rangkuman:** cari titik jenuh; buktikan bottleneck; sisakan headroom.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Dua instance aplikasi bersama-sama terukur sanggup 400 request per detik, dan beban puncak 250. Kelihatannya aman. Pada jam puncak satu instance mati. Apa akibatnya, dan apa yang seharusnya dihitung sejak awal?
- **Pertanyaan varian:** Throughput berhenti di 300 per detik, CPU database 95%, CPU aplikasi 20%, dan tidak ada antrean yang mengecil ketika instance aplikasi ditambah. Mengapa?
- **Kriteria tuntas:** Sisa kapasitas sekitar 200, lebih kecil dari 250, sehingga antrean tumbuh; kapasitas harus cukup dengan satu instance hilang. Varian: bottleneck di database; menambah instance aplikasi tidak menambah tenaga database.
- **Jawaban keliru yang lazim:** "Aman, karena 250 masih jauh di bawah 400."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Dengan pool 2, apa yang terjadi pada throughput bila concurrency dinaikkan dari 2 menjadi 10, lalu 20?
- **Perintah:**
  ```
  export POOL=2; nyala
  java -Xmx128m Beban.java serentak=10 detik=5 > /dev/null
  for c in 1 2 10 20; do echo "serentak=$c"; java -Xmx128m Beban.java serentak=$c detik=8; done
  unset POOL; mati
  ```
- **Hasil diharapkan:** Throughput kurang lebih 18, 36, 38, 38; `rata_rata` kira-kira 55, 55, 260, 520 milidetik.
- **Gerbang 2:** Titik jenuh sekitar 2 request bersamaan; sesudahnya hanya latency yang naik.
