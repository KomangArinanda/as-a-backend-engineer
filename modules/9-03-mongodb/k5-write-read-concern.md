# K5. Write concern dan read concern [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** MongoDB biasanya dijalankan sebagai **replica set**: beberapa server
  menyimpan salinan data, satu di antaranya **primary** yang menerima penulisan.
  **Write concern** menentukan konfirmasi apa yang ditunggu sebelum penulisan
  dianggap berhasil. **Read concern** menentukan data seperti apa yang boleh
  dibaca.
- **Mekanisme:** `w: 1` menunggu primary saja. `w: "majority"` menunggu
  mayoritas anggota. `j: true` menunggu catatan di disk (journal). `w: 0` tidak
  menunggu jawaban, sehingga error tidak sampai ke aplikasi. Pada lab ini bawaan
  server adalah `w: "majority"`, dan read concern bawaan `local`. `local`
  membaca data terbaru di server itu walau belum ada di mayoritas; `majority`
  hanya membaca data yang sudah diakui mayoritas. Bila permintaan tidak bisa
  dipenuhi, error write concern **tidak membatalkan** penulisan yang sudah
  terjadi.
- **Analogi:** Mengirim paket tanpa resi (`w: 0`), dengan tanda terima satu
  petugas (`w: 1`), atau tanda terima dari sebagian besar pos (`majority`).
  Analogi berhenti di sini: paket hilang tidak membawa data lain ikut hilang,
  sedangkan penulisan yang belum ada di mayoritas bisa dibatalkan saat primary
  berganti. TODO(verify): pembatalan ini tidak bisa diperagakan dengan satu
  server.
- **Contoh konkret:** Catatan pembayaran memakai `majority`. Hitungan tayang
  halaman boleh lebih longgar.
- **Salah kaprah umum:** (1) "Error write concern berarti data tidak tersimpan."
  (2) "`w: 0` hanya lebih cepat." Error seperti duplikat juga hilang.
  (3) "Satu server replica set sama amannya dengan tiga."
- **Pendalaman:** [S] `wtimeout` membatasi lama menunggu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Penulisan dengan `w: "majority"` dan `wtimeout` mengembalikan
  error write concern. Bolehkah aplikasi langsung mengirim ulang pesanan yang
  sama? Apa yang harus disiapkan?
- **Pertanyaan varian:** Aplikasi menulis dengan `w: "majority"` tanpa
  `wtimeout`, lalu mayoritas anggota tidak terjangkau cukup lama. Apa yang
  dialami pengguna, dan apa yang Anda atur?
- **Kriteria tuntas:** Jangan diulang buta: penulisan mungkin sudah tersimpan.
  Pakai `_id` atau kunci unik dari sisi aplikasi agar pengiriman ulang aman, atau
  periksa dulu. Varian: request menggantung atau gagal lambat; beri `wtimeout`
  dan batas waktu di aplikasi, lalu perlakukan hasilnya sebagai belum pasti.
- **Jawaban keliru yang lazim:** "Error, berarti ulangi saja."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Lab hanya punya satu server. Anda meminta
  `w: 2` dengan `wtimeout` 2 detik. Apakah server menunggu 2 detik dulu, dan
  apakah dokumennya tersimpan?
- **Perintah:**
  ```
  mq --eval 'const l = db.getSiblingDB("latihan"); l.dropDatabase();
  print(JSON.stringify(db.adminCommand({getDefaultRWConcern: 1}).defaultWriteConcern));
  print(l.w.insertOne({_id: 1}, {writeConcern: {w: "majority", j: true}}).acknowledged);
  try { l.w.insertOne({_id: 2}, {writeConcern: {w: 2, wtimeout: 2000}}) } catch (e) { print(e.codeName) }
  print(l.w.countDocuments({_id: 2}))'
  ```
- **Hasil diharapkan:** `{"w":"majority","wtimeout":0}`, `true`,
  `UnsatisfiableWriteConcern` (tanpa menunggu 2 detik), lalu `1` (dokumennya
  tersimpan).
- **Gerbang 2:** `acknowledged: true` berarti server sudah memberi konfirmasi
  sesuai write concern yang diminta.
