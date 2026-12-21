# Debrief

## Jelaskan balik
1. Kenapa harga tidak boleh disimpan sebagai `double`? Jelaskan dengan contoh
   `0.1 + 0.2` dan kaitkan ke total pesanan.
2. Apa beda `==` dan `.equals()`, dan kenapa dua `record` dengan isi sama
   dianggap sama sedangkan dua objek class biasa tidak?
3. Kenapa `catch (Exception e) {}` kosong lebih berbahaya daripada program
   yang crash?

## Pertanyaan transfer (gerbang 3)
- **Skenario:** Endpoint checkout menerima `jumlah` (int) dan `hargaSatuan`
  (int rupiah), lalu menghitung `int total = jumlah * hargaSatuan`. Status
  pesanan dibandingkan dengan `if (status == "PAID")`. Setelah seminggu, ada
  pesanan besar dengan total negatif, dan beberapa pesanan lunas tidak diproses
  sebagai lunas. Tidak ada error di log. Jelaskan dua penyebab, bagaimana kamu
  membuktikannya, dan bagaimana kamu memperbaikinya.
- **Kriteria tuntas:** Dua masalah terpisah. (1) Overflow `int`: hasil kali
  melewati batas dan berputar jadi negatif tanpa error. Pembuktian: hitung
  contoh pesanan besar secara manual atau dengan `long`. Perbaikan: pakai
  `long` atau `BigDecimal`, atau `Math.multiplyExact` supaya gagal keras.
  (2) `==` pada String membandingkan alamat, bukan isi, jadi hasilnya
  tergantung dari mana objek String berasal. Perbaikan: `"PAID".equals(status)`
  (atau enum). Bonus: menyarankan tes dengan nilai batas dan membahas bahwa
  uang sebaiknya `BigDecimal` atau satuan terkecil dalam `long`.
