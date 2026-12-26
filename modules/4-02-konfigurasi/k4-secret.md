# K4. Secret: jangan di Git, jangan di log, dan rotasi kalau bocor [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** **Secret** adalah nilai yang kalau bocor memberi orang lain akses: API key,
  password database, token. Aturannya: secret tidak ada di Git, tidak ada di jar, tidak
  tercetak di log, dan masuk ke aplikasi lewat variabel lingkungan yang diisi di
  tempat berjalan. Kalau sebuah secret **pernah** ter-commit, ia sudah bocor. Menghapus
  barisnya tidak menarik kembali apa pun. Yang benar: **cabut dan ganti kuncinya (rotasi)**.
- **Mekanisme:** (1) **Env var:** di YAML tulis `api-key: ${PAYMENT_API_KEY:}`
  (K3 menjelaskan titik dua kosong), nilainya datang dari lingkungan. Di laptop,
  simpan di berkas `.env` dan muat dengan `set -a; . ./.env; set +a`. (2) **`.env` di
  `.gitignore`**, dan `chmod 600 .env`. Cek dengan `git check-ignore -v .env`. Berkas yang
  sudah ter-track tidak berhenti ter-track hanya karena masuk `.gitignore`. (3) **Compose:**
  `environment:` dengan `${VAR:?pesan}` (Compose menolak jalan kalau variabelnya kosong)
  atau `env_file:`. Compose membaca `.env` di folder yang sama untuk interpolasi. Jangan
  commit `.env`; commit contoh `.env.example` tanpa nilai. (4) **Jangan tercetak:** `toString()`
  bawaan `record` mencetak **semua** field, termasuk kunci, dan satu `log.info("{}", properti)`
  cukup untuk membocorkannya ke log. Override `toString()` untuk menyamarkan. (5) **Argumen
  baris perintah terlihat** di daftar proses (`ps`) oleh pengguna lain di mesin yang sama.
  Untuk secret, pakai env var, bukan `--api-key=...`. (6) **Sudah ter-commit?** Anggap
  bocor. Urutan: cabut dan ganti di penyedia (rotasi), simpan kunci baru lewat env var,
  pastikan `.gitignore`, baru [S] bersihkan riwayat (`git filter-repo`, lalu semua clone
  harus klon ulang; TODO(verify): tidak dijalankan di modul ini). Riwayat Git menyimpan
  setiap commit, jadi `git log -p` tetap menemukan nilai lama (Break-it 1).
- **Analogi:** Kunci rumah yang fotonya tersebar. Mengganti foto di album tidak
  membantu, yang membantu mengganti gemboknya. Analogi ini berhenti di satu titik:
  salinan repo yang sudah diklon orang lain tidak bisa kamu tarik kembali, jadi kunci
  lama harus mati, bukan hanya disembunyikan.
- **Contoh konkret:** Kunci produksi ditulis di `application-prod.yml`, di-commit, lalu
  dihapus di commit berikutnya. `git log -p -S'sk_live'` masih menampilkannya.
- **Salah kaprah umum:** (1) "Sudah saya hapus di commit berikutnya, aman." Riwayat
  menyimpannya. (2) "Repo privat, jadi aman." Setiap orang dengan akses, setiap klon,
  dan setiap pipeline CI menyalinnya. (3) "Env var itu rahasia mutlak." Ia terlihat oleh
  proses lain milik pengguna yang sama dan oleh `docker compose config` (keluaran itu
  mencetak nilainya, jangan tempel di tiket). (4) "Cukup tidak mencetak kunci di endpoint."
  Log dan `toString()` juga jalur bocor.
- **Pendalaman:** [S] Hook `pre-commit` sederhana yang menolak pola kunci (Break-it 1).
  [B] Secret manager (Vault, Secret Manager cloud): di luar kurikulum ini.
  [S] Laporan fail-fast mencetak `Value:` properti yang melanggar constraint, jadi jangan beri
  constraint format pada secret. Periksa formatnya di constructor record dengan pesan yang
  tidak memuat nilai.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Untuk minta bantuan, rekanmu menempel keluaran `docker compose config` produksi ke chat tim
  yang juga berisi tamu vendor, lalu menghapus pesannya lima menit kemudian: "belum ada yang baca".
  Layanan tidak boleh berhenti. Nilai klaim itu dan urutkan tindakanmu.
- **Pertanyaan varian:** `record Koneksi(String url, Akun akun, String token)` tanpa override `toString()`, sedangkan
  `Akun` sudah menyamarkan sandinya. Apa yang dicetak `log.info("{}", koneksi)`, dan apa yang
  kamu ubah?
- **Kriteria tuntas:** Anggap bocor: tidak bisa dibuktikan belum dibaca atau disalin. Daftar **semua** secret
  yang tercetak, terbitkan yang baru selagi yang lama masih aktif (bila penyedia mengizinkan), isi di
  server lewat env var, mulai ulang, baru cabut yang lama secepatnya. Lalu cegah: baca dan samarkan
  keluaran alat sebelum dibagikan.
