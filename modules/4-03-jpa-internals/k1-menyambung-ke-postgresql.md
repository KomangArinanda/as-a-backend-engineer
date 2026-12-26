# K1. Menyambung Spring ke PostgreSQL: starter, datasource, entity, repository, dan log SQL [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Starter data JPA membawa tiga hal: **Hibernate** (implementasi JPA yang memetakan
  kelas ke tabel), **Spring Data JPA** (`JpaRepository`), dan **HikariCP** (pool koneksi). Dari
  properti `spring.datasource.*`, auto-configuration (4-01 K4) membuat `DataSource`. Dari kelas
  berlabel `@Entity`, Hibernate membangun peta kelas ke tabel. `JpaRepository` cukup kamu tulis
  sebagai **interface**: Spring membuat implementasinya saat start (proxy, 2-02 K7). Pengaturan
  `ddl-auto=validate` menyuruh Hibernate **memeriksa** bahwa skema cocok dengan entity, dan gagal
  start kalau tidak. Ia tidak membuat atau mengubah tabel. Skema kita dibuat skrip SQL (Flyway
  menyusul di 4-05).
- **Mekanisme:** Saat start: `DataSource` dibuat, `EntityManagerFactory` memindai `@Entity` di
  package aplikasi, memvalidasi skema, lalu repository dibuat. Entity minimal: `@Entity`,
  `@Table(name = ...)`, field `@Id`, dan konstruktor tanpa argumen (`protected` cukup, dipakai
  Hibernate lewat reflection). Nama kolom diturunkan otomatis dari nama field dengan huruf kecil
  dan garis bawah (`fullName` menjadi `full_name`). `@GeneratedValue(strategy = IDENTITY)` cocok
  dengan `BIGSERIAL`: database yang mengisi id. Tanpa strategi, Hibernate memakai **sequence**
  `<tabel>_seq`, yang tidak ada di skema kita (percobaan C). Rahasia datang dari variabel
  lingkungan lewat `${...}`, bukan ditulis di berkas yang di-commit. Logger `org.hibernate.SQL`
  (`DEBUG`) mencetak pernyataan SQL, `org.hibernate.orm.jdbc.bind` (`TRACE`) mencetak nilai
  parameternya, dan `generate_statistics` membuat Hibernate menghitung pernyataan yang disiapkan
  (dipakai K2 dst.). Nilai `ddl-auto` lain: `none` tidak memeriksa apa pun, `create` membuang lalu
  membuat ulang tabel entity. `update` juga mengubah tipe kolom (`full_name` menjadi
  `varchar(255)`, `unit_price` menjadi `numeric(38,2)`), dan DDL yang ditolak database hanya
  dicatat sebagai error: aplikasi tetap start.
- **Analogi:** Penerjemah di rapat. Kamu bicara dengan objek Java, database mengerti SQL,
  Hibernate menerjemahkan di tengah, dan log SQL itu transkripnya. Analogi ini berhenti di satu
  titik: Hibernate sering **menunda** dan menggabungkan terjemahannya (K2, K3).
- **Contoh konkret:** Hands-on: satu runner dan log SQL-nya, lalu tiga kerusakan sengaja.
- **Salah kaprah umum:** (1) "`ddl-auto=update` praktis dan aman." Ia mengubah skema tanpa riwayat
  dan tanpa review, dan tidak pernah menghapus kolom lama. Di produksi pakai migrasi (4-05). (2)
  "`spring.jpa.show-sql=true` cukup." Ia hanya mencetak SQL tanpa nilai parameter, dan ke
  `System.out`, di luar sistem logging. (3) "Repository itu kelas yang saya tulis." Kamu hanya
  menulis interface, kelasnya buatan Spring. (4) "Variabel lingkungan yang hilang akan ditolak."
  Tidak di sini: `${DB_PORT}` dibiarkan apa adanya dan baru gagal saat koneksi (percobaan D).
  Fail-fast ada di 4-02.
