# K3. psql: bicara langsung dengan database [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** `psql` adalah klien teks bawaan PostgreSQL. Ia sudah ada di dalam
  container, jadi kamu tidak perlu memasang apa pun di laptop. Kamu masuk lewat
  `docker compose exec db psql -U idp -d idplab`: "di service `db`, jalankan
  `psql` sebagai user `idp` ke database `idplab`". Dari sini kamu bisa mengetik
  SQL, dan perintah khusus psql yang diawali `\`.
- **Mekanisme:** Dua jenis masukan. SQL (`SELECT ...;`) dikirim ke server dan
  harus diakhiri titik koma. Meta-command (`\dt`) dijalankan psql sendiri,
  tanpa titik koma. Yang sering dipakai: `\l` (daftar database), `\dt` (daftar
  tabel), `\d nama` (kolom, tipe, index tabel), `\x` (tampilan vertikal, enak
  untuk baris lebar), `\timing` (cetak lama tiap query), `\q` (keluar).
  Untuk satu perintah sekali jalan pakai `-c "..."`. Untuk berkas pakai
  `-f /sql/schema.sql` (berkas harus terlihat dari dalam container: folder
  `./sql` kita pasang di `/sql`). Tanpa `-h`, psql masuk lewat socket lokal di
  dalam container dan **tidak memeriksa password**. Untuk menguji password
  sungguhan, sambung lewat jaringan: `-h db` dengan `PGPASSWORD`. Pesan error
  PostgreSQL punya pola: baris `ERROR:` (apa yang salah), `LINE n:` dengan
  tanda `^` (di mana), kadang `HINT:` (tebakan perbaikan). Baca ketiganya dulu.
  Satu server punya beberapa database; tabel yang dibuat di `postgres` tidak
  terlihat dari `idplab`. `\conninfo` menunjukkan database dan jalur yang
  sedang dipakai.
  Prompt `db=#` siap, `db-#` berarti SQL belum diakhiri `;` (`\r`
  membatalkan).
- **Analogi:** `psql` seperti terminal ke dalam gudang: kamu bertanya langsung
  ke penjaga gudang, tanpa lewat aplikasi toko. Analogi ini berhenti di satu
  titik: penjaga gudang menjawab apa pun yang kamu minta, termasuk `DROP`.
- **Salah kaprah umum:** (1) "Kalau `exec psql` berhasil, password saya benar."
  Salah: socket lokal tidak meminta password. (2) "`\dt` itu SQL." Itu
  meta-command psql, tidak jalan di aplikasi Java. (3) "Error berarti
  databasenya rusak." Hampir selalu salah ketik atau nama yang salah.
- **Pendalaman:** [S] `\x auto`, `\pset`, `\copy`. [B] `~/.psqlrc` untuk
  mengaktifkan `\timing` otomatis.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `docker compose exec db psql -U idp -d idplab -f
  /sql/laporan.sql` gagal dengan `No such file or directory`. Di laptop, berkas
  `laporan.sql` ada di folder project, sejajar dengan `compose.yaml`. Apa
  penyebabnya dan bagaimana memperbaikinya?
- **Pertanyaan varian:** Dari dalam container, `psql -h db` dengan password
  berhasil. Rekan menyimpulkan "berarti aplikasi di laptop juga pasti bisa
  masuk". Bagian mana yang belum diuji, dan bagaimana mengujinya?
- **Kriteria tuntas:** psql berjalan di dalam container dan hanya melihat
  folder yang dipasang (`./sql` menjadi `/sql`). Pindahkan berkas ke `./sql/`
  (atau tambah mount). Varian: jalur dari laptop lewat port yang dipublikasikan
  (`127.0.0.1:<port>`) belum diuji. Cek kolom PORTS di `docker compose ps`,
  lalu sambung dari laptop dengan aplikasi atau klien ke alamat itu.
- **Jawaban keliru yang lazim:** "Berkasnya rusak." "Kalau `-h db` bisa, semua
  jalur pasti bisa."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Di database yang baru dibuat, apa isi
  `\dt`? Kalau kamu mengetik `SELEC 1`, bagian mana dari pesan error yang
  menunjuk letak salahnya? Dan apa `Password Used` di `\conninfo`?
- **Perintah:** (di `~/labs/db-latihan`, database baru dari K2)
  ```
  cd ~/labs/db-latihan
  docker compose exec db psql -U idp -d idplab -c '\l' -c '\dt'
  docker compose exec db psql -U idp -d idplab -c "CREATE TABLE tamu (id int PRIMARY KEY, nama text NOT NULL)" -c '\d tamu'
  docker compose exec db psql -U idp -d idplab -c '\x' -c "SELECT 1 AS satu, 'a' AS huruf"
  docker compose exec db psql -U idp -d idplab -c 'SELEC 1'
  docker compose exec db psql -U idp -d idplab -c 'SELECT namaa FROM tamu'
  docker compose exec db psql -U idp -d idplab -c '\conninfo' | grep -i 'password used'
  docker compose exec db sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h db -U idp -d idplab -c "SELECT current_user"'
  docker compose exec db sh -c 'PGPASSWORD=salah psql -h db -U idp -d idplab -c "SELECT 1"'
  ```
  Untuk sesi interaktif (opsional): `docker compose exec db psql -U idp -d idplab`,
  coba `\timing`, `SELECT now();`, lalu `\q`.
- **Hasil diharapkan:** `\l` menampilkan `idplab`, `postgres`, `template0`,
  `template1`. `\dt` pertama: `Did not find any tables.` Sesudah CREATE,
  `\d tamu` menampilkan dua kolom (`id integer not null`, `nama text not null`)
  dan satu index `tamu_pkey`. Mode `\x` mencetak `-[ RECORD 1 ]` lalu
  `satu | 1`. `SELEC 1` menghasilkan `ERROR:  syntax error at or near "SELEC"`
  dengan `^` di bawahnya. `namaa` menghasilkan `column "namaa" does not
  exist` dan `HINT:  Perhaps you meant to reference the column "tamu.nama".`
  `Password Used | false`. Lewat `-h db` dengan password benar: `current_user`
  bernilai `idp`. Dengan password `salah`: `FATAL:  password authentication
  failed for user "idp"`.
- **Gerbang 2:** Kalau mentee tidak bisa menunjuk letak error: minta ia
  membaca baris `LINE 1:` dan posisi `^` dengan suara keras.
