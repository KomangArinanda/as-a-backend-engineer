# Debrief

## Jelaskan balik
1. Siapa yang membuka dan menutup transaksi, dan kapan ia tidak ikut campur?
2. Exception mana yang rollback, dan apa arti rollback-only?
3. Kapan `REQUIRES_NEW` layak, dan apa harganya?
4. `@Transactional`, `@Version`, dan `@Lock` masing-masing menjamin apa?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tiap malam `tagihSemua()` (`@Transactional`) menagih 500 anggota klub olahraga.
  Per anggota ia memanggil `tagih()` (`@Transactional`, bean lain) yang menulis tagihan, memanggil
  gateway kartu, lalu menjalankan `UPDATE` pada baris anggota. Gateway melempar `RuntimeException`
  untuk kartu ditolak, dan kegagalan satu anggota ditangkap di loop. Pagi ini:
  uang banyak anggota terpotong tetapi tidak ada satu pun tagihan tersimpan; selama job jalan,
  anggota yang mengubah profil macet." Jelaskan tiap gejala, rancang ulang, dan sebut apa yang
  terjadi kalau job itu dijalankan ulang.
- **Kriteria tuntas:** (1) Satu kartu ditolak keluar dari `tagih()` dan mencap rollback-only;
  `catch` tidak mencabutnya, commit di akhir gagal, seluruh catatan hilang. (2) Potongan kartu di
  luar database tidak ikut rollback. (3) Satu transaksi panjang menahan kunci baris anggota dan
  satu koneksi sepanjang panggilan gateway. (4) Rancang ulang: satu transaksi pendek per anggota
  dari pemanggil tanpa transaksi; panggilan gateway di luar transaksi, diapit pencatatan status
  "diproses" lalu "lunas" atau "gagal". (5) Jalan ulang aman hanya dengan idempotency key per
  anggota dan periode (3-07 K6) dan rekonsiliasi status "diproses". TODO(mentor): bobot tiap poin.
