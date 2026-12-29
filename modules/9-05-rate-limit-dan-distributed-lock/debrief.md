# Debrief

## Jelaskan balik
1. Dengan kata sendiri: bagaimana token bucket memutuskan menerima atau menolak?
2. Mengapa keputusan itu harus dibuat dalam satu operasi di Redis?
3. Apa yang dijanjikan sebuah lock ber-TTL, dan apa yang tidak?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Aplikasi klub bahasa memakai layanan penerjemah milik pihak lain.
  Layanan itu memungut biaya tiap panggilan dan hanya menerima 5 panggilan per
  detik dari seluruh aplikasi. Satu klub yang rajin tidak boleh menghabiskan
  jatah klub lain. Setiap malam, satu job menambahkan poin bonus untuk anggota
  teraktif, dan aplikasinya jalan dalam tiga instance. Rancang pembatasannya dan
  cara poin itu bertambah tepat sekali per malam.
- **Kriteria tuntas:** (1) Dua batas: per klub dan satu batas bersama untuk
  layanan penerjemah. (2) Algoritma dipilih dengan alasan, dan keputusan dibuat
  atomik. (3) Menentukan sikap saat Redis mati dengan menimbang biaya panggilan.
  (4) Lock ber-TTL untuk job. (5) Tanda unik per tanggal di database, disimpan
  bersama penambahan poin dalam satu transaksi, karena lock saja tidak mencegah
  pengulangan.

Bila mentee buntu, pecah menjadi satu pertanyaan per butir.

## Kriteria tuntas
- Membandingkan fixed window, sliding window, dan token bucket dengan contoh.
- Membuat pembatas per user yang tetap benar pada dua instance.
- Menjaga job dengan lock ber-TTL dan melepas hanya lock miliknya.
- Menjelaskan kejadian lock kedaluwarsa dan perbaikannya dengan fencing token.
