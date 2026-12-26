# K3. Path traversal dan lokasi simpan [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Nama berkas dari klien **tidak pernah** menjadi nama di disk. Server membuat nama
  sendiri (UUID), dan menyimpan di folder yang tidak disajikan langsung sebagai web. Nama asli
  hanya data untuk ditampilkan.
- **Mekanisme:** `getOriginalFilename()` mengembalikan string apa adanya, termasuk `../`.
  `folder.resolve(nama)` menyambungnya begitu saja; `..` naik satu folder, dan nama yang diawali
  `/` **mengganti** seluruh folder. `normalize()` lalu `startsWith(folder)` bisa mendeteksinya,
  tetapi nama UUID menghilangkan masalahnya sejak awal. **Web root** adalah folder yang isinya
  dikirim server begitu diminta; berkas upload di sana bisa dibuka (dan dijalankan browser)
  tanpa lewat kodemu.
- **Analogi:** Penitipan tas memberi nomor sendiri; ia tidak menaruh tas di rak yang kamu sebut.
  Analogi ini berhenti di satu titik: nomor acak bukan pengganti pemeriksaan hak akses.
- **Contoh konkret:** Hands-on: berkas "upload" muncul di akar proyek.
- **Salah kaprah umum:** (1) "Browser tidak akan mengirim `../`." Penyerang tidak memakai browser.
  (2) "Cukup hapus `../` dengan `replace`." `....//` menjadi `../` setelah dihapus. (3) "UUID sudah
  berarti privat." Siapa pun yang tahu id bisa mengunduh kalau tidak ada otorisasi.
- **Pendalaman:** [S] Symlink di dalam folder upload dan nama khusus Windows. TODO(verify).

## Studi kasus (dipakai di halaman materi)
Upload invoice bernama UUID, tetapi isian `bulan` disambung dengan `resolve`. `../../nyasar` dan
path absolut ditulis di luar `data/invoice` (`200`). Dengan `YearMonth.parse`, keduanya dan
`2026-13` dijawab `400`. Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu memeriksa begini: `tujuan = folder.resolve(x).normalize()`, lalu
  `tujuan.toString().startsWith(folder.toString())`. Folder `/app/data/upload`. Masih adakah
  nilai `x` yang lolos padahal di luar folder?
- **Pertanyaan varian:** Semua upload sudah dinamai UUID. Fitur baru menerima satu ZIP lalu
  mengekstrak tiap isinya ke folder memakai nama di dalam ZIP. Amankah?
- **Kriteria tuntas:** Ada: folder saudara yang namanya berawalan sama, misalnya
  `../upload-lama/x`; bandingkan sesama `Path` (per segmen), bukan string. Varian: tidak; nama
  entri ZIP juga input luar yang membentuk path (bisa berisi `..`), jadi beri nama sendiri atau
  periksa tiap entri dengan `normalize()` dan `Path.startsWith`.
- **Jawaban keliru yang lazim:** "Aman, sudah di-`normalize()`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Folder simpan `data/latihan`. Ke mana berkas bernama
  `../../lolos.txt` ditulis?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/berkas/latihan; mkdir -p $L contoh
  printf 'isi kiriman\n' > contoh/kiriman.txt
  cat > $L/SimpanController.java <<'EOF'
  package lab.idp.berkas.latihan;

  import java.io.IOException;
  import java.nio.file.Files;
  import java.nio.file.Path;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.multipart.MultipartFile;

  @RestController
  class SimpanController {

      @PostMapping("/latihan/simpan")
      String simpan(@RequestParam("file") MultipartFile file) throws IOException {
          Path folder = Files.createDirectories(Path.of("data/latihan").toAbsolutePath());
          Path tujuan = folder.resolve(file.getOriginalFilename());
          file.transferTo(tujuan);
          return tujuan.normalize() + " di-dalam=" + tujuan.normalize().startsWith(folder);
      }
  }
  EOF
  nyala
  api /latihan/simpan -F 'file=@contoh/kiriman.txt;filename=../../lolos.txt'
  api /latihan/simpan -F "file=@contoh/kiriman.txt;filename=$PWD/contoh/absolut.txt"
  ls lolos.txt contoh/absolut.txt
  mati; rm $L/*.java lolos.txt contoh/absolut.txt; rmdir $L
  ```
- **Hasil diharapkan:** Dua-duanya `200` dengan `di-dalam=false`; path pertama berakhir
  `6-01/lolos.txt` (akar proyek), yang kedua `6-01/contoh/absolut.txt`. `ls` menemukan keduanya.
  Semua masih di folder lab; di server nyata targetnya bisa berkas konfigurasi.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menulis ulang baris `tujuan` supaya `ls`
  di atas tidak menemukan apa pun.
