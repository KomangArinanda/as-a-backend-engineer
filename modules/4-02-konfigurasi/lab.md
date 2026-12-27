# Tugas mandiri

Mentee mengerjakan sendiri. Mentor hanya memberi petunjuk bertahap. Folder kerja:
`~/labs/spring/4-02` (dari Persiapan di `index.md`), package `lab.idp.gerbang`.
`jl` dan `REPO` harus terdefinisi (ketik ulang di terminal baru).
`.env` dari K4 sudah ada dan diabaikan Git. Kelas latihan di `lab.idp.latihan` biarkan saja.

## Hasil akhir
Aplikasi `gerbang` di port `58020` dengan satu endpoint `GET /konfigurasi` yang menampilkan
konfigurasi gateway pembayaran dengan `apiKey` disamarkan. Konfigurasinya diikat ke
`PaymentGatewayProperties` (`baseUrl` wajib dan berformat http atau https, `apiKey` wajib dan
berasal dari variabel lingkungan, `timeoutMs` minimal 1000), dengan profile `staging` dan
`prod`. Aplikasi **gagal start** untuk tiga kesalahan konfigurasi, dan kunci tidak tercetak di
log. Plus `CATATAN.md` (5 sampai 8 baris), satu commit Git, dan tidak ada proses `java`
milikmu tersisa.

## Langkah
1. **Berkas YAML (tulis sendiri).** Ganti isi `src/main/resources/application.yml`,
   `application-staging.yml`, dan `application-prod.yml` dari latihan K1 dan K2.
   - Dasar: `spring.application.name` `gerbang`, dan `app.payment-gateway.timeout-ms` `5000`.
     **Jangan** taruh `base-url` atau `api-key` di berkas dasar. Kenapa? (K2.)
   - `staging`: `base-url` `https://staging-api.payment.id`, `api-key` dari variabel
     lingkungan `PAYMENT_API_KEY`.
   - `prod`: `base-url` `https://api.payment.id`, `api-key` dari `PAYMENT_API_KEY`,
     `timeout-ms` `3000`.
   Tulis placeholder kunci dengan bentuk yang **gagal** kalau variabelnya tidak ada (K3).
2. **`PaymentGatewayProperties`.** `record` di `lab.idp.gerbang` dengan prefix
   `app.payment-gateway` dan field `baseUrl`, `apiKey`, `timeoutMs` (`int`). Pasang
   `@Validated`, `@NotBlank` untuk `baseUrl` dan `apiKey`, `@URL` plus `@Pattern` supaya hanya
   `http` dan `https` yang lolos, dan `@Min(1000)` untuk `timeoutMs`. **Tanpa** `@Configuration`.
3. **Penyamaran.** Tambah method `Map<String, Object> tampilanAman()` (pakai `LinkedHashMap`,
   urutan `baseUrl`, `apiKey`, `timeoutMs`) yang menyamarkan `apiKey`: empat huruf pertama
   lalu `****`, atau hanya `****` kalau panjangnya empat atau kurang. Override `toString()`
   supaya memakai `tampilanAman()` (kunci tidak boleh tercetak lewat `{}` di log).
4. **Pendaftaran.** `GerbangApplication` harus mendaftarkan properti. Ubah dengan satu anotasi
   (K3). Tanpa itu, controller di langkah 6 gagal dengan pesan yang kamu kenal dari 4-01 K5.
5. **Pencatat.** `@Component PencatatGateway` yang menerima `PaymentGatewayProperties` lewat
   konstruktor dan mencatat satu baris `Konfigurasi gateway dimuat: {}` dengan SLF4J
   (`LoggerFactory`, K5), bukan `System.out`.
6. **Controller (diberikan, bukan target belajar).** REST baru diajarkan di 4-06, jadi salin saja:
  ```
  cat > src/main/java/lab/idp/gerbang/KonfigurasiController.java <<'EOF'
  package lab.idp.gerbang;

  import java.util.Map;
  import org.springframework.web.bind.annotation.GetMapping;
  import org.springframework.web.bind.annotation.RestController;

  @RestController
  public class KonfigurasiController {

      private final PaymentGatewayProperties properti;

      public KonfigurasiController(PaymentGatewayProperties properti) {
          this.properti = properti;
      }

      @GetMapping("/konfigurasi")
      public Map<String, Object> konfigurasi() {
          return properti.tampilanAman();
      }
  }
  EOF
  ```