- **Pendalaman:** [S] `@DynamicUpdate` (K3). [B] `hibernate.format_sql`,
  `hibernate.jdbc.batch_size`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim menambah field wajib `phone` (`nullable = false`) ke `Customer`. Start
  gagal: `missing column [phone]`. Rekanmu mengusulkan `ddl-auto=update`. Tabel `customers` sudah
  berisi data. Apa yang kamu perkirakan terjadi, dan urutan langkah yang benar?
- **Pertanyaan varian:** Seseorang menambah kolom `notes` (boleh kosong) lewat SQL, tanpa field di
  entity. Apakah start dengan `validate` gagal? Apa isi `notes` pada customer baru yang disimpan
  aplikasi?
- **Kriteria tuntas:** `update` mencoba `add column phone ... not null`. PostgreSQL menolak karena
  baris lama bernilai null. Hibernate hanya mencatat error lalu tetap start, dan query pertama ke
  `Customer` gagal `column ... phone does not exist`. Yang benar: skrip SQL (nanti migrasi 4-05):
  tambah kolom boleh null (atau dengan default yang masuk akal), isi baris lama, baru `SET NOT
  NULL`, lalu jalankan aplikasi dengan `validate`. Varian: tidak gagal, karena `validate`
  memeriksa dari sisi entity (yang dipetakan harus ada). `INSERT` Hibernate tidak menyebut
  `notes`, jadi isinya null atau default database.
- **Jawaban keliru yang lazim:** "`update` berhasil dan baris lama diisi otomatis." "`validate`
  gagal kalau tabel punya kolom lebih."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Untuk `findById(1)`, berapa pernyataan SQL dan
  parameter apa yang dicetak? Apa yang terjadi kalau field `fullName` diganti nama
  jadi `namaLengkap`? Dan kalau `DB_PORT` tidak terisi?
- **Perintah:** (di `~/labs/spring/4-03`, setelah Persiapan di `index.md`)
  ```
  mkdir -p src/main/java/lab/idp/toko/latihan
  ```
  ```
  cat > src/main/resources/application.properties <<'EOF'
  spring.application.name=toko
  spring.main.banner-mode=off
  spring.main.web-application-type=none

  spring.datasource.url=jdbc:postgresql://localhost:${DB_PORT}/idpspring
  spring.datasource.username=${DB_USER:idp}
  spring.datasource.password=${DB_PASSWORD}

  spring.jpa.hibernate.ddl-auto=validate
  spring.jpa.properties.hibernate.generate_statistics=true
  logging.level.root=WARN
  logging.level.org.hibernate.SQL=DEBUG
  logging.level.org.hibernate.orm.jdbc.bind=TRACE
  logging.pattern.console=%msg%n
  EOF
  ```
  ```
  cat > src/main/java/lab/idp/toko/Customer.java <<'EOF'
  package lab.idp.toko;
  import jakarta.persistence.Column;
  import jakarta.persistence.Entity;
  import jakarta.persistence.GeneratedValue;
  import jakarta.persistence.GenerationType;
  import jakarta.persistence.Id;
  import jakarta.persistence.Table;

  @Entity
  @Table(name = "customers")
  public class Customer {

      @Id
      @GeneratedValue(strategy = GenerationType.IDENTITY)
      private Long id;
      @Column(nullable = false, unique = true)
      private String email;
      @Column(nullable = false)
      private String fullName;

      protected Customer() {}
      public Customer(String email, String fullName) {
          this.email = email;
          this.fullName = fullName;
      }

      public Long getId() { return id; }
      public String getEmail() { return email; }
      public String getFullName() { return fullName; }
      public void setFullName(String fullName) { this.fullName = fullName; }
  }
  EOF
  ```
  ```
  cat > src/main/java/lab/idp/toko/CustomerRepository.java <<'EOF'
  package lab.idp.toko;
  import java.util.Optional;
  import org.springframework.data.jpa.repository.JpaRepository;

  public interface CustomerRepository extends JpaRepository<Customer, Long> {

      Optional<Customer> findByEmail(String email);
  }
  EOF
  ```
  ```
  cat > src/main/java/lab/idp/toko/latihan/K1.java <<'EOF'
  package lab.idp.toko.latihan;
  import lab.idp.toko.Customer;
  import lab.idp.toko.CustomerRepository;
  import org.springframework.boot.ApplicationArguments;
  import org.springframework.boot.ApplicationRunner;
  import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
  import org.springframework.stereotype.Component;

  @Component
  @ConditionalOnProperty(name = "latihan", havingValue = "k1")
  class K1 implements ApplicationRunner {

      private final CustomerRepository repo;

      K1(CustomerRepository repo) { this.repo = repo; }

      @Override
      public void run(ApplicationArguments args) {
          System.out.println(">> jumlah customer: " + repo.count());
          Customer c = repo.findById(1L).orElseThrow();
          System.out.println(">> id 1: " + c.getEmail() + " / " + c.getFullName());
          System.out.println(">> by email: " + repo.findByEmail("pelanggan3@mail.test").orElseThrow().getFullName());
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  lari --latihan=k1 | grep -E '^(>>|select|binding)' | cut -c1-110
  ```
