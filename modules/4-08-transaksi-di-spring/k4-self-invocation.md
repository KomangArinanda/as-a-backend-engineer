# K4. Self-invocation: proxy yang terlewati [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Panggilan dari dalam class yang sama (`this.simpan()`) **tidak lewat proxy**.
  `@Transactional` di method yang dipanggil tidak berlaku. Tidak ada error.
- **Mekanisme:** Proxy membungkus dari luar. Begitu kode sudah berada di objek asli, `this`
  menunjuk objek asli. Perbaikan yang lurus: pindahkan method transaksional ke **bean lain** dan
  panggil lewat bean itu. Pemanggilnya jadi mengatur urutan, bean kedua memegang transaksi.
- **Analogi:** Satpam di pintu depan memeriksa tamu. Orang yang sudah di dalam pindah ruangan
  tanpa diperiksa. Analogi ini berhenti di satu titik: di sini tidak ada yang merasa dilewati,
  jadi bug-nya diam.
- **Contoh konkret:** Hands-on: impor dua baris, baris kedua gagal.
- **Salah kaprah umum:** (1) "`@Transactional` di method yang dipanggil sudah cukup." (2)
  "Suntikkan diri sendiri saja." Jalan, tetapi menyembunyikan desain: satu class memegang dua
  tanggung jawab. (3) "Pindahkan anotasi ke method luar, beres." Itu mengubah arti: semua baris
  jadi satu transaksi.
- **Pendalaman:** [S] `TransactionTemplate` untuk mengatur transaksi lewat kode, tanpa proxy.
  [B] AspectJ weaving.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `proses()` (`@Transactional`) memanggil `this.catat()` yang bertanda `REQUIRES_NEW`, lalu
  `proses()` gagal. Apakah catatannya tersisa, dan kenapa?
- **Pertanyaan varian:** Bean lain memanggil `simpan()` (`@Transactional`). `simpan()` menulis satu baris
  lalu `this.validasi()` (`@Transactional(rollbackFor = Exception.class)`) melempar checked
  `Exception` yang keluar dari keduanya. Barisnya tersimpan atau tidak?
- **Kriteria tuntas:** Catatan hilang: lewat `this`, `REQUIRES_NEW` tidak dibaca, jadi `catat()` ikut
  transaksi `proses()` dan ikut rollback. Varian: tersimpan. `rollbackFor` di `validasi()` tidak
  dibaca; yang berlaku aturan `simpan()`, dan bawaannya checked exception commit.
- **Jawaban keliru yang lazim:** "Anotasinya lebih spesifik, jadi tetap menang."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Tiap baris menulis **dua** catatan. Baris `b` gagal di antara
  keduanya. Berapa catatan tersisa untuk jalur `sendiri` dan jalur `bean`?
- **Perintah:**
  ```
  cd ~/labs/spring/4-08 && L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/ImporService.java <<'EOF'
  package lab.idp.toko.latihan;

  import java.util.List;
  import lab.idp.toko.entity.AuditLog;
  import lab.idp.toko.repository.AuditLogRepository;
  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Transactional;
  import org.springframework.transaction.support.TransactionSynchronizationManager;

  @Service
  class PenyimpanBaris {
      private final AuditLogRepository logs;
      PenyimpanBaris(AuditLogRepository logs) { this.logs = logs; }

      @Transactional
      public void simpan(String jalur, String baris) {
          System.out.println(">> " + jalur + " " + baris + " transaksi="
                  + TransactionSynchronizationManager.isActualTransactionActive());
          logs.save(new AuditLog("K4", jalur + " " + baris + " kepala"));
          if (baris.equals("b")) throw new IllegalStateException("baris rusak");
          logs.save(new AuditLog("K4", jalur + " " + baris + " rincian"));
      }
  }

  @Service
  public class ImporService {
      private final AuditLogRepository logs;
      private final PenyimpanBaris penyimpan;
      ImporService(AuditLogRepository logs, PenyimpanBaris penyimpan) {
          this.logs = logs; this.penyimpan = penyimpan;
      }

      public void sendiri() {
          for (String b : List.of("a", "b")) {
              try { this.simpan(b); } catch (IllegalStateException e) { System.out.println(">> gagal " + b); }
          }
      }

      @Transactional
      void simpan(String baris) {
          System.out.println(">> sendiri " + baris + " transaksi="
                  + TransactionSynchronizationManager.isActualTransactionActive());
          logs.save(new AuditLog("K4", "sendiri " + baris + " kepala"));
          if (baris.equals("b")) throw new IllegalStateException("baris rusak");
          logs.save(new AuditLog("K4", "sendiri " + baris + " rincian"));
      }

      public void lewatBean() {
          for (String b : List.of("a", "b")) {
              try { penyimpan.simpan("bean", b); } catch (IllegalStateException e) { System.out.println(">> gagal " + b); }
          }
      }
  }
  EOF
  cat > $L/ImporController.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.web.bind.annotation.*;

  @RestController
  class ImporController {
      private final ImporService s;
      ImporController(ImporService s) { this.s = s; }

      @GetMapping("/latihan/impor")
      String impor() { s.sendiri(); s.lewatBean(); return "selesai"; }
  }
  EOF
  pm -qc "DELETE FROM audit_log"
  nyala; api /latihan/impor; grep '^>>' app.log
  pm -tAc "SELECT detail FROM audit_log WHERE aksi = 'K4' ORDER BY id"
  mati; rm -r $L
  ```
- **Hasil diharapkan:** Log: jalur `sendiri` mencetak `transaksi=false`, jalur `bean` mencetak
  `transaksi=true`. Tabel berisi lima baris: `sendiri a kepala`, `sendiri a rincian`,
  `sendiri b kepala` (separuh jadi), `bean a kepala`, `bean a rincian`. Tidak ada `bean b`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menunjuk satu kata di kode yang membuat
  proxy terlewati.
