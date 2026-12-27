# K6. Cache level-2: konsep, data basi, dan demo ringan [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Cache level-2 (L2) menyimpan entity **lintas persistence context**, jadi dua
  transaksi berbeda bisa berbagi hasil `find` tanpa SQL kedua. Ia opsional dan **mati**
  secara bawaan. Ia butuh provider cache (di sini Ehcache lewat standar JCache),
  anotasi di entity yang boleh disimpan, dan kebijakan konkurensi. Harganya **data basi**:
  cache berada di memori satu aplikasi (satu JVM). Perubahan yang tidak lewat Hibernate di
  aplikasi itu (SQL manual, skrip, aplikasi lain, instance kedua) tidak membatalkannya.
- **Mekanisme:** `@Cacheable` menandai entity yang boleh masuk L2. `find` mencari di L1,
  lalu L2, baru database. Entity yang diubah lewat Hibernate di instance yang sama
  diperbarui di cache itu otomatis. Dua instance aplikasi punya dua
  cache terpisah, jadi instance B tidak tahu instance A mengubah data. L2 menyimpan nilai
  kolom dalam bentuk terurai, bukan objek Java. Aturan pakai:
  hanya data **sering dibaca, jarang berubah** (negara, kategori, konfigurasi), dengan
  masa hidup cache (TTL) pendek bila basi tidak boleh lama. Entity transaksional seperti
  saldo dan stok jangan masuk L2. Redis tidak dipakai di sini. Redis sering muncul di tutorial lama
  sebagai "provider L2", tetapi itu cache terdistribusi terpisah yang butuh integrasi
  tersendiri. Modul ini hanya memakai Ehcache dalam memori.
- **Analogi:** Buku catatan harga di tiap cabang toko. Cepat, tanpa menelepon pusat.
  Kalau pusat mengubah harga dan satu cabang tidak diberi tahu, cabang itu menagih
  harga lama. Analogi ini berhenti di satu titik: Hibernate memberi tahu cache-nya sendiri
  saat ia yang menulis, hanya cabang lain dan penulis di luar Hibernate yang tertinggal.
- **Contoh konkret:** Hands-on: salinan project dengan L2 menyala. Dua transaksi, satu SQL.
  Lalu "pihak lain" (JDBC langsung) mengubah nama, dan Hibernate masih menjawab nama lama.
- **Salah kaprah umum:** (1) "L2 selalu mempercepat." Ia menambah memori dan risiko basi,
  dan hanya berguna untuk data yang memang berulang dibaca. (2) "L2 sama dengan L1."
  L1 per transaksi dan selalu ada, L2 lintas transaksi dan opsional. (3) "Cache
  otomatis konsisten di banyak instance." Tidak tanpa mekanisme invalidasi
  terdistribusi.
- **Pendalaman:** [S] `@Cache(usage = ...)` Hibernate, TTL di konfigurasi Ehcache.
  [B] query cache, cache terdistribusi, `@Cacheable` dan `ENABLE_SELECTIVE`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu: "`Order` aman di L2. Instance cuma satu dan semua perubahan status lewat
  Hibernate." `status` dipakai memutuskan boleh bayar. Dua hal akan terjadi: tim ops sesekali
  membetulkan status lewat `psql`, dan rilis bergulir menjalankan instance lama dan baru bersamaan
  beberapa menit. Apa yang bisa terjadi di tiap kejadian, dan apa saranmu?
- **Pertanyaan varian:** Dengan L2 menyala, dua transaksi memanggil `find(Customer.class, 1L)`
  dan yang kedua tanpa SQL. Apakah kedua objeknya `==`?
- **Kriteria tuntas:** `psql`: entri lama tidak dibatalkan, order disajikan dengan status lama sampai TTL
  atau restart. Rilis bergulir: sesaat ada dua cache, tulisan lewat satu instance tidak membatalkan
  cache yang lain, sehingga order bisa dibayar dua kali. Saran: jangan cache entity dasar keputusan
  uang; baca dari database (kunci atau `@Version`). TTL pendek hanya mengecilkan jendelanya.
