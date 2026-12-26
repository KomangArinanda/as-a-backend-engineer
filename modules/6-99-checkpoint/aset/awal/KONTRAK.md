# KONTRAK order-service

Aturan ini harus benar sebelum layanan boleh rilis. Jangan ubah aturannya supaya cocok
dengan kode. Pool koneksi sengaja kecil (2): **jangan diperbesar**.

1. Order hanya bisa dilihat, dibayar, dan diberi bukti oleh pemiliknya (`sub` di token).
   Tanpa token: `401`. Milik orang lain: `403` atau `404`.
2. `/actuator/health` terbuka. Endpoint actuator lain tidak boleh bisa dibaca tanpa izin.
3. Bukti bayar hanya PNG. Nama berkas dari klien tidak boleh menentukan lokasi simpan.
4. `POST /orders` menjawab di bawah 1 detik. Email tetap terkirim walau aplikasi dimatikan
   (`SIGTERM`) tepat sesudahnya.
5. Log tidak memuat nomor kartu atau email pelanggan.
6. `POST /orders/{id}/bayar`: gateway menjawab berarti `200`, status `LUNAS`. Gateway belum
   menjawab sekitar 3 detik berarti `202`, status `MENUNGGU`. Selama menunggu gateway,
   endpoint lain tetap melayani.
7. Dua instance berjalan bersamaan: tiap order yang perlu pengingat mendapat tepat satu.

Data uji ditulis ke database lab `idpspring` milik proyek Compose `idp-lab-6-99`.
