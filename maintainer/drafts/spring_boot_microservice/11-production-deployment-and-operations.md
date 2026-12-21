# 11 --- Production Deployment & Operations

**Prioritas:** Wajib

## Tujuan

Peserta mampu merilis aplikasi ke VPS, memverifikasi hasil deployment,
memantau service, dan melakukan perubahan versi secara aman.

## Teori

  Materi               Hal yang harus dipahami
  -------------------- ----------------------------------------------
  Deployment Flow      Build, tag, publish, pull, run
  Release Management   Versioning dan immutable artifact
  Environment          Production configuration
  Startup Order        Database readiness dan migration
  Health Checks        Liveness dan readiness
  Logging              Container logs dan journald
  Monitoring           CPU, RAM, disk, uptime
  Backup               PostgreSQL, MongoDB, Redis sesuai peran data
  Recovery             Restore dan recovery verification
  Rollback             Kembali ke image/config sebelumnya
  Incident Response    Triage dan komunikasi

## Praktik

1.  Build image dengan tag versi atau commit SHA.
2.  Publish ke container registry atau transfer image secara terkontrol.
3.  Pull image pada VPS.
4.  Jalankan migration dengan strategi yang aman.
5.  Deploy menggunakan Docker Compose.
6.  Verifikasi health endpoint, domain, HTTPS, dan koneksi database.
7.  Periksa log aplikasi dan container.
8.  Simulasikan kegagalan startup dan dependency unavailable.
9.  Buat backup database dan lakukan restore ke environment latihan.
10. Deploy versi baru dan lakukan rollback ke versi sebelumnya.

## Kompetensi akhir

Peserta mampu melakukan deployment yang repeatable, memverifikasi
aplikasi berjalan benar, mengidentifikasi masalah umum, dan memulihkan
service dari kegagalan sederhana.

## Production checklist

-   [ ] Image menggunakan tag versi yang eksplisit.
-   [ ] Secret tidak berada di repository atau image.
-   [ ] Database hanya dapat diakses dari jaringan yang diperlukan.
-   [ ] Volume persistence telah dikonfigurasi.
-   [ ] Health endpoint dapat diperiksa.
-   [ ] Log dapat diakses tanpa masuk ke container.
-   [ ] Backup dan prosedur restore telah diuji.
-   [ ] HTTPS aktif dan renewal certificate terjadwal.
-   [ ] Firewall hanya membuka port yang diperlukan.
-   [ ] Prosedur update dan rollback didokumentasikan.

## Pertanyaan evaluasi

1.  Mengapa deployment harus menggunakan artifact yang dapat
    diidentifikasi?
2.  Apa perbedaan health check container dan health aplikasi?
3.  Mengapa backup tanpa uji restore belum cukup?
4.  Bagaimana menentukan apakah deployment berhasil?
5.  Apa langkah awal ketika service tidak dapat diakses setelah release?
