# K5. Locking lewat JPA: `@Version` dan `@Lock` [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `@Transactional` **tidak** mencegah oversell. Itu kerja locking (3-07 K2, K3).
  `@Version` adalah optimistic: tulis ditolak kalau versi sudah berubah. `@Lock(PESSIMISTIC_WRITE)`
  adalah pessimistic: baris dikunci sejak dibaca, yang lain antre.
- **Mekanisme:** Dengan `@Version`, Hibernate menambah `version` di `WHERE` saat `UPDATE` dan
  menaikkannya. Nol baris berubah berarti kalah: Spring melempar
  `ObjectOptimisticLockingFailureException`. Percobaan ulang harus di **luar** transaksi itu
  (bean lain, atau klien), dengan batas jumlah. `PESSIMISTIC_WRITE` menjadi `SELECT ... FOR ...`
  yang mengunci baris sampai commit, jadi ambil kuncinya **di dalam** transaksi yang pendek.
- **Analogi:** Optimistic: dua orang mengedit dokumen, yang terakhir menyimpan diberi tahu
  dokumennya sudah berubah. Pessimistic: kamar ganti dikunci selama dipakai. Analogi ini berhenti
  di satu titik: antrean di database memegang koneksi pool selama menunggu.
- **Contoh konkret:** Hands-on: lima pembeli, satu tiket VIP.
- **Salah kaprah umum:** (1) "Sudah `@Transactional`, tidak mungkin oversell." (2) "Retry di
  dalam method yang sama." Transaksinya sudah gagal. (3) "Selalu pakai pessimistic supaya aman."
  Antrean panjang menghabiskan pool.
- **Pendalaman:** [S] atomic `UPDATE ... WHERE sisa >= ?` (3-07 K3) sering paling sederhana;
  `aset` lab ini memakainya untuk stok. [S] lock timeout.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Flash sale, ratusan pembeli berebut satu baris stok. Kamu pilih optimistic,
  pessimistic, atau atomic `UPDATE`, dan kenapa?
- **Pertanyaan varian:** Halaman edit profil, bentrok sangat jarang. Pilihanmu?
- **Kriteria tuntas:** Baris panas: atomic `UPDATE` (atau pessimistic bertransaksi pendek);
  optimistic membuat mayoritas gagal lalu retry menumpuk. Varian: `@Version`, cukup dan tidak
  menahan kunci; konflik dibalas ke klien (misalnya `409`).
- **Jawaban keliru yang lazim:** "`synchronized` di service." Tidak berlaku antar instance.

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Lima request membeli tiket yang tersisa **satu**,
  bersamaan. Berapa yang berhasil untuk: polos, `@Version`, dan `PESSIMISTIC_WRITE`?
- **Perintah:**
  ```
  cd ~/labs/spring/4-08 && L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  cat > $L/Tiket.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.*;

  @Entity
  @Table(name = "tiket")
  public class Tiket {
      @Id Long id;
      int sisa;
      // VERSI
  }
  EOF
  cat > $L/TiketRepository.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.LockModeType;
  import org.springframework.data.jpa.repository.*;

  interface TiketRepository extends JpaRepository<Tiket, Long> {
      @Lock(LockModeType.PESSIMISTIC_WRITE)
      @Query("select t from Tiket t where t.id = :id")
      Tiket kunci(Long id);
  }
  EOF
  cat > $L/TiketController.java <<'EOF'
  package lab.idp.toko.latihan;

  import org.springframework.jdbc.core.simple.JdbcClient;
  import org.springframework.stereotype.Service;
  import org.springframework.transaction.annotation.Transactional;
  import org.springframework.web.bind.annotation.*;

  @Service
  class TiketService {
      private final TiketRepository repo;
      private final JdbcClient jdbc;
      TiketService(TiketRepository repo, JdbcClient jdbc) { this.repo = repo; this.jdbc = jdbc; }

      @Transactional
      public String beli(String cara) throws InterruptedException {
          Tiket t = cara.equals("kunci") ? repo.kunci(1L) : repo.findById(1L).orElseThrow();
          if (t.sisa < 1) return "habis";
          Thread.sleep(500); // memperlebar jendela balapan (3-07)
          t.sisa = t.sisa - 1;
          jdbc.sql("INSERT INTO tiket_order (tiket_id, pembeli) VALUES (1, ?)").param(cara).update();
          return "dapat";
      }
  }

  @RestController
  class TiketController {
      private final TiketService s;
      TiketController(TiketService s) { this.s = s; }

      @GetMapping("/latihan/beli/{cara}")
      String beli(@PathVariable String cara) {
          try { return s.beli(cara); } catch (Exception e) { return e.getClass().getSimpleName(); }
      }
  }
  EOF
  lomba() {
    pm -qc "DELETE FROM tiket_order" -c "UPDATE tiket SET sisa = 1"
    seq 5 | xargs -P 5 -I{} sh -c "echo \$(curl -s localhost:$APP_PORT/latihan/beli/$1)" | sort | uniq -c
    pm -tAc "SELECT 'terjual=' || count(*) FROM tiket_order"
  }
  nyala; echo "== polos"; lomba polos; echo "== kunci"
  lomba kunci; mati
  sed -i.bak 's|// VERSI|@Version int version;|' $L/Tiket.java
  nyala --logging.level.org.hibernate.SQL=DEBUG; echo "== version"; lomba polos
  grep -m1 -o 'update tiket .*' app.log; lomba kunci >/dev/null; grep -m1 -o 'select .*for .*update.*' app.log
  mati; rm -r $L
  ```
- **Hasil diharapkan:** `polos`: lima `dapat`, `terjual=5` (oversell, padahal semuanya
  `@Transactional`). `kunci`: satu `dapat`, empat `habis`, `terjual=1`. Sesudah `@Version`:
  satu `dapat`, empat `ObjectOptimisticLockingFailureException` (sebagian bisa `habis` kalau
  requestnya telat), `terjual=1`. SQL memuat `where id=? and version=?` dan `for no key update`.
- **Gerbang 2:** Kalau mentee hanya menyalin: minta ia menjelaskan kenapa `polos` menjual lima.
