# K5. Matriks ancaman upload [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Daftar ancaman upload secara sistematis: apa yang bisa salah, lewat jalan mana, apa
  penahannya, bagaimana membuktikannya, dan apa yang tersisa.
- **Mekanisme:** Telusuri alur dari request sampai unduhan. Di tiap langkah tanya: siapa mengisi
  nilai ini, dan apa akibat terburuknya? Satu ancaman sebaiknya punya lebih dari satu lapis
  (**defense in depth**). Ancaman yang sering terlupa: disk penuh oleh banyak berkas sah (kuota,
  rate limit), polyglot, berkas berisi malware (pemindai), arsip yang mengembang (**zip bomb**),
  metadata foto (lokasi GPS), dan unduhan oleh orang yang tidak berhak (otorisasi, 6-03).
- **Analogi:** Memeriksa rumah pintu demi pintu sambil membawa daftar. Analogi ini berhenti di
  satu titik: rumah tidak menambah pintu sendiri, sedangkan fitur baru menambah jalur serangan.
- **Contoh konkret:** Satu baris matriks:

  | Ancaman | Jalur | Mitigasi | Bukti | Sisa risiko |
  |---|---|---|---|---|
  | HTML menyamar gambar | isi berkas | deteksi isi + allow-list; `attachment`, `nosniff` | `curl` menjawab `415` | polyglot |

- **Salah kaprah umum:** (1) "Sudah pakai Tika, selesai." Tika menutup satu baris saja.
  (2) "Batas per berkas mencegah disk penuh." Seribu berkas kecil tetap memenuhi disk.
  (3) "Mitigasi tanpa bukti." Kalau tidak pernah dicoba, anggap belum ada.
- **Pendalaman:** Pemindai malware (misalnya ClamAV) secara asinkron: berkas dikarantina sampai
  lolos. TODO(verify): tidak diuji di modul ini.

## Studi kasus (dipakai di halaman materi)
JPEG berisi EXIF GPS rekaan yang disalin apa adanya tetap membawa koordinat (813 byte). Ditulis
ulang dengan `ImageIO.read` lalu `write`, EXIF hilang (675 byte). Orientasi EXIF ikut hilang.
Cerita laporannya rekaan.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Fitur baru "impor dari URL": pengguna menempel alamat, server mengambil
  berkasnya lalu menyimpannya. Telusuri alurnya. Penahan mana dari jalur upload yang tidak ikut,
  dan apa yang baru?
- **Pertanyaan varian:** Baris "disk penuh" kini berbunyi: mitigasi kuota 100 MB per akun, bukti
  akun uji ditolak saat melewati 100 MB. Apa yang kamu tulis di kolom sisa risiko?
- **Kriteria tuntas:** Batas multipart tidak berlaku untuk berkas yang diambil server sendiri,
  jadi ukuran harus dibatasi saat membaca; nama dan tipe dari seberang tetap input luar; baru:
  pengguna memilih alamat yang dihubungi server (termasuk alamat internal). Varian, minimal satu
  dengan alasan: banyak akun membuat total tetap tak terbatas; disk sementara terpakai sebelum
  kuota dicek; upload bersamaan bisa sama-sama lolos cek. TODO(mentor): berapa butir yang cukup.
- **Jawaban keliru yang lazim:** "Sama saja, validasinya tinggal dipanggil lagi."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Batas 1 MB per berkas. Berapa isi disk setelah 30 upload
  sah berurutan, dan apa yang menghentikannya?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/berkas/latihan; mkdir -p $L contoh data/banjir
  head -c 900000 /dev/zero > contoh/900k.bin
  cat > $L/BanjirController.java <<'EOF'
  package lab.idp.berkas.latihan;

  import java.io.IOException;
  import java.io.InputStream;
  import java.nio.file.Files;
  import java.nio.file.Path;
  import java.util.UUID;
  import org.springframework.web.bind.annotation.*;
  import org.springframework.web.multipart.MultipartFile;

  @RestController
  class BanjirController {

      @PostMapping("/latihan/banjir")
      long simpan(@RequestParam("file") MultipartFile file) throws IOException {
          try (InputStream in = file.getInputStream()) {
              return Files.copy(in, Path.of("data/banjir", UUID.randomUUID().toString()));
          }
      }
  }
  EOF
  nyala
  for i in $(seq 30); do curl -s -o /dev/null -w '%{http_code}\n' -F file=@contoh/900k.bin localhost:$APP_PORT/latihan/banjir; done | sort | uniq -c
  ls data/banjir | wc -l; du -sh data/banjir
  mati; rm $L/*.java data/banjir/* contoh/900k.bin; rmdir $L data/banjir
  ```
- **Hasil diharapkan:** 30 kali `200`, `30` berkas, kurang lebih `26M`. Tidak ada yang
  menghentikannya.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menulis baris matriks untuk ancaman ini.
