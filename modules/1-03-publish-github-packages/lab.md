# Tugas mandiri

Mentee mengerjakan sendiri. Mentor memberi petunjuk bertahap. **Token tidak pernah dicetak.**

## Hasil akhir
`greeting-lib` versi `1.1.1` terbit di GitHub Packages milikmu dan dipakai `catalog-service`
yang diunduh dari sana. Ada catatan singkat.

## Langkah
1. Perbaiki satu hal kecil di `Greeter` (mis. tanda baca), naikkan versi ke `1.1.1`. Kenapa PATCH?
2. `./mvnw clean deploy` di library. Pastikan `BUILD SUCCESS`.
3. Buka tab Packages di repository GitHub-mu dan pastikan `1.1.1` ada.
4. Di `catalog-service`, ubah versi dependency ke `1.1.1`.
5. Hapus salinan lokal (`rm -rf ~/.m2/repository/id/lab/greeting-lib`), lalu
   `./mvnw clean package`. Buktikan jar kembali diunduh.
6. Pastikan tidak ada token di project: `grep -rn "ghp_\|github_pat_" ~/labs || echo bersih`
7. Tulis `~/labs/greeting-lib/NOTES.md` (5 baris): bedanya `install` dan `deploy`, kenapa `id`
   harus sama, kenapa token di environment, dan kenapa `1.1.1` tidak boleh ditimpa.

## Petunjuk khusus modul
- 401 atau 403: "Variable `GITHUB_TOKEN` terisi di terminal ini? Izin token mencakup paket?"
  (cek **keberadaannya**, bukan nilainya: `[ -n "$GITHUB_TOKEN" ] && echo ada`)
- 404: "Owner di URL huruf kecil semua? Nama repository benar?"
- Tidak ketemu saat memakai: "`<repositories>` dan `<server>` dengan `id` sama sudah ada di sisi pemakai?"
