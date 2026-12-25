# K6. Lombok: kode yang ditulis compiler, bukan reflection [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Constructor injection (K1) berarti menulis konstruktor, parameter, dan
  `this.x = x` untuk tiap dependensi. Di kelas berdependensi lima, itu belasan baris
  yang sama. **Lombok** adalah library yang menuliskannya untukmu **saat kompilasi**.
  Tiga anotasi yang paling sering kamu temui di proyek tim: `@RequiredArgsConstructor`
  (membuat konstruktor untuk semua field `final`, jadi constructor injection tanpa
  boilerplate), `@Slf4j` (membuat `private static final Logger log`), dan
  `@Getter`/`@Setter` (membuat getter dan setter).
- **Mekanisme:** Lombok adalah **annotation processor**: plugin untuk `javac`
  yang ikut berjalan saat kompilasi dan **menambahkan** kode ke hasil kompilasi. Di
  berkas `.java`-mu tidak ada konstruktornya, tetapi di berkas `.class` ada.
  Kamu bisa membuktikannya dengan `javap`. Ini **kebalikan** dari K7 di 2-02: di sana
  anotasi `RUNTIME` dibaca lewat reflection **saat jalan**. Anotasi Lombok
  berumur pendek (`SOURCE`): sudah hilang di berkas `.class`, tidak ada yang bisa
  membacanya saat jalan, dan tidak ada biaya saat jalan. Standar tim memakai Lombok
  karena kelas jadi pendek, dan `final` plus konstruktor tidak pernah terlupa. Jebakannya:
  (1) stack trace dan breakpoint menunjuk baris anotasi untuk kode yang tidak kamu lihat.
  (2) `@Data` di entity JPA membangkitkan `equals`, `hashCode`, dan `toString`
  atas semua field, yang bisa menarik relasi malas (lazy) atau berputar tanpa henti
  (dibahas di 4-03 dan 4-04). (3) `@Qualifier` di field tidak otomatis ikut ke
  konstruktor buatan Lombok, perlu pengaturan `lombok.config` (TODO(verify)).
  (4) Tanpa plugin di IDE, editor menandai method yang "tidak ada".
- **Analogi:** Mesin ketik dengan fitur singkatan: kamu mengetik `ttd`, dan di kertas
  tercetak "tanda tangan di bawah ini". Yang dibaca pembaca (JVM) adalah kertasnya,
  bukan singkatannya. Analogi ini berhenti di satu titik: singkatan Lombok tidak bisa
  kamu lihat di editor, hanya di hasil kompilasi.
- **Contoh konkret:** `@RequiredArgsConstructor` di `LayananNotifikasi` menggantikan
  konstruktor yang kamu tulis di K1 sampai K5. Spring tetap memanggil konstruktor itu
  persis seperti sebelumnya.
- **Salah kaprah umum:** (1) "Lombok bekerja lewat reflection saat jalan." Ia kode
  yang ditulis compiler. (2) "`@RequiredArgsConstructor` itu fitur Spring." Ia fitur
  Lombok. Spring hanya melihat konstruktor biasa. (3) "`@Data` aman dipakai di mana
  saja." Tidak untuk entity.
- **Pendalaman:** [S] `@Builder` (cukup untuk DTO sederhana, bandingkan dengan Builder
  tulisan tangan di 2-05 K3). [B] `delombok` untuk melihat kode hasilnya.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Rekanmu bilang, "Lombok memperlambat aplikasi karena memakai reflection
  saat jalan." Jawab dengan fakta. Sebutkan satu perintah yang membuktikan di mana kode
  hasil Lombok berada.
- **Pertanyaan varian:** Sebuah `@Service` memakai `@RequiredArgsConstructor`, tetapi
  satu field-nya lupa diberi `final`. Apa yang terjadi saat start, dan kenapa itu mengejutkan?
- **Kriteria tuntas:** Lombok bekerja saat kompilasi (annotation processor), tanpa biaya
  saat jalan, dan tidak membaca apa pun lewat reflection. Bukti: `javap -p` pada kelas hasil
  kompilasi menampilkan konstruktor dan getter yang tidak ada di sumber. Varian: field tanpa
  `final` tidak ikut konstruktor (kecuali `@NonNull`), jadi tetap `null` dan baru ketahuan
  sebagai NPE saat dipakai, bukan sebagai error startup.
- **Jawaban keliru yang lazim:** "Lombok membuat kode lebih lambat." "Lombok sama dengan
  `@Autowired`."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Method apa saja yang akan dicetak `javap -p` untuk
  kelas `K6`, padahal sumbernya hanya punya `main`? Dan apakah nama `Getter` ada di
  dalam berkas `.class`?
- **Perintah:** Tambahkan Lombok ke project lewat pom yang sudah disiapkan (hanya
  menambah satu dependency dan konfigurasi annotation processor). Isi `REPO` dengan
  lokasi folder repo mentoring ini di komputermu.
  ```
  export REPO=<folder repo mentoring ini>
  diff pom.xml $REPO/modules/4-01-spring-core/aset/pom-lombok.xml
  cp $REPO/modules/4-01-spring-core/aset/pom-lombok.xml pom.xml
  mkdir -p src/main/java/lab/idp/latihan/k6
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k6/K6.java <<'EOF'
  package lab.idp.latihan.k6;

  import lombok.Getter;
  import lombok.RequiredArgsConstructor;
  import lombok.Setter;
  import lombok.extern.slf4j.Slf4j;

  @Slf4j
  @RequiredArgsConstructor
  public class K6 {

      private final String nama;
      private final int umur;

      @Getter
      @Setter
      private String catatan;

      public static void main(String[] args) {
          K6 k = new K6("Ayu", 30);
          k.setCatatan("rapi");
          log.info("nama={} umur={} catatan={}", k.nama, k.umur, k.getCatatan());
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
  jl lab.idp.latihan.k6.K6
  javap -p -cp target/classes lab.idp.latihan.k6.K6
  javap -v -cp target/classes lab.idp.latihan.k6.K6 | grep -c Getter
  ```
- **Hasil diharapkan:** `diff` memuat satu dependency `org.projectlombok:lombok` dan satu
  blok `annotationProcessorPaths` di `maven-compiler-plugin`. Program mencetak satu baris
  log yang diakhiri `nama=Ayu umur=30 catatan=rapi` (awal baris berisi waktu). `javap`:
  ```
  Compiled from "K6.java"
  public class lab.idp.latihan.k6.K6 {
    private static final org.slf4j.Logger log;
    private final java.lang.String nama;
    private final int umur;
    private java.lang.String catatan;
    public static void main(java.lang.String[]);
    public lab.idp.latihan.k6.K6(java.lang.String, int);
    public java.lang.String getCatatan();
    public void setCatatan(java.lang.String);
    static {};
  }
  ```
  Konstruktor `K6(String, int)`, `getCatatan`, `setCatatan`, dan field `log` semuanya ada
  di `.class` padahal tidak kamu tulis. Perintah `grep -c Getter` mencetak `0`: anotasinya
  sendiri tidak ikut. Nama `lombok.Generated` muncul di `javap -v`, itu penanda
  kode buatan, bukan `@Getter`.
- **Gerbang 2:** Kalau mentee mengira ada reflection: minta ia mencari kata `Getter` di
  `.class` (hasilnya 0). Lalu hubungkan ke 2-02 K7: anotasi `RUNTIME` terbaca saat jalan,
  anotasi `SOURCE` tidak.
