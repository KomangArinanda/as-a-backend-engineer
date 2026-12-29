# K2. Mapping: text atau keyword [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Mapping** adalah aturan tipe tiap field. Teks yang dicari per kata
  bertipe `text`; nilai yang harus sama persis, diurutkan, atau dihitung
  bertipe `keyword`.
- **Istilah:** **Field**: satu kolom isian dalam dokumen. **Explicit mapping**:
  tipe ditulis sendiri. **Dynamic mapping**: tipe ditebak Elasticsearch saat
  field baru pertama kali muncul.
- **Mekanisme:** `text` melewati analyzer. `keyword` disimpan sebagai satu term
  utuh, termasuk huruf besar dan spasi. Angka dan tanggal punya tipe sendiri
  (`integer`, `date`). Dynamic mapping memberi teks biasa tipe `text` dengan
  tambahan sub-field `.keyword`. **Multi-field** menyimpan satu nilai dengan dua
  cara. Tipe field yang sudah ada tidak bisa diganti: buat index baru dengan
  mapping benar, lalu salin datanya (**reindex**).
- **Analogi:** Lemari arsip: satu laci disusun per kata untuk dicari, satu laci
  per nomor utuh. Analogi berhenti di sini: satu field bisa masuk dua laci.
- **Contoh konkret:** `nama` bertipe `text`, `merek` bertipe `keyword`.
- **Salah kaprah umum:** (1) "`keyword` artinya kata kunci pencarian."
  (2) "Mapping bisa diperbaiki belakangan tanpa biaya." (3) "Angka selalu
  bertipe angka." Kode yang tidak pernah dibandingkan besar kecilnya sering
  lebih cocok `keyword`.
- **Sumber:**
  https://www.elastic.co/docs/manage-data/data-store/mapping ,
  https://www.elastic.co/docs/reference/elasticsearch/mapping-reference/keyword ,
  https://www.elastic.co/docs/manage-data/data-store/mapping/dynamic-field-mapping ,
  https://www.elastic.co/docs/manage-data/data-store/mapping/update-mappings-examples

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Data anggota koperasi: nomor anggota "00123", kota (dipakai
  menyaring dan menghitung anggota per kota), dan isi keluhan. Tipe tiap field?
- **Pertanyaan varian:** Field `kota` bertipe `keyword`. Laporan jumlah anggota
  menampilkan "Bandung", "bandung", dan "BANDUNG" sebagai tiga kota. Mengapa,
  dan apa yang Anda perbaiki?
- **Kriteria tuntas:** Nomor anggota `keyword` (identitas, nol di depan harus
  utuh), kota `keyword`, keluhan `text`. Varian: `keyword` menyimpan huruf apa
  adanya; seragamkan penulisan sebelum disimpan (idealnya juga di database,
  misalnya pilihan dari daftar), lalu kirim ulang data lama. Mengganti tipe ke
  `text` merusak hitungan per kota.
- **Jawaban keliru yang lazim:** "Semua teks sebaiknya `text` supaya fleksibel."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Field `merek` bertipe `keyword` berisi
  "Rimba Raya". Apakah `rimba raya` sama persis?
- **Perintah:** tulis mapping kecil, lalu periksa bentuknya.
  ```
  cd ~/labs/track9/9-04
  cat > k2.json <<'EOF'
  { "mappings": { "properties": {
      "judul": { "type": "text" },
      "isbn":  { "type": "keyword" }
  } } }
  EOF
  python3 -m json.tool k2.json
  ```
- **Hasil diharapkan:** JSON tercetak rapi tanpa pesan error. Ini hanya
  memeriksa tanda baca JSON, bukan mengirimnya ke Elasticsearch. Jawaban
  prediksi: tidak, huruf besar berbeda.
- **Gerbang 2:** Tambahkan satu field `terbit` bertipe `date` dan jelaskan
  alasannya.