Varian: tidak (`false`): tiap persistence context membuat
  objeknya sendiri dari data di L2.
- **Jawaban keliru yang lazim:** "Satu instance berarti selalu konsisten." "TTL sudah membuatnya aman." "Tanpa SQL berarti objeknya sama."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Berapa SQL untuk dua `find` di dua transaksi (di K2 hasilnya
  dua)? Sesudah JDBC mengubah nama di database, nama apa yang dikembalikan `find` ketiga?
- **Perintah:** Kerjakan di **salinan** supaya project utama tidak berubah.
  ```
  cp -R ~/labs/spring/4-03 ~/labs/spring/4-03-l2 && cd ~/labs/spring/4-03-l2
  rm -rf target cp.txt
  sed -i.bak 's#</dependencies>#<dependency><groupId>org.hibernate.orm</groupId><artifactId>hibernate-jcache</artifactId></dependency><dependency><groupId>org.ehcache</groupId><artifactId>ehcache</artifactId><classifier>jakarta</classifier></dependency></dependencies>#' pom.xml
  sed -i.bak 's/^@Entity$/@Entity\n@jakarta.persistence.Cacheable/' src/main/java/lab/idp/toko/Customer.java
  rm pom.xml.bak src/main/java/lab/idp/toko/Customer.java.bak
  cat >> src/main/resources/application.properties <<'EOF'

  spring.jpa.properties.hibernate.cache.use_second_level_cache=true
  spring.jpa.properties.hibernate.cache.region.factory_class=jcache
  spring.jpa.properties.hibernate.javax.cache.provider=org.ehcache.jsr107.EhcacheCachingProvider
  spring.jpa.properties.hibernate.javax.cache.missing_cache_strategy=create
  EOF
  ```
  ```
  cat > src/main/java/lab/idp/toko/latihan/K6.java <<'EOF'
  package lab.idp.toko.latihan;

  import jakarta.persistence.EntityManager;
  import lab.idp.toko.Customer;
  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.jdbc.core.JdbcTemplate;
  import org.springframework.stereotype.Component;
  import org.springframework.transaction.support.TransactionTemplate;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k6")
  class K6 implements ApplicationRunner {

      private final EntityManager em;
      private final TransactionTemplate tx;
      private final JdbcTemplate jdbc;
      private final Sql sql;

      K6(EntityManager em, TransactionTemplate tx, JdbcTemplate jdbc, Sql sql) {
          this.em = em;
          this.tx = tx;
          this.jdbc = jdbc;
          this.sql = sql;
      }

      private String nama() {
          return tx.execute(s -> em.find(Customer.class, 1L).getFullName());
      }

      @Override
      public void run(ApplicationArguments args) {
          long awal = sql.hitung();
          nama();
          nama();
          System.out.println(">> dua transaksi, SQL dipakai: " + (sql.hitung() - awal));

          jdbc.update("update customers set full_name = 'Ditulis pihak lain' where id = 1");
          System.out.println(">> di DB sekarang: " + jdbc.queryForObject("select full_name from customers where id = 1", String.class));
          System.out.println(">> kata Hibernate : " + nama());
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
  jalan --latihan=k6
  reseed
  cd ~/labs/spring/4-03
  ```
- **Hasil diharapkan:**
  ```
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  >> dua transaksi, SQL dipakai: 1
  >> di DB sekarang: Ditulis pihak lain
  >> kata Hibernate : Pelanggan 1
  ```
  Dua transaksi, **satu** `select`: transaksi kedua dilayani L2. Database sudah berubah, tetapi
  Hibernate masih menjawab `Pelanggan 1`. Jalankan sekali lagi (tanpa `reseed`): JVM baru berarti
  cache kosong, jadi jawabannya sudah nama baru. Cache hanya hidup selama aplikasi.
  Salinan `4-03-l2` boleh kamu hapus. Jangan gabungkan ke project utama.
- **Gerbang 2:** Kalau SQL tetap dua: tanyakan apakah `@Cacheable` terpasang di `Customer` dan
  apakah empat baris properti masuk ke `application.properties` **salinan**.
