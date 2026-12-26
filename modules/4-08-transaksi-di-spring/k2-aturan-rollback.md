# K2. Aturan rollback dan rollback-only [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Bawaannya Spring rollback hanya untuk `RuntimeException` dan `Error`. **Checked
  exception tetap commit.** Atur dengan `rollbackFor`, atau buat exception bisnismu unchecked.
- **Mekanisme:** Proxy melihat exception yang **keluar** dari method. Exception yang kamu tangkap
  di dalam method tidak ia lihat, jadi ia mencoba commit. Kecuali yang gagal perintah SQL di
  PostgreSQL: transaksinya sudah batal, dan commit berubah jadi rollback. Beda lagi kalau exception itu keluar dari method
  transaksional **lain** yang ikut transaksi yang sama: proxy dalam menandai transaksi
  **rollback-only**. Tanda itu tidak bisa dicabut. Saat proxy luar mencoba commit, ia rollback dan
  melempar `UnexpectedRollbackException`.
- **Analogi:** Formulir yang sudah dicap "BATAL" oleh bagian keuangan. Kamu boleh mengabaikan
  teriakannya, tapi loket akhir tetap menolak. Analogi ini berhenti di satu titik: di Spring,
  kamu baru tahu formulirnya ditolak saat sampai di loket akhir.
- **Contoh konkret:** Hands-on: empat kasus, satu tabel `audit_log`, hitung baris tersisa.
- **Salah kaprah umum:** (1) "Semua exception membatalkan transaksi." (2) "Sudah saya `catch`,
  jadi aman." Lihat kasus `telan`. (3) "`try-catch` kosong memperbaiki
  `UnexpectedRollbackException`." Keputusan rollback sudah diambil di bawah.
- **Pendalaman:** [S] `noRollbackFor`. [S] `@EnableTransactionManagement(rollbackOn =
  ALL_EXCEPTIONS)` mengubah bawaan seluruh aplikasi. TODO(verify): jalankan di versi referensi.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `daftar()` bertanda `@Transactional(rollbackFor = IOException.class)`, menyimpan akun,
  lalu kodenya sendiri melempar `new SQLException("kode pos tak dikenal")` (tidak ada perintah
  database yang gagal). Apa isi database, dan kenapa?
- **Pertanyaan varian:** `luar()` yang transaksional memanggil method `@Transactional` di bean lain. Method
  itu melempar `Exception` (checked, tanpa `rollbackFor`), dan `luar()` menangkapnya lalu selesai
  normal. Apa yang terjadi saat `luar()` selesai?
- **Kriteria tuntas:** Akun ter-commit: `SQLException` checked dan bukan turunan `IOException`, jadi
  aturan tambahan tidak mengenainya; pemanggil tetap menerima error. Varian: commit biasa, tanpa
  `UnexpectedRollbackException`, karena menurut aturan proxy dalam exception checked tidak
  membatalkan, jadi tidak ada cap rollback-only.
- **Jawaban keliru yang lazim:** "Ada `rollbackFor`, jadi semua checked rollback." / "Exception dari bean lain pasti
  mencap rollback-only."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiap kasus menulis satu baris lalu gagal. Untuk
  `runtime`, `checked`, `dengan-aturan`, dan `telan`: berapa baris tersisa?
- **Perintah:**
  ```
  cd ~/labs/spring/4-08 && L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/RollbackService.java <<'EOF'
  package lab.idp.toko.latihan;

  import lab.idp.toko.entity.AuditLog;
  import lab.idp.toko.repository.AuditLogRepository;
  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Transactional;

  @Service
  class Dalam {
      @Transactional public void gagal() { throw new IllegalStateException("dalam gagal"); }
  }

  @Service
  public class RollbackService {
      private final AuditLogRepository logs;
      private final Dalam dalam;
      RollbackService(AuditLogRepository logs, Dalam dalam) { this.logs = logs; this.dalam = dalam; }

      private void tulis(String kasus) { logs.save(new AuditLog("K2", kasus)); }

      @Transactional public void runtime() {
          tulis("runtime"); throw new IllegalStateException("x");
      }
      @Transactional public void checked() throws Exception {
          tulis("checked"); throw new Exception("x");
      }
      @Transactional(rollbackFor = Exception.class) public void denganAturan() throws Exception {
          tulis("dengan-aturan"); throw new Exception("x");
      }
      @Transactional public void telan() {
          tulis("telan");
          try { dalam.gagal(); } catch (IllegalStateException e) { /* "aman" */ }
      }
  }
  EOF
  cat > $L/RollbackController.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.web.bind.annotation.*;

  @RestController
  class RollbackController {
      private final RollbackService s;
      RollbackController(RollbackService s) { this.s = s; }

      @GetMapping("/latihan/rollback/{kasus}")
      String jalankan(@PathVariable String kasus) {
          try {
              switch (kasus) {
                  case "runtime" -> s.runtime();
                  case "checked" -> s.checked();
                  case "dengan-aturan" -> s.denganAturan();
                  default -> s.telan();
              }
              return "tanpa exception";
          } catch (Exception e) {
              return e.getClass().getSimpleName();
          }
      }
  }
  EOF
  pm -qc "DELETE FROM audit_log"
  nyala
  for k in runtime checked dengan-aturan telan; do echo "$k: $(curl -s localhost:$APP_PORT/latihan/rollback/$k)"; done
  pm -tAc "SELECT detail FROM audit_log WHERE aksi = 'K2'"
  mati; rm -r $L
  ```
- **Hasil diharapkan:** `runtime: IllegalStateException`, `checked: Exception`,
  `dengan-aturan: Exception`, `telan: UnexpectedRollbackException`. Query hanya menghasilkan satu
  baris: `checked`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjuk kenapa `telan` tidak menyisakan
  baris padahal exception-nya ditangkap.
