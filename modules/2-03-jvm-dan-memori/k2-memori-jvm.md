# K2. Memori JVM: heap, stack, dan tiga jenis "habis" [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** JVM membagi memori jadi beberapa area dengan tugas berbeda. **Heap**
  menyimpan semua objek (`new ...`) dan dipakai bersama semua thread. **Stack**
  milik satu thread: berisi variabel lokal dan jejak pemanggilan method. **Metaspace**
  menyimpan data kelas yang sudah dimuat, di luar heap. Tiap area bisa habis dengan
  gejala yang berbeda, jadi kamu harus tahu yang mana yang habis.
- **Mekanisme:** `new byte[1024]` membuat objek di heap, variabelnya hanya
  menyimpan referensi di stack. Batas heap diatur `-Xmx`. Kalau heap penuh dan GC
  tidak bisa membebaskan apa pun: `OutOfMemoryError: Java heap space`. Tiap
  pemanggilan method menambah satu *frame* di stack thread. Rekursi tanpa dasar
  menghabiskan stack: `StackOverflowError` (ukuran diatur `-Xss`). Metaspace habis
  kalau terlalu banyak kelas dimuat (batas `-XX:MaxMetaspaceSize`): `OutOfMemoryError:
  Metaspace`. Nilai `static` ada di heap, tetapi daftar `static` itu sendiri
  terikat pada kelasnya.
- **Analogi:** heap adalah gudang bersama satu kantor. Stack adalah meja kerja
  tiap orang, kecil dan hanya untuk catatan yang sedang dikerjakan. Metaspace
  adalah lemari buku panduan kantor.
- **Contoh konkret:** service dengan `-Xmx512m` di container berbatas 512 MB
  akan di-kill OS lebih dulu, karena JVM butuh memori di luar heap juga (stack
  tiap thread, metaspace, dan lainnya). Jadi `-Xmx` harus lebih kecil dari batas
  container, jangan sama.
- **Salah kaprah umum:** (1) "Semua `OutOfMemoryError` artinya heap kurang."
  Pesannya menyebut area mana (`Java heap space`, `Metaspace`). Baca pesannya.
  (2) "`-Xmx` itu total memori proses." Itu hanya batas heap. (3) "Variabel
  lokal disimpan di heap." Variabel lokal di stack. Yang di heap adalah
  objek yang ditunjuknya.
- **Di luar heap:** memori fisik proses (`VmRSS` di Linux) lebih besar daripada
  `-Xmx`, karena ada stack tiap thread, metaspace, kode hasil kompilasi, dan
  keperluan JVM. `StackOverflowError` hanya mengenai thread yang stack-nya
  penuh; kalau tertangkap, proses bisa terus melayani.
- **Pendalaman:** [S] batas memori container dan `-XX:MaxRAMPercentage`.
  [B] struktur Young dan Old generation di heap (dibahas singkat di K3).

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Fitur menelusuri komentar bersarang memakai rekursi yang
  syarat berhentinya benar, datanya tidak berputar. Untuk satu utas dengan
  kedalaman 100.000 ia gagal `StackOverflowError`. Apa sebabnya, dan apa
  pilihanmu?
- **Pertanyaan varian:** Dua container berbatas sama, `-Xmx` sama. Yang punya
  ratusan thread dibunuh OS, yang lain tidak. Log tidak memuat
  `OutOfMemoryError`. Kenapa bisa, dan apa yang kamu ukur?
- **Kriteria tuntas:** Tiap panggilan butuh satu frame, dan kedalaman itu
  melebihi ukuran stack, bukan heap. Pilihan: ubah jadi loop dengan tumpukan
  sendiri (`ArrayDeque`, di heap), batasi kedalaman data, atau perbesar stack
  dengan sadar biayanya. `-Xmx` tidak berpengaruh. Varian: memori di luar heap
  (stack per thread dan lainnya) ikut dihitung batas container. Ukur memori
  proses (`VmRSS`) dan jumlah thread, bandingkan dengan `-Xmx`; turunkan
  thread atau `-Xmx`, atau naikkan batas container.
- **Jawaban keliru yang lazim:** "Tambah `-Xmx`." "Heap sama, jadi pemakaian
  memorinya pasti sama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Program di bawah menambah 1 MB ke
  daftar `static` tiap 50 ms, dengan heap dibatasi 32 MB. Berapa kira-kira MB
  yang berhasil tersimpan sebelum gagal? Apa yang JVM lakukan saat gagal?
- **Perintah:**
  ```
  mkdir -p ~/labs/jvm-lab/dumps && cd ~/labs/jvm-lab
  cat > Leak.java <<'EOF'
  import java.util.ArrayList;
  import java.util.List;

  public class Leak {
      static final List<byte[]> KEEP = new ArrayList<>();
      public static void main(String[] args) throws Exception {
          while (true) {
              KEEP.add(new byte[1024 * 1024]); // 1 MB
              if (KEEP.size() % 10 == 0) System.out.println("tersimpan: " + KEEP.size() + " MB");
              Thread.sleep(50);
          }
      }
  }
  EOF
  java -Xmx32m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=$HOME/labs/jvm-lab/dumps Leak.java
  ls -lh dumps/
  ```
  Lalu coba stack: simpan `Deep.java` (method yang memanggil dirinya sendiri
  sambil menghitung kedalaman, ditangkap dengan `catch (StackOverflowError e)`),
  jalankan `java -Xss256k Deep.java` dan `java Deep.java`, bandingkan kedalamannya.
- **Hasil diharapkan:** Hanya belasan MB tersimpan (jauh di bawah 32; di mesin
  pengembang baris terakhir yang tercetak adalah 10 MB), lalu
  `java.lang.OutOfMemoryError: Java heap space`. Ada file `.hprof` di `dumps/`
  (puluhan MB). `Deep` dengan `-Xss256k` berhenti pada kedalaman jauh lebih
  kecil daripada tanpa flag. Angka pasti bisa berbeda per mesin. TODO(verify): ulang di VPS.
- **Gerbang 2:** Heap tidak bisa terisi penuh 32 MB oleh data kita saja karena
  JVM memakai sebagian heap untuk objeknya sendiri, dan objek besar butuh
  ruang berurutan (sisa ruang yang terpecah tidak muat satu array 1 MB).
  TODO(verify): penjelasan fragmentasi untuk collector bawaan. Dump ditulis otomatis
  karena flag `-XX:+HeapDumpOnOutOfMemoryError`: itu bukti yang tinggal kamu
  baca setelah crash, jadi di production flag ini sebaiknya selalu menyala.
  Kalau `Deep` dengan `-Xss` kecil berhenti lebih awal, itu membuktikan stack
  terpisah dari heap dan diatur flag sendiri.
