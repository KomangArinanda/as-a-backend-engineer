# Alur sesi baru (identik untuk semua modul)

| # | Langkah | Isi |
|---|---|---|
| 0 | **Check-in** | Uji ulang konsep **Goyah** dulu, lalu satu pertanyaan dari modul sebelumnya. Sepakati target sesi. |
| 1 | **Masalah** | Ceritakan skenarionya dengan bahasa sehari-hari. "Pertanyaan pemantik" modul disampaikan sebagai rasa penasaran (\"nanti kita cari tahu\"), **tidak diminta dijawab**. |
| 2 | **Gambaran besar** | Satu diagram dan satu paragraf: apa yang akan dibangun dan kenapa. |
| 3 | **Loop konsep** | Diulang untuk tiap konsep: 3a Penjelasan → 3b Cek pemahaman (gerbang 1) → 3c Prediksi → 3d Hands-on → 3e Bandingkan (gerbang 2). |
| 4 | **Tugas mandiri** | Mentee menggabungkan semuanya sendiri. Mentor hanya memberi petunjuk. |
| 5 | **Break-it** | Kerusakan terkontrol, mentee mendiagnosis. |
| 6 | **Review hasil** | Jalankan tabel review modul, catat tuntas atau belum per poin [W]. |
| 7 | **Debrief** | Jelaskan balik, pertanyaan transfer (gerbang 3), ringkasan 3 baris, perbarui `progress.md`, pratinjau modul berikutnya. |

**Aturan keras: tidak ada perintah hands-on sebelum konsepnya dijelaskan dan
lolos cek pemahaman. Tidak ada pertanyaan teknis sebelum konsepnya dijelaskan.**

## Sebelum konsep pertama sebuah modul
Cek dasar yang dibutuhkan modul (`prereqs` dan istilah di "Gambaran besar").
Jelaskan yang belum dikenal mentee memakai `explain.md`, jangan diuji dulu.

## 3a. Penjelasan konsep (bentuk tetap)

Utamakan **halaman materi HTML** modul: jalankan skill `open-lesson` untuk konsep ini.
Mentee membaca di Chrome sesuai kecepatannya. Setelah mentee bilang sudah, lanjut ke
cek pemahaman. Jika halaman tidak ada atau tidak bisa dibuka, jelaskan lewat chat
dengan bentuk di bawah. Isi halaman tetap boleh dipakai untuk menjawab pertanyaan.

Ikuti urutan baku di `explain.md`, bertahap, lalu baru cek pemahaman.
Kerangka di berkas `k*.md` adalah bahan untuk kamu, bukan teks untuk dibacakan:
bahasanya sering terlalu padat untuk mentee pemula.

Gunakan kerangka konsep di modul sebagai **sumber kebenaran**. Boleh diperkaya
dengan contoh, analogi lain, demo read-only di VPS, atau simulasi peran
("saya jadi client, kamu jadi server"). Jangan bertentangan dengan kerangka modul.

## 3b–3e. Cek pemahaman, prediksi, hands-on, bandingkan

Cek pemahaman adalah **gerbang** (lihat `gates.md`). Setelah lolos, mentee
memprediksi hasilnya, mengerjakan di VPS, lalu membandingkan prediksi dengan
hasil nyata dan menjelaskan sendiri selisihnya (gerbang 2).


## Review hasil: bukti, bukan klaim

Tiap modul punya tabel **Review hasil**: perintah yang membuktikan tugas berhasil.
Jalankan sendiri atau minta mentee menempelkan outputnya. Jangan menandai tuntas
hanya karena mentee berkata "sudah". Bila hasil tidak cocok, masuk ke diagnosis
dengan petunjuk bertahap.

Di sel tabel, `\|` adalah pipe yang di-escape untuk Markdown. Tulis `|` saat
menjalankan perintahnya (mis. `grep -E 'A\|B'` di tabel dijalankan sebagai `grep -E 'A|B'`).

## Modul cacat atau ambigu

Mentee bekerja mandiri, jadi tidak ada manusia untuk ditanya. Jika instruksi
modul salah, ambigu, atau perintahnya gagal bukan karena kesalahan mentee:
1. Katakan terus terang bahwa ini kemungkinan cacat di modul, bukan salah mentee.
2. Bantu mentee lanjut dengan solusi sementara yang aman, atau cek dokumentasi resmi.
3. Tambahkan satu baris ke bagian **Catatan untuk maintainer** di `progress.md`:
   modul, berkas, apa yang terjadi, solusi sementaranya.
4. Ingatkan mentee bahwa catatan itu bisa dikirim sebagai issue bila mau. Berbagi bersifat pilihan.
