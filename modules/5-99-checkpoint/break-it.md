# Break-it

Hanya di lab (`~/labs/spring/5-99`, laptop atau VPS). Jalankan skill `preflight` (kategori
Break-it) dulu. Pastikan tugas mandiri sudah lolos `review.md` (`uji.sh` berakhir `UJI LOLOS`),
`REPO` dan variabel `.env` terisi (`set -a; source .env; set +a`), dan Docker hidup. Kedua
skenario hanya menyentuh `toko/src` dan berkas tes di lab, tidak ada data yang keluar dari laptop.
Jangan beri tahu mentee isi sabotase sebelum ia mencoba mendiagnosis. Waktu dan pesan di bawah bisa
sedikit berbeda di mesinmu. Keduanya menunjukkan hal yang sama dari dua arah: bug yang **lolos**
di level yang salah dan **tertangkap** di level yang benar.

## Skenario 1: tes B3 yang ditulis di level service tetap hijau saat bug kembali
- **Prasyarat:** `uji.sh` lolos. Tes B3 mentee ada di level repository dan hijau.
- **Sabotase (perintah):** kembalikan bug query ke `OrderRepository`, lalu jalankan dua tes: satu
  di level service dengan mock repository (dari kunci), satu milik mentee di level repository.
  ```
  cd ~/labs/spring/5-99/toko
  cp src/main/java/lab/idp/toko/OrderRepository.java OrderRepository.asli
  sed -i.bak 's/where o.status = lab.idp.toko.Order.Status.BARU and o.createdAt/where o.createdAt/' src/main/java/lab/idp/toko/OrderRepository.java
  cp $REPO/modules/5-99-checkpoint/aset/kunci/salahlevel/B3SalahLevelServiceTest.java src/test/java/lab/idp/toko/
  ./mvnw -q test -Dtest=B3SalahLevelServiceTest > salah1.log 2>&1; echo "service: $?"
  ./mvnw -q test -Dtest='B3*,!B3SalahLevelServiceTest' > salah2.log 2>&1; echo "repository: $?"
  grep -A5 "Expecting actual" salah2.log | head -6
  ```
  Beri tahu mentee: "Seseorang menghapus kondisi status dari query dan semua tes service hijau. Di
  folder ini ada dua tes untuk bug yang sama. Satu hijau, satu merah. Jelaskan kenapa."
- **Gejala:** `service: 0` dan `repository: 1`. Pesan gagal repository kurang lebih
  `Expecting actual: ["ORD-1", "ORD-2"] to contain exactly ["ORD-1"]`: order `DIBAYAR` ikut
  terambil. Tes service hijau karena repository di-mock.
- **Petunjuk 1 (penuntun):** Di tes service, siapa yang menentukan isi daftar yang dikembalikan
  repository? Apakah query sempat dijalankan?
- **Petunjuk 2 (arah):** Pikirkan apa yang nyata di tiap tes. Kalau repository di-mock, apa yang
  masih bisa dibuktikan tes itu tentang `batalkanKadaluarsa`?
- **Akar masalah:** Kondisi `status` hilang dari `@Query`. Tes service membuktikan bahwa service
  membatalkan semua order yang diberikan repository. Itu benar, tetapi tidak menyentuh SQL. Hanya
  database nyata yang menjalankan query.
- **Perbaikan benar:** Kembalikan kondisi `status` di query (jangan menyaring di service: itu
  menyembunyikan query yang salah dan tes repository tetap merah). Tes service tidak perlu
  diubah, dan **tidak boleh** dianggap bukti B3.
- **Pemulihan lab:**
  ```
  cp OrderRepository.asli src/main/java/lab/idp/toko/OrderRepository.java
  rm -f OrderRepository.asli src/main/java/lab/idp/toko/*.bak src/test/java/lab/idp/toko/B3SalahLevelServiceTest.java salah1.log salah2.log
  ./mvnw -q test > /dev/null 2>&1; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Bagaimana kamu tahu sebuah tes benar-benar melihat bugnya, sebelum
  kamu mempercayainya?" (Jawaban kuat: tes harus pernah merah pada kode berbug, dan tanyakan apa
  yang di-mock oleh tes itu.)

## Skenario 2: satu "refactor" mengembalikan bug transaksi, tepat satu kelas yang merah
- **Prasyarat:** skenario 1 sudah dipulihkan, `uji.sh` lolos.
- **Sabotase (perintah):** seorang rekan menambahkan `noRollbackFor` pada `checkout` "supaya
  log lebih rapi".
  ```
  cd ~/labs/spring/5-99/toko
  cp src/main/java/lab/idp/toko/OrderService.java OrderService.asli
  sed -i.bak '/@Transactional$/{N;s/@Transactional\(.*checkout\)/@Transactional(noRollbackFor = PembayaranGagalException.class)\1/;}' src/main/java/lab/idp/toko/OrderService.java
  ./mvnw test > s2.log 2>&1; echo "kode keluar: $?"
  grep -E "Tests run:.*(FAIL|[0-9]$)" s2.log | sed 's/, Time elapsed.*-- in/ in/'
  ```
  Beri tahu mentee: "Perubahan kecil di service, dan CI merah. Kelas tes mana yang merah, dan
  kenapa hanya satu?"
- **Gejala:** `kode keluar: 1`, tepat **satu** kelas merah (tes integration B4), dan semua tes
  service, controller, repository serta `Awal*Test` tetap hijau. Ringkasan akhir kurang lebih
  `Tests run: 10, Failures: 1` untuk suite acuan (jumlahmu bisa berbeda).
- **Petunjuk 1 (penuntun):** Apa yang membedakan tes yang merah dari tes lain: apa yang mereka
  jalankan dan palsukan?
- **Petunjuk 2 (arah):** Siapa yang mengurus commit dan rollback ketika exception keluar dari
  method `@Transactional`? Mana tes yang punya pengurus itu?
- **Akar masalah:** `noRollbackFor` membuat transaksi commit walau pembayaran gagal, jadi order
  yang gagal tertinggal. Rollback hanya ada bila ada transaksi nyata dan database nyata.
- **Perbaikan benar:** Hapus `noRollbackFor`. Jangan memindahkan `payment.tagih` keluar dari
  transaksi tanpa memikirkan konsekuensinya (K4 di 5-05: transaksi yang menahan koneksi).
- **Pemulihan lab:**
  ```
  cp OrderService.asli src/main/java/lab/idp/toko/OrderService.java
  rm -f OrderService.asli src/main/java/lab/idp/toko/*.bak s2.log
  ./mvnw -q test > /dev/null 2>&1; echo "kode keluar: $?"
  ```
  Harus `kode keluar: 0`.
- **Pertanyaan pencegahan:** "Kalau bug ini kembali ke produksi, level mana yang pertama
  menangkapnya, dan kenapa tes level lain diam?" (Jawaban kuat: integration, karena hanya di sana
  service, transaksi, dan database nyata bertemu dengan outbound yang gagal.)
