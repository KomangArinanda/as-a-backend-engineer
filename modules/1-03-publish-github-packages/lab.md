# Tugas mandiri

Mentee mengerjakan sendiri. Mentor memberi petunjuk bertahap. **Token tidak pernah dicetak.**

## Sebelum mulai
Butuh akun GitHub. Tanpa akses GitHub, latihan server tiruan di K1 dan K2 beserta break-it tetap
bisa dikerjakan; tugas mandiri ini menunggu, dan modul belum ditandai selesai.

## Hasil akhir
`greeting-lib` versi `1.1.1` terbit di GitHub Packages milikmu dan dipakai `catalog-service`
yang diunduh dari sana. Ada catatan singkat.

## Langkah
TODO(verify): langkah GitHub di bawah belum dijalankan dengan akun sungguhan.

1. Siapkan tujuan: repository GitHub **privat** `greeting-lib`, token classic (`write:packages`),
   `GITHUB_ACTOR` dan `GITHUB_TOKEN` di environment, dan `~/.m2/settings.xml` (cek dulu apakah
   sudah ada, jangan menimpa; izin 600). Ganti blok latihan di kedua `pom.xml` dengan alamat
   GitHub-mu (`<owner>` huruf kecil). Contoh bentuknya ada di halaman K1 dan K2.
2. Perbaiki satu hal kecil di `Greeter` (mis. tanda baca), naikkan versi ke `1.1.1`. Kenapa PATCH?
3. `./mvnw clean deploy` di library. Pastikan `BUILD SUCCESS`.
4. Buka tab Packages di repository GitHub-mu dan pastikan `1.1.1` ada.
5. Di `catalog-service`, ubah versi dependency ke `1.1.1`.
6. Singkirkan salinan lokal tanpa menghapusnya
   (`mv ~/.m2/repository/id/lab/greeting-lib ~/labs/greeting-lib-lokal-lama`), lalu
   `./mvnw clean package`. Buktikan jar kembali diunduh.
7. Pastikan tidak ada token di project: `grep -rn "ghp_\|github_pat_" ~/labs || echo bersih`
8. Tulis `~/labs/greeting-lib/NOTES.md` (5 baris): bedanya `install` dan `deploy`, kenapa `id`
   harus sama, kenapa token di environment, dan kenapa `1.1.1` tidak boleh ditimpa.

## Petunjuk khusus modul
- 401 atau 403: "Variable `GITHUB_TOKEN` terisi di terminal ini? Izin token mencakup paket?"
  (cek **keberadaannya**, bukan nilainya: `[ -n "$GITHUB_TOKEN" ] && echo ada`)
- 404: "Owner di URL huruf kecil semua? Nama repository benar?"
- 409: "Versi itu sudah pernah terbit?"
- Tidak ketemu saat memakai: "`<repositories>` dan `<server>` dengan `id` sama sudah ada di sisi pemakai?"
