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
- **Pendalaman:** [S] JVM punya beberapa implementasi, tetapi yang paling umum
  dan dipakai di sini adalah HotSpot. [B] native image (aplikasi Java
  dikompilasi jadi program mesin) dan trade-off-nya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Kamu membangun `catalog-service` di laptop macOS lalu
  menyalin jar-nya ke VPS Linux. Tanpa build ulang, jar itu jalan. Kenapa
  bisa? Apa yang tetap harus ada di VPS?
- **Pertanyaan varian:** Rekanmu membangun project dengan JDK yang lebih baru
  dari yang terpasang di server. Di server muncul
  `UnsupportedClassVersionError`. Apa artinya dan bagaimana memperbaikinya?
- **Kriteria tuntas:** Yang dikirim adalah bytecode yang netral terhadap OS,
  bukan program mesin. Yang tetap harus ada: JVM yang sesuai OS (dan cukup baru).
  Varian: bytecode dibuat untuk versi yang lebih baru daripada yang dikenal
  JVM server. Perbaikan: samakan versi JDK build dan JVM server, atau atur
  target kompilasi supaya cocok. Jangan mengganti salah satu tanpa tahu versi
  yang dipakai.
- **Jawaban keliru yang lazim:** "Harus build ulang di tiap OS." "Library
  server perlu dipasang ulang."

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
