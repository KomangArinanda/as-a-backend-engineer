# Debrief

## Jelaskan balik
1. Kapan kamu memilih `fixedRate`, `fixedDelay`, atau cron?
2. Kenapa satu job lambat bisa menghentikan job lain tanpa error?
3. Apa yang dijamin ShedLock, dan apa yang tidak?
4. Apa yang membuat job-mu aman dijalankan ulang sesudah `kill -9`?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** "Tiap tanggal 1 pukul 00.00, job menarik biaya langganan 50.000 pelanggan lewat payment
  gateway. Aplikasi jalan tiga instance, sering deploy, dan gateway kadang lambat." Rancang jadwal,
  koordinasi, dan pemulihannya.
- **Kriteria tuntas:** (1) Cron dengan zona eksplisit, dan jalan yang terlewat saat aplikasi mati bisa
  disusul (mis. job sering yang mencari tagihan belum terbayar per periode). (2) Kunci antar instance
  dengan `lockAtMostFor` yang beralasan, tidak dianggap jaminan. (3) Satu tagihan per pelanggan per
  periode dijaga constraint unik, plus kunci idempotency ke gateway. (4) Kemajuan disimpan per
  pelanggan atau batch kecil; hasil "tidak diketahui" (timeout) diperiksa, bukan langsung ditagih
  ulang. (5) Timeout, pool terpisah, dan alert saat job tidak selesai. TODO(mentor): bobot tiap poin.

## Kriteria tuntas modul
- Tiap baris `sesudah.txt` bisa kamu jelaskan: apa yang diuji, dan apa yang membuatnya salah.
- Kedua skenario Break-it dipulihkan, dengan penjelasan kenapa "perbaikan" jalan pintas tidak cukup.

## Beres-beres
```
cd ~/labs/spring/6-05 && mati && docker compose down
```
Tambahkan `-v` kalau data labnya tidak kamu perlukan lagi.
