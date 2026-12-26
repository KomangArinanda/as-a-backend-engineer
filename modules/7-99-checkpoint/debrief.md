# Debrief

Gerbang 4 (track). Bagian "Rubrik penilaian" untuk mentor; mentee tidak melihat bobotnya sebelum selesai.

## Jelaskan balik
1. Ceritakan tujuh laporan dari awal sampai akhir dengan kata sendiri, tanpa membuka `DIAGNOSA.md`: mana yang kamu kerjakan
   lebih dulu dan kenapa, dan perbaikan mana yang membuka gejala lain.
2. Ambil dua laporan dari kelas berbeda (hilang, ganda, menyumbat). Untuk tiap laporan: bukti pembeda yang kamu pakai, apa
   yang akan kamu lihat bila hipotesismu salah, dan modul tempat mekanismenya dijelaskan.
3. Kenapa lag `0` tidak membuktikan tidak ada order yang hilang? Sebut dua sumber bukti yang kamu bandingkan.
4. Apa yang dijamin outbox, dan apa yang tetap tidak dijamin walau outbox dan dedup sudah benar? Di mana kamu menulisnya?
5. Dari Break-it 1: kenapa replay yang sama aman kemarin dan menggandakan efek hari ini, dan apa batas seberapa jauh
   kamu boleh me-replay?
6. Satu perbaikan yang kamu tunda (bila ada): alasan, risiko, tenggat, dan siapa yang menerimanya di ADR.

## Pertanyaan transfer (gerbang 3, dan penutup gerbang 4)
- **Skenario:** "Tim notifikasi meniru checkout kita. Mereka menyimpan order, commit, lalu memanggil `kafka.send` sesudah
  commit supaya tidak ada event untuk order yang batal. Topiknya 3 partisi dengan key `orderId`. Bulan depan mereka ingin
  menambah partisi menjadi 6 saat trafik naik, dan ingin menulis di ADR 'exactly-once'. Nilai desainnya: apa yang
  sudah benar, apa yang masih bisa hilang atau ganda, apa yang terjadi pada urutan saat partisi bertambah, dan apa yang
  kamu tulis di ADR mereka."
  Untuk tiap bagian: argumen, bukti yang kamu minta mereka jalankan, dan risiko yang tersisa.
- **Kriteria tuntas:** (1) Kirim sesudah commit menutup event bohong, tetapi membuka event **hilang**: JVM mati antara commit
  dan `send` (7-09 K1). Solusinya outbox, event ditulis dalam transaksi yang sama dan poller yang mengirim (at-least-once).
  Bukti: `crash=true` lalu hitung order lawan offset. (2) Outbox memunculkan duplikat (gagal menandai), jadi consumer wajib
  idempoten: `processed_event` `UNIQUE` dalam satu transaksi dan ack sesudah commit (7-05). Bukti: dua salinan satu
  `eventId`, satu baris efek. (3) Menambah partisi memindahkan sebagian key ke partisi lain: urutan event lama dan baru
  untuk satu order bisa patah, dan consumer lain bisa memprosesnya paralel (7-02 K3). Mitigasi: tambah di jam sepi sesudah
  consumer mengejar, atau topik baru dengan migrasi, dan tulis bahwa urutan hanya dijamin selama partisi tetap. (4) ADR
  tidak boleh menulis exactly-once: tulis at-least-once dengan efek idempoten, daftar yang dijamin dan tidak dijamin
  (efek non-database, replay lewat retensi dedup), rencana replay (hentikan group, `--dry-run`, `--execute`), alert lag
  dan DLQ. (5) Risiko tersisa: retensi dedup lebih pendek dari retensi topik, DLQ tanpa pemilik, metrik tanpa ambang.

## Rubrik penilaian (mentor)
Tiap baris diberi skor 0 sampai penuh menurut indikator. Bukti: keluaran `uji.sh`, `review.md`, `DIAGNOSA.md`, `PETA.md`,
`ADR-007-kesiapan.md`, dan jawaban lisan.

| Kriteria | Indikator lulus | Indikator belum | Bobot |
|---|---|---|---|
| 1. Empat laporan wajib tertutup | `uji.sh` `UJI LOLOS`, enam pemeriksaan wajib `ok`, perbaikan menghapus akar | Ada `GAGAL`, atau tambal sulam (melewati racun, mematikan dedup, menaikkan timeout) | 25 |
| 2. Diagnosis dengan bukti | Tujuh bagian `DIAGNOSA.md`, bukti sebelum dan sesudah dari CLI, log, atau tabel, bukti membedakan hipotesis | Bukti hanya "saya baca kodenya", atau tanpa angka sesudah | 20 |
| 3. Prioritas | Urutan beralasan kerugian (hilang, menyumbat, ganda), penundaan dicatat sebagai utang | Urutan acak, atau semua dianggap sama penting | 10 |
| 4. ADR kesiapan | Sepuluh bagian, tiap klaim `Dijamin` punya bukti, `Tidak dijamin` terang, batas at-least-once dan retensi dedup disebut, rencana replay berurutan, ambang alert dihitung | Menulis "exactly-once", tanpa bukti, atau tanpa batas replay | 20 |
| 5. Peta keputusan | Minimal sembilan baris, tiap baris gejala, kelas, bukti pembeda, modul, dua gejala di luar tiket | Hanya menyalin tujuh gejala tiket atau tanpa bukti pembeda | 10 |
| 6. Kebersihan | Tanpa proses, topik, atau berkas `.asli` tersisa; alat bantu dan skema utuh | Sisa proses atau topik, atau alat bantu diubah | 5 |
| 7. Kemandirian | Petunjuk hanya level 1 dan 2; memilih urutan sendiri | Butuh level 3 atau 4 untuk laporan mana pun | 10 |

**Lulus gerbang 4:** skor 75 atau lebih, kriteria 1 dan 2 masing-masing minimal 70% dari bobotnya, kriteria 7 tidak nol,
dan tidak melanggar larangan di `lab.md`. Pelanggaran larangan atau satu laporan wajib yang belum tertutup = belum lulus;
mentee mengulang laporan itu dengan skenario Break-it. Catat di `progress.md`: skor per kriteria, petunjuk per laporan,
modul yang goyah (tunjuk dari laporan yang butuh petunjuk), dan satu kalimat jawaban mentee pada transfer.
Bila belum lulus: tandai konsep terkait **belum mantap** (Goyah), jangan menandai Track 7 selesai, dan jadwalkan Break-it
ulang atau mock interview untuk modul yang lemah.
