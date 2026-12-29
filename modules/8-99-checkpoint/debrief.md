# Debrief

Gerbang 4 (track). Bagian "Rubrik penilaian" untuk mentor.

## Jelaskan balik
1. Temuan mana yang Anda kerjakan pertama, dan apa yang membuatnya mendahului yang lain?
2. Ambil satu temuan. Bukti apa yang membedakannya dari dugaan lain yang sempat Anda pikirkan?
3. Perbaikan Anda menutup sebab atau hanya gejala? Apa yang masih tersisa sesudahnya, misalnya salinan lama?
4. Dari ADR Anda: fakta apa yang akan membalik keputusan itu?

## Pertanyaan transfer (gerbang 3, dan penutup gerbang 4)
- **Skenario:** "Sebuah klinik akan menambah satu server pada aplikasi antreannya besok pagi. Layar antrean di
  ruang tunggu harus selalu mutakhir, pasien melihat hasil pemeriksaannya sendiri di ponsel, dan petugas
  mendaftarkan pasien dengan satu tombol di jaringan yang sering putus. Anda diberi waktu satu jam hari ini."
  Apa yang Anda periksa lebih dulu, bukti apa yang Anda kumpulkan, dan apa yang membuat Anda menunda
  penambahan server?
- **Kriteria tuntas:** Menilai penalaran. Harus ada: (a) hasil pemeriksaan hanya untuk pemiliknya, di semua
  lapisan salinan, diuji dengan dua akun; (b) kabar antrean sampai ke semua layar walaupun server lebih dari
  satu; (c) pendaftaran yang terkirim dua kali tidak membuat dua antrean; (d) apa yang terjadi saat satu server
  sakit; (e) urutan menurut akibat, dengan syarat tunda yang jelas dan risiko yang diterima punya pemilik.
  Tiga dari (a) sampai (d) dengan bukti, ditambah (e), sudah cukup untuk pemula.
  Bukan jawaban: daftar periksa tanpa urutan, atau "coba jalur normal saja".

## Rubrik penilaian (mentor)
Bukti: `TINJAUAN.md`, `ADR.md`, `sebelum.txt`, `sesudah.txt`, lisan.

| Kriteria | Indikator lulus | Indikator belum | Bobot |
|---|---|---|---|
| 1. Bukti | Tiap temuan punya perintah dan keluaran yang bisa diulang | Dugaan ditulis sebagai fakta | 25 |
| 2. Perbaikan terbukti | Janji wajib di `review.md` lulus | Sebagian gagal, atau menutup gejala | 30 |
| 3. Prioritas | Urutan beralasan dari akibat | Urutan dari yang termudah | 15 |
| 4. ADR | Keputusan tegas, alternatif nyata, risiko berpemilik | Ringkasan tanpa keputusan | 20 |
| 5. Kemandirian | Hanya petunjuk level 1 dan 2 | Butuh level 3 | 10 |

**Lulus gerbang 4:** skor 75 atau lebih, kriteria 2 minimal 70% dari bobotnya, kriteria 5 tidak nol, dan tidak
melanggar larangan di `lab.md`.

## Kriteria tuntas modul
- Poin [W] di `review.md` lolos.
- Break-it didiagnosis dengan menyebut akar masalah, bukan hanya gejala.
- Pertanyaan transfer dijawab tanpa membuka catatan.

Catat di `progress.md`: skor per kriteria, petunjuk per baris, dan satu kalimat jawaban transfer. Bila belum
lulus, tandai konsep terkait **Goyah**, jangan menandai Track 8 selesai, dan jadwalkan Break-it ulang.
