# K1. `@Async` dan proxy [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@Async` menyuruh method jalan di thread lain, dan pemanggilnya langsung lanjut. Sama seperti
  `@Transactional` (4-08), yang bekerja adalah **proxy**. Panggilan `this.method()` melewatinya,
  jadi method tetap jalan di thread pemanggil. Tidak ada error.
- **Mekanisme:** `@EnableAsync` menyalakan fiturnya. Proxy menyerahkan panggilan ke sebuah executor. Kalau kamu
  tidak membuat executor sendiri, Spring Boot menyediakan `applicationTaskExecutor` (nama thread
  `task-`) dengan antrean **tanpa batas**.
- **Fakta tambahan (dicoba):** Bean yang disuntikkan berkelas `...$$SpringCGLIB$$0`. Objek buatan `new`
  tidak punya proxy, jadi methodnya jalan di thread pemanggil. Bean executor buatan sendiri membuat
  `applicationTaskExecutor` tidak lagi dibuat: sebut nama executor di `@Async("...")`.
- **Analogi:** Kamu menitip surat ke resepsionis, lalu kembali bekerja. Kalau kamu antar sendiri lewat pintu
  belakang, resepsionis tidak pernah tahu. Bedanya dengan kantor: di sini tidak ada yang menegur.
- **Contoh konkret:** Hands-on: dua panggilan ke method `@Async` yang sama, satu dari luar, satu dari dalam class.
- **Salah kaprah umum:** (1) "Tanpa `@EnableAsync` juga jalan." Tidak, anotasinya diabaikan. (2) "`@Async` default
  membuat thread tanpa batas." Di Spring Boot bukan thread yang tanpa batas, tetapi antreannya.
  (3) "Return `String` boleh." Pakai `void` atau `CompletableFuture`.
- **Pendalaman:** [S] Method `@Async` harus bisa dibungkus proxy: hindari `private`. [B] Virtual thread
  (`spring.threads.virtual.enabled`) mengganti jenis executor bawaan. TODO(verify): perilaku itu.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `hitung(n)` bertanda `@Async`, ada di bean lain, mengembalikan `CompletableFuture`, dan
  butuh 2 detik. Executor bawaan. Controller menulis `hitung(1).join(); hitung(2).join(); hitung(3).join();`.
  Berapa lama kira-kira, dan bagaimana mempercepatnya?
- **Pertanyaan varian:** Rekanmu menulis `@Autowired @Lazy private Laporan diri;` di dalam class `Laporan`,
  lalu memanggil `diri.buat()` (bertanda `@Async`) dari method lain di class itu. Thread mana yang
  mengerjakan, dan kenapa?
- **Kriteria tuntas:** Kurang lebih 6 detik: tiap `join()` menunggu sebelum tugas berikut dikirim. Mulai
  ketiganya dulu, baru `join()`: kurang lebih 2 detik. Varian: thread executor, karena `diri` adalah proxy yang
  disuntikkan Spring, bukan `this`. Jalan, tetapi memisahkan ke bean lain lebih jelas.
- **Jawaban keliru yang lazim:** "Sudah `@Async`, jadi otomatis paralel."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Thread apa yang tercetak untuk panggilan dari luar, dan dari dalam class?
- **Perintah:**
  ```
  cd ~/labs/spring/6-02 && L=src/main/java/lab/idp/notif/latihan && mkdir -p $L || echo "STOP: folder ~/labs/spring/6-02 tidak ada, ulangi Persiapan"
  cat > $L/LatihanAsync.java <<'EOF'
  package lab.idp.notif.latihan;

  import org.springframework.context.annotation.Configuration;
  import org.springframework.scheduling.annotation.Async;
  import org.springframework.scheduling.annotation.EnableAsync;
  import org.springframework.stereotype.Service;
  import org.springframework.web.bind.annotation.*;

  @Configuration
  @EnableAsync
  class LatihanAsync {}

  @Service
  class Pencatat {
      @Async
      public void catat(String asal) {
          System.out.println(">> " + asal + " thread=" + Thread.currentThread().getName());
      }

      public void dariDalam() {
          this.catat("dalam");
      }
  }

  @RestController
  class K1Controller {
      private final Pencatat p;
      K1Controller(Pencatat p) { this.p = p; }

      @GetMapping("/latihan/k1")
      String k1() {
          p.catat("luar");
          p.dariDalam();
          return "selesai";
      }
  }
  EOF
  nyala; api /latihan/k1; sleep 1; grep '^>>' app.log
  mati; rm -r $L
  ```
- **Hasil diharapkan:** Baris `luar` memakai thread `task-1`. Baris `dalam` memakai thread request (`http-nio-58620-exec-`
  diikuti angka). Urutan kedua baris bisa berbeda.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjuk satu kata di kode yang membuat proxy terlewati.
