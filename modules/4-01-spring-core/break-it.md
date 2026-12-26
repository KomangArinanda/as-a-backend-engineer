# Break-it

Hanya di lab (`~/labs/spring/4-01`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri sudah lolos review hasil dan
`REPO` terisi. Port aplikasi `58010`. Hentikan aplikasi **hanya** lewat `kill
$(cat run.pid)`, jangan `pkill java` (mesinmu mungkin punya proses Java lain).
Jangan beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis.

## Skenario 1: Salam yang tertukar antar pengguna
- **Prasyarat:** tugas mandiri lolos review hasil, aplikasi tidak sedang jalan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-01
  cp $REPO/modules/4-01-spring-core/aset/breakit/*.java src/main/java/lab/idp/notifikasi/
  ./mvnw -q -DskipTests package
  java -jar target/notifikasi-*-SNAPSHOT.jar --server.port=58010 > run.log 2>&1 &
  echo $! > run.pid
  for i in $(seq 60); do grep -qE 'Started |FAILED TO START' run.log && break; sleep 1; done
  echo "== satu pengguna"
  curl -s "localhost:58010/sapa?nama=Ayu&jeda=0"; echo
  echo "== dua pengguna bersamaan"
  curl -s "localhost:58010/sapa?nama=Ayu&jeda=3000" > ayu.txt &
  CP=$!
  sleep 1
  curl -s "localhost:58010/sapa?nama=Budi&jeda=0" > budi.txt
  wait $CP
  echo "Ayu minta  -> $(cat ayu.txt)"; echo "Budi minta -> $(cat budi.txt)"
  ```
  Beri tahu mentee: "Endpoint `/sapa` menyapa pengguna dengan namanya. Di tes satu
  pengguna selalu benar. Di produksi, kadang pengguna menerima sapaan untuk orang lain,
  dan tidak ada error di log. Parameter `jeda` (milidetik) hanya memperlebar jendela
  supaya mudah diulang. Cari penyebabnya dan perbaiki."
- **Gejala:** `Halo, Ayu` untuk satu pengguna. Untuk dua bersamaan: `Ayu minta  -> Halo,
  Budi` dan `Budi minta -> Halo, Budi`. Ayu menerima sapaan untuk Budi. Log bersih.
- **Petunjuk 1 (penuntun):** Berapa objek `LayananSapa` yang ada di aplikasi, dan siapa
  saja yang memakainya pada saat yang sama? (K3.)
- **Petunjuk 2 (arah):** Cari field di `LayananSapa`. Request Ayu menulisnya, lalu tidur.
  Siapa yang menulis di tengah tidurnya?
- **Akar masalah:** `@Service` adalah singleton: satu objek untuk semua request. Field
  `penggunaAktif` adalah memori bersama. Request Budi menimpanya saat request Ayu
  masih tidur, lalu Ayu membaca nilai milik Budi (race condition). Satu pengguna
  tidak punya pesaing, jadi tes tidak pernah mengenainya.
- **Perbaikan benar:** Hapus field, pakai parameter dan variabel lokal:
  `return "Halo, " + nama;`. State per request hidup di stack milik request itu.
  **Bukan perbaikan:** `synchronized` pada method (jawaban benar, tetapi Budi
  menunggu kurang lebih dua detik, dan state masih di tempat yang salah) dan
  `@Scope("prototype")` pada kelas (hasilnya tetap tertukar: controller
  singleton menyimpan satu salinan saja, K3). Bukti: ulangi dua `curl` tadi setelah
  perbaikan: `Halo, Ayu` dan `Halo, Budi`, dan `curl` Budi selesai dalam sepersekian detik.
- **Pemulihan lab:**
  ```
  kill $(cat run.pid); sleep 3
  rm -f src/main/java/lab/idp/notifikasi/LayananSapa.java src/main/java/lab/idp/notifikasi/SapaController.java
  rm -f ayu.txt budi.txt
  ./mvnw -q -DskipTests package
  ```
- **Pertanyaan pencegahan:** "Bagaimana kamu menemukan ini sebelum produksi? Apa
  aturan tim untuk field di `@Service`?" (Bean singleton tanpa state per request, hanya
  dependensi `final`. Tes konkurensi dua request. Review kode mencari field non-`final`.)

## Skenario 2: Gagal start setelah refactor
- **Prasyarat:** tugas mandiri lolos review hasil, aplikasi tidak sedang jalan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-01
  J=src/main/java/lab/idp
  mkdir -p $J/layanan
  mv $J/notifikasi/LayananNotifikasi.java $J/layanan/
  sed -i.bak -e 's/^package lab.idp.notifikasi;/package lab.idp.layanan;/' -e 's/^import java.util.Map;/import java.util.Map;\nimport lab.idp.notifikasi.PengirimPesan;/' $J/layanan/LayananNotifikasi.java
  sed -i.bak 's/^import java.time.Clock;/import java.time.Clock;\nimport lab.idp.layanan.LayananNotifikasi;/' $J/notifikasi/NotifikasiController.java
  rm $J/layanan/*.bak $J/notifikasi/*.bak
  ./mvnw -q -DskipTests package
  java -jar target/notifikasi-*-SNAPSHOT.jar --server.port=58010 > run.log 2>&1; echo "kode keluar: $?"
  sed -n '/FAILED/,$p' run.log | cut -c1-200
  ```
  Beri tahu mentee: "Rekanmu merapikan package: layanan dipisah ke `lab.idp.layanan`.
  Kompilasi lulus, `LayananNotifikasi` masih berlabel `@Service`, tetapi aplikasi tidak
  mau start. Cari penyebabnya dan perbaiki."
- **Gejala:** Build sukses. `kode keluar: 1`. Laporan `APPLICATION FAILED TO START`:
  `Parameter 0 of constructor in lab.idp.notifikasi.NotifikasiController required a bean
  of type 'lab.idp.layanan.LayananNotifikasi' that could not be found.`
- **Petunjuk 1 (penuntun):** Labelnya ada. Jadi kalau beannya tidak ditemukan, siapa
  yang memutuskan kelas mana yang dilihat container? (K2.)
- **Petunjuk 2 (arah):** Bandingkan package `NotifikasiApplication` dengan package
  `LayananNotifikasi`.
- **Akar masalah:** Component scan dari `@SpringBootApplication` hanya memindai package
  kelas utama ke bawah (`lab.idp.notifikasi`). `lab.idp.layanan` adalah saudara, bukan
  anak, jadi kelasnya tak pernah didaftarkan. Kompilasi tidak peduli: ini urusan container.
- **Perbaikan benar:** Letakkan kelas kembali di bawah package kelas utama. **Bukan perbaikan:** melebarkan scan ke `lab.idp` dengan
  `scanBasePackages`. Di lab ini hasilnya gagal lagi (`ConflictingBeanDefinitionException`,
  karena kelas latihan ikut terpindai dan namanya bentrok). Pemulihannya sekaligus perbaikan:
  ```
  J=src/main/java/lab/idp
  mv $J/layanan/LayananNotifikasi.java $J/notifikasi/ && rmdir $J/layanan
  sed -i.bak -e 's/^package lab.idp.layanan;/package lab.idp.notifikasi;/' -e '/^import lab.idp.notifikasi.PengirimPesan;/d' $J/notifikasi/LayananNotifikasi.java
  sed -i.bak '/^import lab.idp.layanan.LayananNotifikasi;/d' $J/notifikasi/NotifikasiController.java
  rm $J/notifikasi/*.bak
  ```
- **Pemulihan lab:** Perintah di atas, lalu `./mvnw -q -DskipTests package` dan jalankan
  ulang. Aplikasi start lagi seperti di akhir tugas mandiri.
- **Pertanyaan pencegahan:** "Refactor `package` kelas berlabel itu aman atau tidak, dan
  apa yang menangkapnya lebih awal?" (Mulai lokal dengan `./mvnw package` lalu
  jalankan aplikasi, tes konteks di Track 5. Hati-hati kasus senyap: kalau yang dipindah
  `PengirimSms` dan tidak ada bean lain yang meminta `sms` secara khusus, aplikasi tetap start
  tanpa error, dan hanya kanal `sms` yang jadi 400.)
