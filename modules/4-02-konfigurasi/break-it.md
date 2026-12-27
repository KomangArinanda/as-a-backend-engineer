# Break-it

Hanya di lab (`~/labs/spring/4-02`, laptop atau VPS). Jalankan skill `preflight`
(kategori Break-it) dulu. Pastikan tugas mandiri lolos review hasil, sudah di-commit
(langkah 10), `.env` dimuat (`set -a; . ./.env; set +a`), dan `REPO` terisi. Port aplikasi
`58020`. Hentikan aplikasi **hanya** lewat `kill $(cat run.pid)`, jangan `pkill java`. Repo
Git yang dirusak adalah repo lab di `~/labs/spring/4-02`, bukan repo mentoring ini. Jangan
beri tahu mentee isi sabotase sebelum dia mencoba mendiagnosis. Kerjakan skenario 1
sampai pulih, baru skenario 2.

## Skenario 1: Kunci produksi di riwayat Git
- **Prasyarat:** lab ter-commit, `git status --short` kosong, aplikasi tidak sedang jalan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-02
  git tag base-breakit
  sed -i.bak 's/api-key: \${PAYMENT_API_KEY:}/api-key: sk_live_9f8e7d6c5b4a3210/' src/main/resources/application-prod.yml
  rm src/main/resources/application-prod.yml.bak
  git commit -qam "prod: isi api key supaya langsung jalan"
  sed -i.bak 's/api-key: sk_live_9f8e7d6c5b4a3210/api-key: ${PAYMENT_API_KEY:}/' src/main/resources/application-prod.yml
  rm src/main/resources/application-prod.yml.bak
  git commit -qam "hapus api key dari yaml"
  git log --oneline | head -3 | cut -d' ' -f2-
  ```
  Beri tahu mentee: "Pemindai secret di pipeline menandai repo ini: ada kunci produksi
  (`sk_live_...`) di Git. Rekanmu bilang barisnya sudah ia hapus di commit terakhir, jadi
  tidak ada masalah lagi. Tentukan apakah itu benar, buktikan dengan perintah, lalu
  perbaiki dengan benar. Anggap `sk_live_...` itu kunci produksi sungguhan."
- **Gejala:** Aplikasi dan YAML di commit terakhir bersih (`git grep -c sk_live` tidak
  menemukan apa pun di `HEAD`). Tetapi `git log -p -S'sk_live' --oneline` menampilkan dua
  commit: satu yang menambah (`+ api-key: sk_live_...`) dan satu yang menghapus. Kunci utuh
  ada di riwayat, dan di setiap klon.
- **Petunjuk 1 (penuntun):** Apa yang disimpan Git tentang commit lama saat kamu membuat
  commit baru yang menghapus barisnya? Siapa saja yang sudah punya salinan repo ini?
- **Petunjuk 2 (arah):** Kalau kunci itu sudah pernah terbaca satu orang atau satu mesin
  yang tidak seharusnya, apa satu-satunya cara supaya kunci itu tidak berguna lagi?
- **Akar masalah:** Secret ditulis literal di berkas yang di-track, lalu di-commit. Commit
  adalah catatan permanen: menghapus baris hanya membuat commit baru, commit lama tetap
  ada dan terbaca lewat `git log -p`, di klon, dan di cache pipeline. Kunci itu sudah
  bocor sejak commit pertama.
- **Perbaikan benar:** (1) **Rotasi:** cabut kunci lama di penyedia dan terbitkan yang baru
  (di lab: buat nilai baru dan catat di `CATATAN.md` bahwa yang lama dicabut). (2) Kunci baru
  hanya lewat env var / `.env` yang diabaikan Git. (3) Pastikan `.env` di `.gitignore`
  (`git check-ignore .env`). (4) [S] Pasang hook `pre-commit` yang menolak pola kunci.
  (5) [S] Bersihkan riwayat dengan `git filter-repo`, **sesudah** rotasi, lalu semua klon
  diklon ulang (TODO(verify): tidak dijalankan di modul ini). Bukti rotasi di lab:
  ```
  printf 'PAYMENT_API_KEY=sk_live_%s\n' $(openssl rand -hex 8) > .env
  git check-ignore .env
  git log -p --all | grep -o 'sk_live_[0-9a-f]*' | sort -u | grep -cFf - .env
  ```
  Hasil: `.env`, lalu `0` (kunci di `.env` tidak sama dengan satu pun yang pernah ada di
  riwayat). Hook [S]:
  ```
  cat > .git/hooks/pre-commit <<'EOF'
  #!/bin/sh
  if git diff --cached -U0 | grep -E '^\+.*sk_(live|test)_[A-Za-z0-9]{8,}'; then
    echo "DITOLAK: ada pola kunci API di perubahan yang akan di-commit"; exit 1
  fi
  EOF
  chmod +x .git/hooks/pre-commit
  ```
  **Bukan perbaikan:** commit yang menghapus baris (yang sudah dilakukan rekanmu),
  `git revert`, atau `commit --amend` tanpa rotasi. Semuanya meninggalkan kunci lama hidup.
  Force-push riwayat bersih tanpa rotasi juga bukan perbaikan: klon dan cache tetap punya.
- **Pemulihan lab:** Salin `CATATAN.md` kalau mau disimpan, lalu kembalikan repo ke titik awal.
  `.env` (diabaikan Git) tidak berubah oleh perintah ini.
  ```
  cp CATATAN.md ../CATATAN-4-02.bak
  rm -f .git/hooks/pre-commit
  git reset -q --hard base-breakit && git clean -fdq src && git tag -d base-breakit
  git status --short | wc -l | tr -d ' '
  ```
  Hasil: `Deleted tag 'base-breakit' ...`, lalu `0`.
- **Pertanyaan pencegahan:** "Bagaimana kamu menemukan ini sebelum merge? Apa aturan tim
  untuk secret?" (Pemindai secret di CI, hook `pre-commit`, `.env` di `.gitignore`, review
  yang mencari literal di YAML, dan prosedur rotasi yang tertulis dan dilatih.)

## Skenario 2: Salah ketik properti, aplikasi memakai nilai bawaan diam-diam
- **Prasyarat:** lab ter-commit dan bersih (skenario 1 sudah dipulihkan), aplikasi tidak jalan.
- **Sabotase (perintah):**
  ```
  cd ~/labs/spring/4-02
  git tag base-breakit
  cp $REPO/modules/4-02-konfigurasi/aset/breakit/LaporanController.java src/main/java/lab/idp/gerbang/
  printf '  laporan:\n    base-ur: https://laporan.payment.id\n' >> src/main/resources/application-prod.yml
  ./mvnw -q -DskipTests package
  java -jar target/gerbang-*-SNAPSHOT.jar --server.port=58020 --spring.profiles.active=prod > run.log 2>&1 &
  echo $! > run.pid
  sleep 10   # aplikasi ini memang gagal start, jadi tidak bisa di-poll
  curl -s localhost:58020/laporan; echo
  grep -c 'APPLICATION FAILED' run.log
  kill $(cat run.pid); sleep 3
  ```
  Beri tahu mentee: "Rekanmu menambah endpoint `/laporan` yang memanggil layanan laporan. Di
  staging jalan baik. Setelah rilis ke produksi, tim laporan melaporkan permintaan dari kita
  masuk ke layanan **staging** mereka. Aplikasi start normal dan log bersih. Cari penyebabnya
  dan perbaiki dengan benar."
- **Gejala:** Build sukses, aplikasi start, `/laporan` menjawab
  `{"baseUrl":"https://laporan.staging.payment.id"}` walau profile `prod`. `grep -c` mencetak `0`.
- **Petunjuk 1 (penuntun):** Dari mana `LaporanController` mendapat alamatnya? Apa yang terjadi
  pada `@Value("${kunci:default}")` kalau kuncinya tidak ketemu? (K1.)
- **Petunjuk 2 (arah):** Bandingkan nama kunci di `@Value` dengan nama kunci di
  `application-prod.yml`, huruf demi huruf.
- **Akar masalah:** YAML prod memuat `base-ur` (salah satu huruf), jadi kunci
  `app.laporan.base-url` tidak ada. `@Value` memakai **default** yang ditulis rekan untuk
  kenyamanan di staging. Tidak ada yang memvalidasi bahwa alamat produksi benar-benar diisi,
  jadi aplikasi jalan terus dengan alamat yang keliru.
- **Perbaikan benar:** Ikat ke kelas bertipe yang tervalidasi, tanpa default (K3):
  `record LaporanProperties(String baseUrl)` dengan `@ConfigurationProperties("app.laporan")`,
  `@Validated`, `@NotBlank`, `@URL` dan `@Pattern`; controller menginjeksinya (terdaftar
  otomatis oleh `@ConfigurationPropertiesScan`). Jalankan prod lagi: aplikasi **gagal start**
  dengan `Property: app.laporan.baseUrl`, `Value: "null"`, `Reason: must not be blank`. Baru
  perbaiki ketikan (`base-url`), dan tambahkan `app.laporan.base-url` di `application-staging.yml`
  (staging sekarang wajib mengisi). Bukti: prod menjawab `https://laporan.payment.id`, staging
  menjawab `https://laporan.staging.payment.id`, dan `grep -rc 'laporan.staging' src/main/java`
  tidak menemukan apa pun. **Bukan perbaikan:** mengganti default `@Value` ke alamat produksi
  (sekarang staging yang salah arah dan salah ketik berikutnya tetap diam), menambah default di
  mana-mana, atau hanya membetulkan ketikan. Menghapus default dari `@Value` memang membuat
  start gagal (`Could not resolve placeholder 'app.laporan.base-url'`), cukup untuk darurat,
  tetapi tidak memeriksa format dan membiarkan konfigurasi tersebar di kode.
- **Pemulihan lab:**
  ```
  git reset -q --hard base-breakit && git clean -fdq src && git tag -d base-breakit
  ./mvnw -q -DskipTests package
  git status --short | wc -l | tr -d ' '
  ```
  Hasil: `Deleted tag ...`, lalu `0`.
- **Pertanyaan pencegahan:** "Bagaimana kamu menangkap ini sebelum produksi? Apa aturan untuk
  `@Value` dengan default?" (Konfigurasi spesifik-lingkungan: `@ConfigurationProperties` +
  `@Validated`, tanpa default. Tes konteks yang menyalakan profile `prod` di CI, Track 5.
  Review kode yang menolak default untuk nilai per lingkungan.)