7. **Jalankan dan uji (staging, lalu prod lewat variabel lingkungan).**
   ```
   set -a; . ./.env; set +a
   ./mvnw -q -DskipTests package
   java -jar target/gerbang-*-SNAPSHOT.jar --server.port=58020 --spring.profiles.active=staging > run.log 2>&1 &
   echo $! > run.pid
   for i in $(seq 30); do curl -s -o /dev/null localhost:58020/konfigurasi && break; sleep 1; done
   curl -s localhost:58020/konfigurasi; echo
   kill $(cat run.pid); sleep 3
   grep -o 'Konfigurasi gateway dimuat.*' run.log
   SPRING_PROFILES_ACTIVE=prod java -jar target/gerbang-*-SNAPSHOT.jar --server.port=58020 > prod.log 2>&1 &
   echo $! > run.pid
   for i in $(seq 30); do curl -s -o /dev/null localhost:58020/konfigurasi && break; sleep 1; done
   curl -s localhost:58020/konfigurasi; echo
   kill $(cat run.pid); sleep 3
   ```
   Cocokkan dengan `review.md`. Pastikan kunci lengkap tidak muncul di `run.log` dan `prod.log`.
8. **Buktikan fail-fast (tiga kesalahan).** Jalankan di latar depan (tanpa `&`), baca laporan, catat kode keluar:
   - **A.** Profile `staging` tanpa `PAYMENT_API_KEY`: `(unset PAYMENT_API_KEY; java -jar ... --spring.profiles.active=staging)`
   - **B.** `--spring.profiles.active=staging --app.payment-gateway.base-url=bukan-url`
   - **C.** `--spring.profiles.active=staging --app.payment-gateway.timeout-ms=500`

   Untuk tiap kasus: `java -jar ... > fN.log 2>&1; echo "kode keluar: $?"`, lalu
   `sed -n '/^Description:/,/^Action:/p' fN.log` (N = 1, 2, 3 untuk A, B, C). Semuanya harus kode `1`.
9. **CATATAN.md** (5 sampai 8 baris, kata sendiri): untuk A, B, C satu baris tiap kasus (properti,
   nilai, alasan, dan dari mana nilainya berasal menurut `Origin`), plus satu baris tentang apa
   yang kamu lakukan supaya kunci tidak bocor (env var, `.gitignore`, `toString`), plus satu
   baris jawaban: apa yang terjadi kalau placeholder ditulis tanpa titik dua kosong?
10. **Commit lab.** Break-it butuh titik awal bersih:
    ```
    git add -A 2>/dev/null && git commit -qm "lab 4-02 selesai" && git status --short | wc -l
    ```
    Hasil: `0`. Pastikan `git ls-files | grep -c '^\.env$'` bernilai `0`.
11. **Bersihkan.** Pastikan tidak ada proses `java` milikmu yang hidup dan port `58020` bebas
    (lihat `review.md`).

## Petunjuk khusus modul
- Langkah 1 macet: "Bagaimana `api-key` tetap kosong, bukan teks `${...}`, kalau variabelnya hilang?
  Coba jalankan dan lihat `/konfigurasi`." (K3: `${NAMA:}`.)
- Langkah 2 macet: "Apa yang mencetak `Reason: must be a valid URL`? Dari library mana?" (K3.)
- Langkah 4 macet: "Siapa yang membuat bean `PaymentGatewayProperties`? Baca pesan gagalnya." (K3.)
- Langkah 8 macet: "Kolom `Origin` menunjuk ke mana untuk kasus A? Kenapa bukan ke argumen?" (K1, K2.)
- Langkah 8C: "Apakah `timeoutMs` yang kurang dari 1000 ditolak, atau hanya ditolak kalau `0`?"
