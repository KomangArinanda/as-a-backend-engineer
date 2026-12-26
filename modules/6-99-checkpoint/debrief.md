# Debrief

Gerbang 4 (track). Bagian "Rubrik penilaian" untuk mentor.

## Jelaskan balik
1. Sebutkan tiga temuan P0-mu tanpa membuka `TINJAUAN.md`: siapa yang rugi dan bagaimana.
2. Ambil satu potongan yang hanya kamu tinjau di kertas. Bagaimana kamu membuktikannya?
3. Perbaikan pengingatmu: apa yang terjadi bila instance mati sesudah menandai tetapi sebelum
   mengirim? Dan bayaran yang tertinggal `MENUNGGU`, siapa yang menyelesaikannya?
4. Dari ADR-mu: fakta apa yang akan membalik keputusanmu?

## Pertanyaan transfer (gerbang 3, dan penutup gerbang 4)
- **Skenario:** Kamu diminta meninjau layanan baru yang belum pernah kamu lihat: ia menerima
  webhook pembayaran dari pihak luar, lalu menerbitkan voucher dan mengirimnya lewat email.
  Kamu punya waktu satu jam sebelum keputusan rilis. Apa yang kamu periksa lebih dulu, bukti
  apa yang kamu minta, dan apa yang membuatmu menolak rilis?
- **Kriteria tuntas:** Menilai penalaran. Harus ada: (a) keaslian webhook (signature, bukan
  hanya URL rahasia) dan replay; (b) pengiriman ganda dari pengirim ditangani dengan kunci
  unik, bukan cek lalu tulis; (c) voucher dan email tidak di dalam transaksi panjang, dan
  email yang gagal atau hilang saat restart bisa diulang (status atau outbox); (d) log dan
  endpoint operasional tidak membocorkan kode voucher; (e) syarat tolak yang jelas (uang atau
  data bisa rusak) dibedakan dari utang yang diterima dengan pemilik dan alert.
  Bukan jawaban: daftar periksa tanpa urutan, atau "uji happy path saja".

## Rubrik penilaian (mentor)
Bukti: `TINJAUAN.md`, `ADR.md`, keluaran `uji.sh`, lisan.

| Kriteria | Indikator lulus | Indikator belum | Bobot |
|---|---|---|---|
| 1. Temuan | 10 dari 12 potongan dengan mekanisme yang benar | Gaya kode dianggap temuan, atau mekanisme keliru | 25 |
| 2. Perbaikan terbukti | Semua baris `uji.sh` sesuai | Sebagian gagal, atau perbaikan menutup gejala | 30 |
| 3. Prioritas | P0 sampai P2 beralasan dari dampak | Semua sama penting | 15 |
| 4. ADR | Keputusan tegas, alternatif nyata, risiko berpemilik | Ringkasan tanpa keputusan | 20 |
| 5. Kemandirian | Hanya petunjuk level 1 dan 2 | Butuh level 3 | 10 |

**Lulus gerbang 4:** skor 75 atau lebih, kriteria 2 minimal 70% dari bobotnya, kriteria 5
tidak nol, dan tidak melanggar larangan di `lab.md`. Catat di `progress.md`: skor per
kriteria, petunjuk per baris, dan satu kalimat jawaban transfer. Bila belum lulus, tandai
konsep terkait **Goyah**, jangan menandai Track 6 selesai, dan jadwalkan Break-it ulang.
