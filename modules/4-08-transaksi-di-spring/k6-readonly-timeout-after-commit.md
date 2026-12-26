# K6. `readOnly`, timeout, dan efek setelah commit [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `readOnly = true` menandai transaksi baca. `timeout` membatasi lamanya. Efek ke luar
  (email, pesan, panggilan HTTP) dijalankan **setelah commit**, lewat
  `@TransactionalEventListener`.
- **Mekanisme:** Pada `readOnly`, Hibernate tidak melakukan flush otomatis, jadi perubahan entity
  **hilang diam-diam**, dan koneksi ditandai read-only sehingga SQL tulis ditolak database.
  `timeout` diperiksa saat ada akses database, bukan seperti alarm yang memotong kodemu.
  `@TransactionalEventListener` fase bawaannya after-commit. Di fase itu transaksi lama sudah
  selesai: menulis database butuh `REQUIRES_NEW`, kalau tidak tulisannya hilang.
- **Analogi:** Surat undangan baru dikirim setelah gedung benar-benar dipesan. Analogi ini berhenti
  di satu titik: kalau aplikasi mati antara commit dan kirim, suratnya tidak pernah terkirim.
- **Contoh konkret:** Hands-on: email palsu yang dicetak ke log.
- **Salah kaprah umum:** (1) "`readOnly` menjamin tidak ada tulisan dan error kalau ada." Lihat
  entity. (2) "Kirim email di dalam transaksi, kalau gagal ikut rollback." Email tidak bisa
  ditarik. (3) "After-commit sudah andal." Untuk jaminan terkirim butuh pola outbox.
- **Pendalaman:** [B] transactional outbox. [B] after-commit ditambah `@Async`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Listener after-commit memanggil API gudang. API-nya timeout dan listener melempar
  exception. Apa nasib order, apa yang diterima pemanggil, dan apa yang terjadi pada pesan ke gudang?
- **Pertanyaan varian:** Method `readOnly = true` memanggil method `@Transactional` (bawaan) di bean lain
  yang mengubah status sebuah entity. Tersimpankah perubahannya?
- **Kriteria tuntas:** Order tetap tersimpan (sudah commit). Pemanggil menerima sukses; exception-nya
  hanya tercatat di log. Tidak ada yang mengulang pesan ke gudang, dan karena timeout, belum tentu
  gudang tidak menerimanya: butuh outbox atau pengulangan yang idempoten (3-07 K6).
  Varian: tidak tersimpan, tanpa error. Method dalam ikut transaksi luar yang sudah `readOnly`;
  anotasinya tidak membuka transaksi baru.
- **Jawaban keliru yang lazim:** "Exception di listener membatalkan order."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Order gagal sesudah event dikirim. Listener mana yang tetap
  "mengirim email"? Dan apa yang terjadi pada status order yang diubah di transaksi `readOnly`?
