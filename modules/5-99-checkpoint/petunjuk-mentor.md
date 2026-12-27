# Petunjuk berjenjang 5-99 (hanya untuk mentor)

Berkas ini dibaca mentor (agen), bukan mentee. Mentee tidak membukanya sebelum selesai; mentor membuka satu tingkat
saja, hanya setelah mentee mencoba sendiri dan macet.

Naik satu level hanya setelah mentee mencoba sendiri dan macet di bug yang sama dua kali.
**Level 1 dan 2 boleh; level 3 atau 4 berarti gerbang 4 belum lulus untuk bug itu** (catat di
`progress.md`). Jangan menyebut nama bug atau level.

| Laporan | Level 1 (pertanyaan penuntun) | Level 2 (arah) | Level 3 (hampir jawaban) |
|---|---|---|---|
| 1 | "Di mana angka itu dihitung, dan apa yang perlu dipalsukan untuk menjalankan barisnya?" | "Pilih nilai persis di batas. Level mana yang menghitung tanpa database dan tanpa HTTP?" | "Mockito dengan `@InjectMocks`, subtotal tepat di batas. `>` atau `>=`?" |
| 2 | "`500` itu berasal dari validasi, controller, atau database? Siapa yang seharusnya menolak?" | "Validasi item di dalam daftar butuh sesuatu pada daftarnya. Level mana yang menjalankan validasi tanpa database?" | "`@WebMvcTest`, item berjumlah 0, harapkan `400` dan service tidak dipanggil. Cari `@Valid`." |
| 3 | "Kalau kamu yang menyuruh mock repository, siapa yang menjalankan SQL-nya?" | "Kamu butuh baris dengan status dan umur berbeda di database nyata. Level mana?" | "`@DataJpaTest` dengan container, tiga order (BARU lama, DIBAYAR lama, BARU baru). Cari kondisi status di `@Query`." |
| 4 | "Baris tertinggal setelah error: siapa yang memutuskan commit atau rollback? Apakah mock punya transaksi?" | "Kamu butuh database nyata dan gateway yang menolak, lalu hitung baris. Level mana yang punya keduanya tanpa Compose?" | "`IntegrationTestBase`, stub `503`, `count(*)` harus 0. Lihat atribut `@Transactional` di `checkout`." |
| 5 | "Dari file mana tes integrasimu membaca batas timeout? Apakah itu yang dikirim ke container?" | "Stub dengan jeda di antara batas yang kamu mau dan batas bawaan di kode. Apa kata `docker compose exec app env`?" | "Bandingkan nama variabel di `compose.yaml` dengan `application.properties`. Jeda 1200 ms: `502`, dua panggilan." |
