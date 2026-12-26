# K7. Template Method: kerangka tetap, langkah bisa diganti [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Beberapa pekerjaan punya urutan yang sama tetapi isi langkahnya
  berbeda: baca baris, validasi, simpan, laporkan. **Template Method** menaruh
  urutan itu di satu method (`final`) di class abstrak, dan membiarkan subclass
  mengisi langkah-langkahnya. Kerangka tidak bisa dirusak, isi bisa diganti.
- **Mekanisme:** `abstract class Impor` punya `final int jalankan(...)` yang
  memanggil `valid(...)` dan `simpan(...)` (abstrak) serta `selesai(...)` (punya
  isi bawaan yang boleh diganti, disebut *hook*). Subclass memakai `@Override`.
  Di Spring, `JdbcTemplate` memegang urutan "buka koneksi, jalankan, tutup,
  terjemahkan error", kamu hanya memberi SQL dan cara membaca baris. Di kode
  baru, Strategy lewat lambda sering lebih ringan: `impor(baris, valid,
  simpan)`.
- **Analogi:** Resep dengan kolom kosong: "panaskan, masukkan ____, aduk 5 menit".
  Urutannya sama untuk semua masakan, bahan yang berbeda. Analogi ini berhenti
  di satu titik: resep tidak melarangmu mengubah urutan, sedangkan `final`
  melarang.
- **Contoh konkret:** `ImporEmail` mengisi `valid` (harus ada `@`) dan `simpan`
  (huruf kecil). `jalankan` tetap satu, dan semua baris melewati urutan yang
  sama.
- **Fakta di halaman:** Menimpa method `final` gagal saat kompilasi
  (`overridden method is final`). Studi kasus: kerangka yang tidak `final`
  ditimpa satu subclass, validasi terlewat dan baris rusak masuk gudang;
  diperbaiki dengan `final` dan hook `barisJudul()`.
- **Salah kaprah umum:** (1) "Template Method harus dipakai kapan pun ada
  pewarisan." Pewarisan mengikat subclass pada satu induk. (2) "Boleh
  mengganti method kerangka." Itu sebabnya kerangka ditulis `final`.
  (3) "Lebih baik daripada Strategy." Untuk kerangka yang pendek, Strategy
  dengan lambda lebih mudah dites dan digabung.
- **Pendalaman:** [B] Hook dan "prinsip Hollywood" (jangan panggil kami, kami
  yang panggil kamu).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Method kerangka `final` memanggil `simpan(b)` untuk tiap
  baris. `simpan` melempar exception di baris ketiga, sisanya tidak diproses dan
  laporan tidak keluar. Di mana kamu memperbaikinya, dan kenapa di sana?
- **Pertanyaan varian:** Ada tiga jenis validasi dan tiga tujuan simpan, dan
  semua kombinasi dipakai. Berapa subclass yang kamu butuhkan dengan Template
  Method, dan apa yang kamu tulis dengan Strategy?
- **Kriteria tuntas:** Perbaiki di kerangka (`try/catch` per baris, catat baris
  yang gagal, lanjut; atau `try/finally` untuk laporan) karena sekali tulis
  berlaku untuk semua importer. Menyebut bahwa berhenti total bisa jadi pilihan
  kalau datanya harus masuk semua atau tidak sama sekali adalah nilai tambah.
  Varian: pewarisan butuh sampai sembilan subclass; Strategy cukup tiga
  validasi dan tiga penyimpan yang dirangkai.
- **Jawaban keliru yang lazim:** "Tiap subclass menambah `try/catch` sendiri."
  "Tiga tambah tiga subclass sudah cukup."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiga baris diberikan ke `ImporEmail`:
  `Ani@x.id`, `tanpa-at`, `BUDI@x.id`. Apa yang tercetak, dan berapa yang
  dilaporkan selesai?
- **Perintah:**
  ```
  cd ~/labs/pola
  cat > Cetakan.java <<'EOF'
  import java.util.List;

  public class Cetakan {
      abstract static class Impor {
          final int jalankan(List<String> baris) {
              int ok = 0;
              for (String b : baris) {
                  if (!valid(b)) { System.out.println("lewati: " + b); continue; }
                  simpan(b);
                  ok++;
              }
              selesai(ok);
              return ok;
          }
          abstract boolean valid(String b);
          abstract void simpan(String b);
          void selesai(int n) { System.out.println("selesai " + n); }
      }

      static class ImporEmail extends Impor {
          @Override boolean valid(String b) { return b.contains("@"); }
          @Override void simpan(String b) { System.out.println("simpan " + b.toLowerCase()); }
      }

      public static void main(String[] args) {
          new ImporEmail().jalankan(List.of("Ani@x.id", "tanpa-at", "BUDI@x.id"));
      }
  }
  EOF
  java Cetakan.java
  ```
- **Hasil diharapkan:** `simpan ani@x.id`, `lewati: tanpa-at`, `simpan
  budi@x.id`, `selesai 2`.
- **Gerbang 2:** Kalau mentee ingin mengubah urutan di subclass: tunjukkan
  bahwa `final` menolaknya saat kompilasi, lalu tanya langkah mana yang
  memang boleh diganti.