- **Perintah:**
  ```
  cd ~/labs/spring/4-08 && L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/EfekController.java <<'EOF'
  package lab.idp.toko.latihan;

  import lab.idp.toko.entity.AuditLog;
  import lab.idp.toko.repository.AuditLogRepository;
  import lab.idp.toko.repository.OrderRepository;
  import org.springframework.context.ApplicationEventPublisher;
  import org.springframework.context.event.EventListener;
  import org.springframework.jdbc.core.simple.JdbcClient;
  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Transactional;
  import org.springframework.transaction.event.TransactionalEventListener;
  import org.springframework.web.bind.annotation.*;

  record OrderDibuat(boolean gagal) {}

  @Service
  class Pengirim {
      private final AuditLogRepository logs;
      Pengirim(AuditLogRepository logs) { this.logs = logs; }

      @EventListener void langsung(OrderDibuat e) { System.out.println(">> email LANGSUNG gagal=" + e.gagal()); }

      @TransactionalEventListener void sesudahCommit(OrderDibuat e) {
          System.out.println(">> email SESUDAH COMMIT gagal=" + e.gagal());
          logs.save(new AuditLog("K6", "email terkirim"));
      }
  }

  @Service
  class EfekService {
      private final ApplicationEventPublisher events;
      private final OrderRepository orders;
      private final JdbcClient jdbc;
      EfekService(ApplicationEventPublisher events, OrderRepository orders, JdbcClient jdbc) {
          this.events = events; this.orders = orders; this.jdbc = jdbc;
      }

      @Transactional public void pesan(boolean gagal) {
          events.publishEvent(new OrderDibuat(gagal));
          if (gagal) throw new IllegalStateException("commit batal");
      }
      @Transactional(readOnly = true) public void ubahEntity() {
          orders.findById(1L).orElseThrow().ubahStatus("PAID");
      }
      @Transactional(readOnly = true) public void ubahSql() {
          jdbc.sql("UPDATE orders SET status = 'PAID' WHERE id = 1").update();
      }
      @Transactional(timeout = 1) public void lambat() {
          jdbc.sql("SELECT pg_sleep(3)").query().listOfRows();
      }
      @Transactional(timeout = 1) public void tidurLaluQuery() throws InterruptedException {
          Thread.sleep(2000);
          jdbc.sql("SELECT 1").query().listOfRows();
      }
      @Transactional(timeout = 1) public void queryLaluTidur() throws InterruptedException {
          jdbc.sql("SELECT 1").query().listOfRows();
          Thread.sleep(2000);
      }
  }

  @RestController
  class EfekController {
      private final EfekService s;
      EfekController(EfekService s) { this.s = s; }

      @GetMapping("/latihan/efek/{kasus}")
      String jalankan(@PathVariable String kasus) {
          try {
              switch (kasus) {
                  case "sukses" -> s.pesan(false);
                  case "gagal" -> s.pesan(true);
                  case "entity" -> s.ubahEntity();
                  case "sql" -> s.ubahSql();
                  case "tidur-dulu" -> s.tidurLaluQuery();
                  case "tidur-akhir" -> s.queryLaluTidur();
                  default -> s.lambat();
              }
              return "tanpa exception";
          } catch (Exception e) {
              String m = String.valueOf(e.getMessage());
              return e.getClass().getSimpleName()
                      + (m.contains("read-only") ? " (read-only)" : m.contains("cancel") ? " (dibatalkan)" : "");
          }
      }
  }
  EOF
  pm -qc "DELETE FROM audit_log" -c "UPDATE orders SET status = 'PENDING' WHERE id = 1"
  nyala
  for k in sukses gagal entity sql lambat tidur-dulu tidur-akhir; do echo "$k: $(curl -s localhost:$APP_PORT/latihan/efek/$k)"; done
  grep '^>>' app.log
  pm -tAc "SELECT status FROM orders WHERE id = 1" -c "SELECT count(*) FROM audit_log WHERE aksi = 'K6'"
  sed -i.bak 's/@TransactionalEventListener void/@TransactionalEventListener @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW) void/' $L/EfekController.java
  nyala; curl -s localhost:$APP_PORT/latihan/efek/sukses; echo
  pm -tAc "SELECT count(*) FROM audit_log WHERE aksi = 'K6'"
  mati; rm -r $L
  ```
- **Hasil diharapkan:** `sukses: tanpa exception`, `gagal: IllegalStateException`,
  `entity: tanpa exception`, `sql` gagal `(read-only)`, `lambat` gagal `(dibatalkan)`,
  `tidur-dulu: TransactionTimedOutException`, tetapi `tidur-akhir: tanpa exception` (tidak ada
  akses database sesudah waktunya lewat). Baris `>>`: `sukses` memunculkan LANGSUNG dan SESUDAH
  COMMIT, `gagal` hanya LANGSUNG. Status order tetap `PENDING`. Hitungan `K6` pertama `0`
  (tulisan di listener hilang diam-diam), sesudah `REQUIRES_NEW` menjadi `1`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan hitungan `0` tadi.
