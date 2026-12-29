# Debrief

Gerbang 4 (track). Bagian "Kriteria tuntas" untuk mentor.

## Jelaskan balik
1. Keputusan mana di rancangan Anda yang paling mahal bila salah? Mengapa?
2. Angka estimasi mana yang paling memengaruhi rancangan, dan asumsi apa di baliknya?
3. Bagian `ambil` mana yang menjaga J1, dan apa yang terjadi bila bagian itu dihapus?
4. Fakta apa yang akan membalik keputusan di ADR Anda?

## Pertanyaan transfer (gerbang 3, dan penutup gerbang 4)
- **Skenario:** "Perpustakaan kampus ingin mahasiswa memesan ruang diskusi per jam lewat ponsel. Ada 12 ruang.
  Dosen kadang membatalkan pesanan mahasiswa. Sesudah memesan, mahasiswa menerima pesan konfirmasi lewat
  layanan pihak lain." Uraikan cara Anda merancangnya dalam sepuluh menit: kebutuhan, angka yang Anda minta,
  pemilik data, dua mode kegagalan, satu keputusan beserta alternatif, dan irisan yang Anda bangun dulu.
- **Kriteria tuntas:** Menilai penalaran. Harus ada: (a) pertanyaan kebutuhan dan angka sebelum memilih alat;
  (b) satu ruang pada satu jam tidak bisa dipesan dua orang, dijaga di database dan diuji serentak;
  (c) layanan konfirmasi yang lambat atau mati tidak membatalkan pesanan dan tidak menahan transaksi;
  (d) alternatif yang ditolak dengan alasan dari angka (beban kecil, tidak perlu arsitektur besar);
  (e) irisan yang paling berisiko dibangun dulu dan cara mengukurnya. Empat dari lima sudah cukup untuk pemula.
