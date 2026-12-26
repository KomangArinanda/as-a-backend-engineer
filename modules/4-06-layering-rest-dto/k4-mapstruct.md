# K4. MapStruct: pemetaan yang dibangkitkan saat kompilasi [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Kamu menulis **interface**, MapStruct menulis implementasinya saat kompilasi. Isinya
  Java biasa (getter dan constructor), tanpa reflection saat jalan.
- **Mekanisme:** `mapstruct-processor` adalah annotation processor (2-02 K7): jalan di dalam
  `javac`, membaca `@Mapper`, menulis `...Impl.java` di `target/generated-sources/annotations`.
  `componentModel = "spring"` memberi `@Component`, jadi bisa disuntik. `@Mapping(target, source)`
  untuk nama yang beda (`customer.fullName → customerName`). `unmappedTargetPolicy = ERROR`
  membuat field DTO yang tidak terisi menggagalkan build. Lombok juga annotation processor:
  processor MapStruct harus terdaftar **sesudah** Lombok, kalau tidak getter belum ada saat
  MapStruct melihat class.
- **Dua batas pengaman:** bawaan `unmappedTargetPolicy` hanya WARNING, build tetap sukses dan field
  berisi `null`. `ERROR` hanya memeriksa field tujuan yang tidak punya sumber. Tipe yang berbeda
  tetapi punya konversi bawaan disalin otomatis, termasuk yang membuang presisi
  (`BigDecimal` ke `long`).
- **Analogi:** Juru ketik yang menyalin formulir berdasarkan templatemu, sebelum kantor buka.
  Analogi ini berhenti di satu titik: ia hanya bisa mencocokkan nama dan tipe, bukan menebak
  maksud.
- **Contoh konkret:** Hands-on: mapper kecil untuk `Customer`.
- **Salah kaprah umum:** (1) "Dependency `mapstruct` saja cukup." Tanpa processor tidak ada
  implementasi. (2) "Urutan processor tidak penting." (3) "Mapper boleh memutuskan status dan
  total." Itu aturan bisnis, tempatnya di service atau entity.
- **Pendalaman:** Pemetaan manual (`new OrderResponse(o.getId(), ...)`) sah dan paling jelas untuk
  satu-dua DTO. Bedanya: field baru yang lupa dipetakan lewat constructor `record` juga gagal
  kompilasi, tetapi manual lebih panjang. [B] `@AfterMapping`, `uses`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu butuh satu perubahan pemetaan dan langsung menyunting
  `PelangganMapperImpl.java` di `target/`. Di laptopnya jalan. Apa yang terjadi pada build
  berikutnya, dan di mana perubahan itu seharusnya ditulis?
- **Pertanyaan varian:** `totalAmount` di DTO diubah menjadi `long`. Build hijau walau policy `ERROR`, lalu pengguna
  melapor angka di belakang koma hilang. Kenapa build tidak menolong?
- **Kriteria tuntas:** Berkas itu dibangkitkan ulang dari interface, suntingan hilang dan server build tidak pernah
  memilikinya; tulis di interface mapper (`@Mapping` atau method di sana). Varian: `ERROR` hanya soal
  field tujuan tanpa sumber; di sini sumbernya ada dan tipe dikonversi otomatis. Samakan tipenya dan
  periksa `Impl`.
- **Jawaban keliru yang lazim:** "Commit saja berkas di `target/`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Processor dipasang sebelum Lombok: build lolos atau gagal?
  Field `telepon` di DTO tanpa sumber: apa yang terjadi?
- **Perintah:**
  ```
  L=src/main/java/lab/idp/toko/latihan; mkdir -p $L
  sh $A/pom.sh mapstruct
  sh $A/pom.sh processor sesudah
  cat > $L/PelangganMapper.java <<'EOF'
  package lab.idp.toko.latihan;

  import lab.idp.toko.entity.Customer;
  import org.mapstruct.*;

  @Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
  public interface PelangganMapper {

      record PelangganResponse(Long id, String nama, String email) {}

      @Mapping(target = "nama", source = "fullName")
      PelangganResponse toResponse(Customer customer);
  }
  EOF
  build() { ./mvnw -q -DskipTests clean compile 2>&1 | grep -m1 -oE '(No property|Unmapped).*' ; }
  build; sed -n '/class /,$p' target/generated-sources/annotations/lab/idp/toko/latihan/PelangganMapperImpl.java
  sh $A/pom.sh processor sebelum; build
  sh $A/pom.sh processor sesudah
  cp $L/PelangganMapper.java mapper.asli
  sed 's/String email) {}/String email, String telepon) {}/' mapper.asli > $L/PelangganMapper.java; build
  rm -r $L mapper.asli
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
  ```
- **Hasil diharapkan:** Build pertama diam; `PelangganMapperImpl` berisi `customer.getFullName()`
  dan `new PelangganMapper.PelangganResponse( id, nama, email )`, tanpa reflection. Sebelum
  Lombok: `No property named "fullName" exists in source parameter(s). Type "Customer" has no
  properties.` Field tambahan: `Unmapped target property: "telepon".` Akhirnya `pom.xml`
  menyimpan processor **sesudah** Lombok, dipakai di lab.
- **Gerbang 2:** Kalau mentee hanya bilang "urutan salah": minta ia menjelaskan siapa yang
  membuat getter dan kapan.