Varian: `url`, `Akun` tersamar, dan
  `token` **utuh**. Override `toString()` di `Koneksi` juga, atau jangan catat objeknya.
- **Jawaban keliru yang lazim:** "Pesannya sudah dihapus, jadi aman." "`Akun` sudah aman, jadi `Koneksi`
  juga aman."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apakah `.env` baru akan muncul di `git status`?
  Apa yang dicetak `log.info` untuk record bawaan, dan untuk record dengan `toString` kamu?
  Apakah argumen `--kunci=...` terlihat di `ps`?
- **Perintah:**
  ```
  printf 'PAYMENT_API_KEY=sk_test_abcdef1234\n' > .env
  git status --short | grep '\.env'
  git check-ignore -v .env; echo "diabaikan git? kode: $?"
  echo '.env' >> .gitignore
  git check-ignore -v .env
  git status --short | grep -c '\.env$'
  chmod 600 .env && ls -l .env | cut -c1-10
  set -a; . ./.env; set +a
  echo "${PAYMENT_API_KEY:0:4}"
  mkdir -p src/main/java/lab/idp/latihan/k4
  ```
  ```
  cat > src/main/java/lab/idp/latihan/k4/K4.java <<'EOF'
  package lab.idp.latihan.k4;

  import org.slf4j.Logger;
  import org.slf4j.LoggerFactory;

  public class K4 {

      private static final Logger log = LoggerFactory.getLogger(K4.class);

      record KredensialBocor(String pengguna, String kunci) { }

      record KredensialAman(String pengguna, String kunci) {
          @Override
          public String toString() {
              return "KredensialAman[pengguna=" + pengguna + ", kunci=****]";
          }
      }

      public static void main(String[] args) throws Exception {
          String kunci = System.getenv("PAYMENT_API_KEY");
          log.info("bocor: {}", new KredensialBocor("ayu", kunci));
          log.info("aman : {}", new KredensialAman("ayu", kunci));
          if (args.length > 0 && args[0].equals("tidur")) {
              Thread.sleep(15_000);
          }
      }
  }
  EOF
  ```
  ```
  ./mvnw -q -DskipTests compile
  jl lab.idp.latihan.k4.K4 2>&1 | grep -E 'bocor|aman'
  java -cp "target/classes:$(cat cp.txt)" lab.idp.latihan.k4.K4 tidur --kunci=sk_test_abcdef1234 > /dev/null 2>&1 &
  echo $! > k4.pid; sleep 3
  ps -o args= -p $(cat k4.pid) | tr ' ' '\n' | grep -- '--kunci'
  kill $(cat k4.pid)
  ```
  Bagian Compose (lewati kalau tidak ada Docker). `config` hanya mencetak hasil
  interpolasi, tidak menjalankan container.
  ```
  cat > compose.yaml <<'EOF'
  services:
    gerbang:
      image: gerbang:lab
      ports:
        - "127.0.0.1:58020:8080"
      environment:
        SPRING_PROFILES_ACTIVE: prod
        PAYMENT_API_KEY: ${PAYMENT_API_KEY:?isi PAYMENT_API_KEY di .env}
  EOF
  ```
  ```
  docker compose -p idp-lab-4-02 config | sed -n '/environment:/,/SPRING/p'
  mv .env .env.sim; env -u PAYMENT_API_KEY docker compose -p idp-lab-4-02 config; echo "kode: $?"; mv .env.sim .env
  rm compose.yaml
  ```
- **Hasil diharapkan:** `.env` muncul sebagai `?? .env`, lalu `diabaikan git? kode: 1`
  (belum diabaikan). Sesudah `.gitignore`: baris `.gitignore:<nomor>:.env  .env`, lalu `0`.
  `-rw-------`, lalu `sk_t`. Log dan proses:
  ```
  22:43:23.889 [main] INFO lab.idp.latihan.k4.K4 -- bocor: KredensialBocor[pengguna=ayu, kunci=sk_test_abcdef1234]
  22:43:23.898 [main] INFO lab.idp.latihan.k4.K4 -- aman : KredensialAman[pengguna=ayu, kunci=****]
  ```
  ```
  --kunci=sk_test_abcdef1234
  ```
  Compose dengan `.env`: `PAYMENT_API_KEY: sk_test_abcdef1234` tercetak jelas (itu peringatannya).
  Tanpa `.env` dan tanpa variabel: `required variable PAYMENT_API_KEY is missing a value: isi
  PAYMENT_API_KEY di .env`, lalu `kode: 1`. Varian `env_file: [.env]` juga memuat nilainya, tetapi
  tanpa `.env` ia gagal dengan `env file ... not found` (keluarannya memuat jalur mutlak
  folder kerjamu).
- **Gerbang 2:** Kalau mentee heran `.gitignore` tidak menyembunyikan berkas yang sudah
  ter-commit: tanya "apa yang `git ls-files .env` katakan?" Kalau ia mengira `ps` aman:
  minta ia membaca baris `--kunci` di keluaran.
