# K3. Propagation: `REQUIRED`, `REQUIRES_NEW`, `NESTED` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Propagation menjawab: "method ini dipanggil saat sudah ada transaksi, lalu
  bagaimana?" `REQUIRED` (bawaan) **ikut**. `REQUIRES_NEW` **menunda** yang lama dan membuka
  transaksi baru di **koneksi lain**. `NESTED` membuat **savepoint** di koneksi yang sama.
- **Mekanisme:** `REQUIRES_NEW` commit sendiri, jadi cocok untuk audit yang harus selamat walau
  proses utama rollback. Harganya: selama transaksi dalam jalan, satu request memegang **dua
  koneksi**. Kalau pool habis oleh transaksi luar yang sama-sama menunggu koneksi kedua, semua
  macet sampai batas tunggu pool. Transaksi dalam juga tidak melihat data luar yang belum commit
  (3-07), jadi FK ke baris itu gagal atau menunggu. `NESTED` dengan JPA di versi referensi
  **tidak jalan**: ditolak bawaan, dan walau diizinkan, dialect JPA-nya tidak mendukung savepoint.
- **Analogi:** `REQUIRED` menumpang di nota yang sama. `REQUIRES_NEW` membuka nota kedua di meja
  kasir lain. Analogi ini berhenti di satu titik: kasir itu terbatas (pool), dan nota pertama
  tetap menduduki mejanya.
- **Contoh konkret:** Hands-on: nomor proses koneksi (`pg_backend_pid`) luar dan dalam.
- **Salah kaprah umum:** (1) "`REQUIRES_NEW` itu gratis." Ia memakai koneksi tambahan.
  (2) "Audit dengan `REQUIRED` tetap tersimpan saat rollback." Ikut hilang. (3) "Pool kurang,
  naikkan saja." Batas macetnya cuma bergeser (Break-it 2).
- **Pendalaman:** [S] `SUPPORTS`, `MANDATORY`, `NOT_SUPPORTED`, `NEVER`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `tutupKasir()` yang transaksional memanggil `cetakNota()` (`REQUIRES_NEW`, bean lain) tiga
  kali dalam loop, lalu `tutupKasir()` gagal. Berapa koneksi dipegang satu request pada puncaknya,
  dan nota mana yang tersisa?
- **Pertanyaan varian:** Transaksi luar sudah `UPDATE` satu baris (belum commit), lalu memanggil method
  `REQUIRES_NEW` yang `UPDATE` baris yang sama. Apa yang terjadi?
- **Kriteria tuntas:** Puncaknya dua koneksi (tiap transaksi dalam mengembalikan koneksinya sebelum
  iterasi berikutnya); ketiga nota tersimpan, tulisan luar hilang. Varian: transaksi dalam
  menunggu kunci baris milik transaksi luar, sedangkan luar menunggu method dalam kembali. Macet
  sampai ada timeout; deteksi deadlock database tidak menolong karena yang luar menunggu di Java,
  bukan di database.
- **Jawaban keliru yang lazim:** "Empat koneksi." / "Satu request, jadi boleh mengubah barisnya sendiri."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Luar menulis baris, memanggil dalam, lalu luar gagal. Baris
  mana yang tersisa untuk tiap mode? Lalu dengan pool berisi **satu** koneksi?
- **Perintah:**
  ```
  cd ~/labs/spring/4-08 && L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/PropService.java <<'EOF'
  package lab.idp.toko.latihan;

  import lab.idp.toko.entity.AuditLog;
  import lab.idp.toko.repository.AuditLogRepository;
  import org.springframework.jdbc.core.simple.JdbcClient;
  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Propagation;
  import org.springframework.transaction.annotation.Transactional;

  @Service
  class AnakService {
      private final AuditLogRepository logs;
      private final JdbcClient jdbc;
      AnakService(AuditLogRepository logs, JdbcClient jdbc) { this.logs = logs; this.jdbc = jdbc; }

      private int tulis(String mode) {
          logs.save(new AuditLog("K3", mode + " dalam"));
          return jdbc.sql("SELECT pg_backend_pid()").query(Integer.class).single();
      }
      @Transactional public int ikut() { return tulis("required"); }
      @Transactional(propagation = Propagation.REQUIRES_NEW) public int baru() { return tulis("requires_new"); }
      @Transactional(propagation = Propagation.NESTED) public int sarang() { return tulis("nested"); }
  }

  @Service
  public class PropService {
      private final AuditLogRepository logs;
      private final JdbcClient jdbc;
      private final AnakService anak;
      PropService(AuditLogRepository logs, JdbcClient jdbc, AnakService anak) {
          this.logs = logs; this.jdbc = jdbc; this.anak = anak;
      }

      @Transactional
      public void jalankan(String mode, StringBuilder catatan) {
          logs.save(new AuditLog("K3", mode + " luar"));
          catatan.append("pid luar=").append(jdbc.sql("SELECT pg_backend_pid()").query(Integer.class).single());
          int dalam = switch (mode) {
              case "required" -> anak.ikut();
              case "requires_new" -> anak.baru();
              default -> anak.sarang();
          };
          catatan.append(" dalam=").append(dalam);
          throw new IllegalStateException("luar gagal");
      }
  }
  EOF
  cat > $L/PropController.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.web.bind.annotation.*;

  @RestController
  class PropController {
      private final PropService s;
      PropController(PropService s) { this.s = s; }

      @GetMapping("/latihan/prop/{mode}")
      String jalankan(@PathVariable String mode) {
          StringBuilder c = new StringBuilder();
          try { s.jalankan(mode, c); } catch (Exception e) {
              c.append(" | ").append(e.getClass().getSimpleName()).append(": ").append(e.getMessage());
          }
          return c.toString();
      }
  }
  EOF
  cek() { for m in required requires_new nested; do echo "$m: $(curl -s -m 20 localhost:$APP_PORT/latihan/prop/$m)" | cut -c1-150; done; }
  pm -qc "DELETE FROM audit_log"
  nyala; cek; pm -tAc "SELECT detail FROM audit_log WHERE aksi = 'K3'"; mati
  nyala --spring.flyway.enabled=false --spring.datasource.hikari.maximum-pool-size=1 --spring.datasource.hikari.connection-timeout=2000
  cek; mati
  nyala --spring.datasource.hikari.maximum-pool-size=2; cek; mati
  rm -r $L
  ```
- **Hasil diharapkan:** Pool bawaan: `required` pid sama; `requires_new` pid **berbeda**; keduanya
  berakhir `IllegalStateException`. `nested` berakhir `NestedTransactionNotSupportedException`.
  Tabel hanya berisi `requires_new dalam`. Pool satu (Flyway dimatikan di sini, karena ia sendiri butuh dua koneksi): `required` tetap normal, `requires_new`
  berakhir `CannotCreateTransactionException` setelah kurang lebih dua detik. Pool dua: normal
  lagi.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan arti pid yang berbeda.
