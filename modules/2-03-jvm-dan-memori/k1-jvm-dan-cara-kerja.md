# K1. Apa itu JVM dan bagaimana ia bekerja [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **JVM** (Java Virtual Machine) adalah program yang menjalankan
  **bytecode**, bukan kode Java secara langsung. Kamu menulis `.java`, compiler
  `javac` mengubahnya jadi `.class` (bytecode), dan JVM yang menjalankannya.
  Bedakan tiga istilah: **JVM** (mesin yang menjalankan), **JRE** (JVM plus
  library standar, cukup untuk menjalankan), dan **JDK** (JRE plus alat
  untuk membuat dan mendiagnosis: `javac`, `javap`, `jcmd`).
- **Mekanisme:** Perintah `java` memulai satu proses JVM. JVM memuat kelas
  yang dibutuhkan (class loader), menjalankan bytecode-nya dengan interpreter,
  dan mengompilasi bagian yang sering dipakai jadi kode mesin (JIT, dibahas di K4).
  Selama jalan, JVM mengelola memori (K2) dan membersihkannya (GC, K3), serta
  menjadwalkan thread (modul `2-04`). Bytecode sama di semua OS. Yang berbeda
  hanya JVM-nya: ada satu untuk Linux, satu untuk macOS, dan seterusnya.
- **Bahasa lain di JVM:** Semua bahasa yang dikompilasi ke bytecode bisa jalan
  di JVM, misalnya **Kotlin, Scala, Groovy, Clojure**. Mereka memakai library
  Java, dan mengalami masalah memori, GC, dan thread yang sama dengan Java.
  Jadi ilmu di modul ini berguna walau suatu hari service kamu ditulis dalam
  Kotlin. TODO(verify): daftar bahasa dan statusnya.
- **Analogi:** bytecode itu naskah dalam bahasa universal. JVM adalah
  penerjemah simultan. Naskahnya sama di mana-mana, tiap negara (OS) punya
  penerjemahnya sendiri. Analogi ini berhenti di satu hal: penerjemah JVM
  juga menyusun ulang naskah supaya lebih cepat (JIT).
- **Contoh konkret:** jar yang kamu bangun di laptop macOS bisa dijalankan di
  VPS Linux tanpa build ulang, asalkan di VPS ada JVM yang cukup baru
  (lihat `1-01`). Yang dikirim adalah bytecode, bukan program mesin.
- **Salah kaprah umum:** (1) "JVM itu Java." JVM menjalankan bytecode dari
  bahasa apa pun yang mengarah ke sana. (2) "Java itu diinterpretasi, jadi
  lambat." Bagian yang panas dikompilasi ke kode mesin saat jalan. (3) "JDK dan
  JRE sama saja." Di server cukup JRE, tetapi `jcmd` dan `javap` hanya ada di JDK,
  dan kamu butuh `jcmd` untuk diagnosis. (4) "JDK baru di laptop pasti jalan di
  server lama." Bytecode punya versi, dan JVM yang lebih tua menolak bytecode
  yang lebih baru (`UnsupportedClassVersionError`).
- **Wujud `.class`:** diawali `ca fe ba be`, lalu nomor versi kecil dan utama
  (class file version). JVM menolak nomor utama di atas batasnya saat memuat
  kelas, sebelum kode jalan. `javac --release <versi>` membuat bytecode untuk
  JVM yang dituju. Cek berkas: `javap -v Nama | grep major`.
- **Pendalaman:** [S] JVM punya beberapa implementasi, tetapi yang paling umum
  dan dipakai di sini adalah HotSpot. [B] native image (aplikasi Java
  dikompilasi jadi program mesin) dan trade-off-nya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu mengubah teks di `println` pada `Hello.java`, lupa
  menjalankan `javac`, lalu menjalankan `java Hello`. Apa yang tercetak, dan
  kenapa?
- **Pertanyaan varian:** Rekanmu memakai JDK baru dengan `--release` ke versi
  server yang lebih lama, tetapi kodenya memanggil method library yang baru ada
  di versi JDK-nya. Kapan masalahnya ketahuan, dan apa pilihannya?
- **Kriteria tuntas:** Teks lama. `java Hello` menjalankan bytecode di
  `Hello.class`, bukan sumbernya; `.class` belum diperbarui. Varian: gagal saat
  `javac` (`cannot find symbol`), karena `--release` juga membatasi API ke versi
  yang dituju. Pilihan: pakai method yang ada di versi itu, atau naikkan JVM
  server dan targetnya bersama.
- **Jawaban keliru yang lazim:** "Teks baru, karena JVM membaca `.java`."
  "Gagalnya baru di server."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Setelah `javac Hello.java`, file apa
  yang muncul, dan berisi apa? Apakah isinya kode mesin atau sesuatu yang lain?
- **Perintah:**
  ```
  mkdir -p ~/labs/jvm-lab/hello && cd ~/labs/jvm-lab/hello
  cat > Hello.java <<'EOF'
  public class Hello {
      public static void main(String[] args) {
          System.out.println("halo dari JVM");
      }
  }
  EOF
  javac Hello.java
  ls -l
  od -An -tx1 -N4 Hello.class
  javap -c Hello
  java Hello
  java -XshowSettings:properties -version 2>&1 | grep -E 'java.vm.name|os.name'
  ```
- **Hasil diharapkan:** Muncul `Hello.class`. Empat byte pertamanya `ca fe ba be`
  (penanda berkas class). `javap -c` menampilkan instruksi bytecode seperti
  `getstatic`, `ldc`, `invokevirtual`, bukan kode mesin. `java Hello`
  mencetak `halo dari JVM`. Baris terakhir menunjukkan nama JVM dan OS-mu.
- **Gerbang 2:** Kalau mentee memprediksi kode mesin: tunjukkan hasil `javap`
  dan tanya, "Kenapa file ini bisa kamu salin ke OS lain?" Bytecode yang sama,
  JVM-nya yang menyesuaikan. Kalau ada waktu [B]: minta mentee mencari tahu
  bahasa JVM lain mana yang paling dekat dengan pekerjaannya.
