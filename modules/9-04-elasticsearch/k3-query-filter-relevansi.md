# K3. Query, filter, dan relevansi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Query** bertanya "seberapa cocok?" dan memberi skor. **Filter**
  bertanya "lolos atau tidak?" tanpa skor.
- **Istilah:** **Relevansi**: seberapa cocok dokumen dengan pencarian,
  dinyatakan dengan `_score`. `match`: pencarian yang mengolah kata yang diketik
  dengan analyzer. `term`: pencarian nilai persis, tanpa analyzer.
- **Mekanisme:** `match` dipakai pada `text`; `term` pada `keyword`, angka, dan
  boolean. `match` dengan beberapa kata secara bawaan cukup cocok salah satu
  (`OR`); `"operator": "and"` mewajibkan semua. Query `bool` menggabungkan:
  `must` (wajib, memberi skor), `filter` (wajib, tanpa skor), `should` (menambah
  skor), `must_not` (dilarang). Bila ada `must` atau `filter`, `should` secara
  bawaan tidak wajib.
- **Analogi:** Panitia lomba: syarat pendaftaran meloloskan atau menolak, juri
  memberi nilai. Analogi berhenti di sini: `_score` bukan nilai mutu barang.
- **Contoh konkret:** Cari "jaket hujan" (`must` + `match`), stok ada dan merek
  tertentu (`filter` + `term`).
- **Salah kaprah umum:** (1) "`term` lebih teliti, jadi pakai untuk semua."
  (2) "`should` berarti wajib." (3) "Skor bisa dibandingkan antar pencarian."
- **Sumber:**
  https://www.elastic.co/docs/reference/query-languages/query-dsl/query-filter-context ,
  https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-bool-query ,
  https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-match-query ,
  https://www.elastic.co/docs/reference/query-languages/query-dsl/query-dsl-term-query ,
  https://www.elastic.co/docs/reference/elasticsearch/index-settings/similarity

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Pengguna mencari "jaket". Hanya ukuran L dan yang stoknya ada
  yang boleh tampil. Produk berlabel diskon sebaiknya lebih atas, tetapi produk
  tanpa diskon tetap tampil. Di bagian `bool` mana tiap syarat?
- **Pertanyaan varian:** Pengguna mencari "tenda" lalu memilih kategori
  "Masak"; hasilnya kosong. Rekan mengusulkan memindahkan kategori ke `should`
  agar selalu ada hasil. Setuju?
- **Kriteria tuntas:** "jaket" `must` + `match`; ukuran dan stok `filter`;
  diskon `should`. Varian: tidak; kategori adalah pilihan pengguna, dan di
  `should` barang dari kategori lain ikut tampil. Tampilkan bahwa hasil kosong
  dan tawarkan melepas pilihan kategori.
- **Jawaban keliru yang lazim:** "Semua syarat taruh di `must`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga produk: A "Tenda Dome" stok 0, B
  "Tenda Lipat" stok 3, C "Matras Lipat" stok 5. `must` match "tenda lipat"
  (bawaan `OR`), `filter` stok lebih dari 0. Mana yang lolos?
- **Perintah:**
  ```
  cd ~/labs/track9/9-04
  printf 'A:\nB:\nC:\n' > k3.txt
  ```
  Isi tiap baris dengan "lolos" atau "tidak" beserta alasannya.
- **Hasil diharapkan:** A tidak (stok), B lolos (dua kata cocok), C lolos (satu
  kata cocok). B diperkirakan di atas C. Ini penalaran, bukan hasil server.
- **Gerbang 2:** Apa yang berubah bila ditambah `"operator": "and"`?
