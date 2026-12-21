# Review hasil

Dijalankan pada folder `~/labs/pola` (laptop atau VPS). Perintah pemeriksaan
hanya membaca. Baris yang menjalankan program lab aman dan tidak mengubah apa
pun di luar folder itu.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Strategy (interface) | `grep -n 'interface Metode' Checkout.java` | Ada |
| Tidak ada `else if` | `grep -c 'else if' Checkout.java` | `0` |
| Factory | `grep -nE 'static Metode dari\(' Checkout.java` | Ada |
| Kode asing ditolak | `grep -n 'metode tidak dikenal' Checkout.java` | Ada |
| Builder | `grep -n 'class Builder' Checkout.java` | Ada |
| Validasi di `build` | `grep -c 'wajib' Checkout.java` | `2` atau lebih |
| Decorator | `grep -cE 'implements Metode' Checkout.java` | `4` atau lebih |
| Singleton enum | `grep -nE 'enum Konfigurasi' Checkout.java` | Ada |
| Tidak ada state di singleton | `grep -nE '^ *(private )?static [A-Za-z<>]+ [a-zA-Z]+( =.*)?;' Checkout.java \| grep -v final` | Tidak ada baris |
| Uang bukan double | `grep -c 'double' Checkout.java` | `0` |
| Hasil benar | `java Checkout.java` | Tujuh baris persis seperti `lab.md` langkah 7 |
| Dua pesanan ditolak | `java Checkout.java \| grep -c '^tolak'` | `2` |
| Catatan ditulis | `wc -l NOTES.md` | Sekitar 5 baris atau lebih |

## Catatan untuk mentor
- `grep` hanya memeriksa bentuk. Buka berkas dan cek bahwa tiap pola benar
  dipakai, bukan sekadar ada namanya.
- Kalau mentee mengisi `Konfigurasi` dengan data pesanan atau total yang
  berubah, jangan loloskan walau keluaran benar. Itu bug Break-it skenario 2.
- Bonus Observer ([S]) tidak menentukan lulus atau tidak.
