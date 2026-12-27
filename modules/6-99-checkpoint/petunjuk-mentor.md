# Petunjuk berjenjang 6-99 (hanya untuk mentor)

Berkas ini dibaca mentor (agen), bukan mentee. Mentee tidak membukanya sebelum selesai; mentor membuka satu tingkat
saja, hanya setelah mentee mencoba sendiri dan macet.

Naik satu level hanya setelah mentee mencoba sendiri dan macet dua kali. **Level 3 berarti
gerbang 4 belum lulus untuk baris itu.** Jangan menyebut nama temuan.

| Baris `uji.sh` | Level 1 | Level 2 | Level 3 |
|---|---|---|---|
| pemilik, bayar-lain | "Token valid menjawab pertanyaan apa?" | "Siapa pemilik data yang diminta?" | "Saring dengan `sub`." |
| actuator | "Apa yang bisa dibaca orang tak dikenal?" | "Lihat daftar endpoint dan aturan URL." | "Buka hanya `health`." |
| upload | "Nilai mana yang dikendalikan klien?" | "Nama dan isi: mana yang kamu percaya?" | "UUID, magic bytes." |
| async | "Thread mana yang mengirim email?" | "Apa yang dilalui panggilan di dalam satu kelas?" | "Pindahkan ke bean lain." |
| log | "Siapa yang membaca log?" | "`grep` data uji di log." | "Catat id saja." |
| gateway-macet | "Apa yang dipegang selama menunggu?" | "Gambar garis waktu koneksi dan panggilan." | "Timeout, tanpa transaksi di sekitar HTTP." |
| pengingat | "Apa yang dilihat instance kedua?" | "Ada celah antara baca dan tandai." | "Klaim atomik atau lock bersama." |
