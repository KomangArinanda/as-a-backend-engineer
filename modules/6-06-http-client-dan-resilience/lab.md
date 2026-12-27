# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/6-06` (dari Persiapan di `index.md`). Folder `latihan` dari K1 sampai K5 sudah dihapus.

## Hasil akhir
`POST /orders/{id}/pay?amount=N` yang memanggil payment stub. Aplikasi tetap responsif saat gateway
lambat atau mati, dan tidak pernah menagih dua kali. Plus `RESILIENCE.md`.

## Aturan yang harus berlaku
- Jawaban: `200` `PAID`, `422` `DECLINED` (ditolak gateway), `202` `PENDING` (belum pasti).
- Connect timeout dan read timeout terpasang; read timeout paling lama 2 detik.
- Retry paling banyak 2 ulangan, hanya untuk gangguan sementara, dengan backoff dan jitter.
- Satu idempotency key per order, disimpan sebelum memanggil gateway.
- Order yang sudah `PAID` atau `DECLINED` tidak memanggil gateway lagi. Order `PENDING` boleh dibayar
  ulang dengan key yang sama.
- Circuit breaker menilai paling banyak 10 panggilan terakhir, membuka selama 5 detik.
- Paling banyak 8 panggilan serentak ke gateway.
- Tidak ada panggilan HTTP di dalam transaksi database.

`uji.sh` menyalakan stub dan aplikasi sendiri di port lab, dengan pool database 2 koneksi. Jalankan
`mati; stubmati` dulu. Butuh kurang lebih satu sampai dua menit.

## Langkah
1. **Lihat keadaan awal.**
  ```
  mati; stubmati
  sh $A/uji.sh | tee sebelum.txt
  ```
2. **Error dan timeout.** Petakan jawaban gateway ke tiga status, pasang dua timeout.
3. **Aman diulang.** Buat dan simpan idempotency key (kolom sudah ada), lalu pasang retry.
4. **Tahan lama gangguan.** Circuit breaker, fallback `PENDING`, dan batas serentak.
5. **Transaksi.** Periksa di mana koneksi database dipegang.
6. **Buktikan.**
  ```
  sh $A/uji.sh | tee sesudah.txt
  ```
7. **`RESILIENCE.md`** (kata sendiri), tiga bagian:
   - `## Hasil`: tabel sebelum, sesudah, dan penyebabnya.
   - `## Angka`: timeout, retry, breaker, dan batas pilihanmu, dengan alasannya. Hitung waktu terburuk
     satu request.
   - `## PENDING`: bagaimana baris `PENDING` diselesaikan kalau pelanggan tidak pernah menekan ulang.

`sesudah.txt` harus sama persis dengan ini:

```text
normal         bayar=200 ulang=200 tagihan=1 panggilan=1
ditolak        status=422 panggilan=1
gangguan       status=200 panggilan=2 tagihan=1
jawaban-hilang status=200 tagihan=1
macet          status=202 cepat=ya ping=200 db=200
pulih          hilang=202 diulang=200 tagihan=1
banjir         ping=200 serentak-maks-8=ya
mati           pending=20/20 sirkuit=terbuka
sembuh         status=200
```

## Petunjuk khusus modul
- `tagihan=2` atau lebih: "Key yang kamu kirim sama di semua percobaan, juga besok?"
- `ditolak status=202`: "Apakah penolakan saldo termasuk gangguan?"
- `cepat=tidak`: "Kalikan timeout dengan jumlah percobaan."
- `db=000`: "Siapa yang memegang dua koneksi itu selama gateway diam?"
- `serentak-maks-8=tidak`: "Apa yang menghentikan request ke-9?"
- `serentak-maks-8=ya` di kondisi awal bukan bukti: pool koneksi yang kecil bisa membatasi dulu. Baris ini baru
  bermakna setelah `db=200` hijau (transaksi tidak menahan koneksi). Periksa bulkhead-mu sesudahnya.
- `sirkuit=tertutup`: "Berapa panggilan dibutuhkan breaker-mu sebelum berani membuka?"
- Retry atau batas tidak berpengaruh: "Apakah anotasinya lewat proxy?" (modul 2-02).