- **Hasil diharapkan:**
  ```
  select count(*) from customers c1_0
  >> jumlah customer: 10
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.id=?
  binding parameter (1:BIGINT) <- [1]
  >> id 1: pelanggan1@mail.test / Pelanggan 1
  select c1_0.id,c1_0.email,c1_0.full_name from customers c1_0 where c1_0.email=?
  binding parameter (1:VARCHAR) <- [pelanggan3@mail.test]
  >> by email: Pelanggan 3
  ```
  Satu `findById` menjadi satu `select ... where c1_0.id=?`, dan nilainya (`1`) muncul di
  baris `binding`. `c1_0` alias tabel buatan Hibernate. Aplikasi berhenti sendiri (tanpa server).
  **Percobaan kerusakan** (jalankan satu per satu, pulihkan tiap kali). Pulihkan dengan `cp`,
  bukan `mv`: `mv` membawa waktu ubah lama, sehingga Maven melewatkan kompilasi ulang.
  ```
  # A. skema tidak cocok
  sed -i.bak 's/fullName/namaLengkap/g' src/main/java/lab/idp/toko/Customer.java
  ./mvnw -q -DskipTests compile
  lari --latihan=k1 | grep -o 'Schema validation: missing column .*' | sed -n 1p | cut -c1-70
  cp src/main/java/lab/idp/toko/Customer.java.bak src/main/java/lab/idp/toko/Customer.java && rm src/main/java/lab/idp/toko/Customer.java.bak
  # C. id tanpa strategi
  sed -i.bak 's/@GeneratedValue(strategy = GenerationType.IDENTITY)/@GeneratedValue/' src/main/java/lab/idp/toko/Customer.java
  ./mvnw -q -DskipTests compile
  lari --latihan=k1 | grep -o 'Schema validation: missing sequence .*' | sed -n 1p | cut -c1-70
  cp src/main/java/lab/idp/toko/Customer.java.bak src/main/java/lab/idp/toko/Customer.java && rm src/main/java/lab/idp/toko/Customer.java.bak
  ./mvnw -q -DskipTests compile
  # D. variabel lingkungan hilang
  (unset DB_PORT; lari --latihan=k1 > d.log; head -1 d.log; rm d.log)
  ```
  ```
  Schema validation: missing column [nama_lengkap] in table [customers]
  Schema validation: missing sequence [customers_seq]
  JDBC URL invalid port number: ${DB_PORT}
  ```
- **Gerbang 2:** Kalau mentee heran kenapa tidak ada `CREATE TABLE`: tabel dibuat
  `skema.sql`, Hibernate hanya membaca. Kalau percobaan D tidak mencetak pesan itu,
  tanyakan apakah `DB_PORT` memang sudah dihapus (`echo "$DB_PORT"`).
