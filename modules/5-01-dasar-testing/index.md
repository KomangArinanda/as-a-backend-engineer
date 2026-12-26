---
id: 5-01
title: Dasar Testing: Piramida, JUnit 5, AssertJ, dan Given/When/Then
summary: Memahami apa yang diuji di tiap level tes dan kenapa, menulis tes JUnit 5 dengan AssertJ yang jelas dan deterministik (Given/When/Then, tes parameter, kasus tepi, Clock), membaca pesan gagal, dan tidak tertipu angka coverage.
track: 5
level: W
env: any
est_time: 240m
prereqs: [2-02, 4-01]
status: draft
---

# Dasar Testing: Piramida, JUnit 5, AssertJ, dan Given/When/Then

Folder modul: `modules/5-01-dasar-testing/`. Setiap berkas maksimal 200 baris.
Versi Java dan Spring Boot mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan `python3`.
Windows: pakai WSL2. Modul ini **tidak** butuh database, tidak memakai Docker, dan
tidak menjalankan server. Semua tes berjalan dalam hitungan milidetik sampai satu
dua detik. Unduhan Maven pertama bisa makan beberapa menit, jadi mulai dari Persiapan.
Dari 4-01 kamu sudah punya project Spring dan tahu `./mvnw`. Di sini kamu belum
memakai Spring sama sekali, kecuali satu kali di K1 untuk merasakan biayanya.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin,
sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom
pertama). Tes yang menjadi target belajar ditulis mentee sendiri. Jangan membocorkan
isi suite acuan lab sebelum ia mencoba. Banyak tutorial memakai JUnit 4 (`@Test` dari
`org.junit`, `@Before`, `@RunWith`). Yang dipakai di sini JUnit Jupiter. Jangan menyebut
versi library: versinya dikelola Boot lewat starter test.

## Persiapan (sekali saja, sebelum K1)

Isi dua variabel dari tabel "Versi referensi" di `README.MD`, buat project, lalu salin
kelas yang akan kita uji. `REPO` adalah folder repo mentoring ini.
```
mkdir -p ~/labs/spring/5-01 && cd ~/labs/spring/5-01
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export REPO=<folder repo mentoring ini>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -r src/test
mkdir -p src/test/java/lab/idp/toko src/test/java/lab/idp/latihan src/main/java/lab/idp/latihan
cp $REPO/modules/5-01-dasar-testing/aset/HitungOrder.java src/main/java/lab/idp/toko/
./mvnw -q -DskipTests compile
./mvnw test 2>&1 | grep -E "No tests|BUILD"
```
Hasil: baris `BUILD SUCCESS` (belum ada tes). Initializr sudah menyertakan starter
test, jadi JUnit, AssertJ, dan Mockito sudah ada di classpath. Tes ditulis di
`src/test/java`, kelas produksi di `src/main/java`. Maven menjalankan tes lewat plugin
**surefire** pada fase `test`. Fase itu jalan sebelum `package`, jadi satu tes yang merah
menghentikan build.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-peta-level-tes.md`, `k2-junit5.md`, `k3-assertj.md`, `k4-struktur-tes.md`, `k5-tes-parameter-dan-batas.md`, `k6-coverage.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim merilis perhitungan diskon. Di CI semua tes hijau, dan laporan coverage menunjukkan
angka tinggi. Dua hari kemudian pelanggan dengan pesanan tepat 500.000 mengeluh: ia tidak
mendapat diskon yang dijanjikan. Developer membuka tesnya: ada tes yang memanggil
method itu, tetapi tidak ada satu pun yang membandingkan hasilnya. Minggu berikutnya
terjadi hal lain: tes yang hijau kemarin merah hari ini, tanpa ada yang mengubah kode.

Kedua kejadian punya akar yang sama: tes ditulis tanpa memikirkan **apa yang harus
dibuktikannya, di level mana, dan apakah ia bisa gagal.**

**Pertanyaan pemantik:** kalau semua tesmu hijau, apa yang sebenarnya sudah kamu
ketahui, dan apa yang belum?

## Gambaran besar

```
  level tes: apa yang nyata, apa yang di-mock, kapan dipilih    ← K1
      ▼
  JUnit 5: siklus tes, menjalankan lewat Maven, laporan         ← K2
      ▼
  AssertJ: assert yang terbaca dan pesan gagal yang berguna     ← K3
      ▼
  Given/When/Then, satu perilaku per tes, test data builder     ← K4
      ▼
  tes parameter, kasus tepi, Clock, tes flaky                   ← K5  (lab)
      ▼
  coverage: apa yang diukur, dan apa yang tidak [S]             ← K6
```

Satu tes yang baik menjawab satu pertanyaan, cepat, dan **bisa gagal kalau pertanyaannya
dijawab salah oleh kode**. Level tes menentukan pertanyaan mana yang cocok. Modul ini
memberi alat dasarnya (JUnit, AssertJ, struktur). Modul 5-02 sampai 5-06 memakai alat itu
di tiap level.

## Catatan mentor
TODO(mentor): cerita insiden nyata (tes hijau yang tidak memeriksa apa pun, atau tes
yang merah setiap tanggal tertentu).

## Rujukan
- Panduan pengguna JUnit: bab "Writing Tests", "Parameterized Tests", "Nested Tests".
  TODO(verify): URL
- Dokumentasi AssertJ: "Core assertions guide". TODO(verify): URL
- Dokumentasi Spring Boot: bab "Testing". TODO(verify): URL
- Dokumentasi JaCoCo: halaman "Coverage Counters". TODO(verify): URL
