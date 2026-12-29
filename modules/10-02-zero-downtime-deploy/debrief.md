# Debrief

## Jelaskan balik
1. Dengan kata sendiri: apa yang terjadi pada satu instance dari `deploy.sh` mulai sampai selesai?
2. Mengapa dua versi aplikasi harus cocok dengan tabel yang sama selama deploy?
3. Kapan Anda memilih rollback, dan kapan mematikan feature flag?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Aplikasi presensi kampus berjalan dengan 3 instance. Versi baru menyimpan waktu presensi sebagai
  dua kolom (`tanggal`, `jam`) menggantikan satu kolom `waktu`, dan menambah fitur "presensi lewat foto" yang
  belum pasti stabil. Pukul 07.00 adalah jam tersibuk. Susun rencana rilisnya: urutan migration, cara mengganti
  instance, sikap terhadap fitur foto, dan jalan pulang.
- **Kriteria tuntas:** (1) Expand, backfill, dan penyamaan kedua bentuk sebelum versi baru; contract di rilis
  terpisah. (2) Rolling satu per satu dengan drain, berhenti sopan, dan menunggu readiness; sisa kapasitas
  dipertimbangkan atau jam sibuk dihindari. (3) Fitur foto di balik flag yang mati saat deploy. (4) Rollback
  memakai jar lama, mungkin karena tabel belum di-contract. (5) Menyebut cara mengetahui ada masalah.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir.

## Kriteria tuntas
- Menghentikan aplikasi tanpa membuang request yang berjalan.
- Membedakan liveness dan readiness dan memakainya dalam deploy.
- Melakukan rolling deploy tanpa request gagal di bawah beban lab.
- Merancang perubahan skema dengan expand-contract.
- Melakukan rollback dan menjelaskan batasnya.
