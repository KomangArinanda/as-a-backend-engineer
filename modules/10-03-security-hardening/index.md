---
id: 10-03
title: "Security Hardening"
summary: Mengaudit layanan latihan yang sengaja rentan memakai OWASP API Security Top 10, memperbaiki akses data milik orang lain, injection, rahasia yang tertulis di berkas, CORS, CSRF, header, dan pustaka bercelah, lalu membuktikan tiap perbaikan.
track: 10
level: W
env: any
est_time: 270m
prereqs: [6-03, 6-01]
status: draft
---

# Security Hardening

Folder modul: `modules/10-03-security-hardening/`. Setiap berkas maksimal 200
baris. Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi"
di `README.MD`.

**Lingkungan:** `env: any`. Perlu JDK, `curl`, `unzip`, `python3`, `openssl`,
bash, serta Docker Engine dan Compose (Windows: WSL2). Folder kerja Anda
`~/labs/track10/10-03/`. Database memakai port `57013`, aplikasi port `59030`.
Data database disimpan di memori: hilang saat container mati, isi ulang dengan
perintah seed. Unduhan Maven pertama bisa memakan beberapa menit. Pemindaian
pustaka membutuhkan internet.

**Aturan keselamatan (sampaikan ke mentee sebelum mulai).** Aplikasi latihan ini
**sengaja rentan** dan hanya menerima sambungan dari komputer sendiri. Jangan
membukanya ke jaringan, dan jangan mencoba teknik di modul ini pada sistem milik
orang lain. Mencoba sistem tanpa izin tertulis melanggar hukum.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Blok kode ditulis menjorok, sajikan tanpa indentasi.
Pembaca mengikuti `protocol/audience.md`. Mentee hanya mengubah baris bertanda
`ISI`. Jangan membuka `aset/rusak.sh` di depan mentee.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu dalam bahasa biasa, lalu kerjakan satu blok tiap kali.
- **Docker** menjalankan program siap pakai dalam kotak terpisah (*container*).
  Di sini isinya database PostgreSQL.
- **Port** adalah nomor pintu yang dipakai program untuk menerima sambungan.
- **Variabel lingkungan** adalah nilai bernama yang disimpan terminal dan dibaca
  program. Rahasia seperti password ditaruh di sana, bukan di kode.
- Blok 1 menyalin berkas, membuat rahasia acak, dan mengisi database. Blok 2
  membuat proyek aplikasi. Blok 3 membuat singkatan perintah.

Ganti `<repo>` dengan lokasi repo dan `<PG_TAG>` dengan tag mayor PostgreSQL dari
tabel "Versi referensi":
```
export REPO=<repo>
export A=$REPO/modules/10-03-security-hardening/aset
mkdir -p ~/labs/track10/10-03/sql && cd ~/labs/track10/10-03
cp $A/compose.yaml $A/bukti.sh $A/pindai.py $A/rusak.sh $A/tambah_pustaka.py .
cp $A/seed.sql sql/
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\nSANDI_LATIHAN=%s\n' '<PG_TAG>' "$(openssl rand -hex 12)" "$(openssl rand -hex 8)" > .env
chmod 600 .env
docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q -f /sql/seed.sql
```
Berkas `.env` berisi rahasia. Ia tidak boleh ikut di-commit ke Git. Pesan
`NOTICE ... does not exist, skipping` dari seed adalah wajar.

Buat proyek Spring dari Initializr, lalu salin kode awal:
```
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=web,security,jdbc,postgresql -o x.zip
unzip -oq x.zip && rm x.zip src/test/java/lab/idp/toko/TokoApplicationTests.java
cp $A/kode/*.java src/main/java/lab/idp/toko/
cp $A/kode/application.properties src/main/resources/
python3 tambah_pustaka.py
./mvnw -q -DskipTests compile
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru.** `pm` bertanya
ke database, `nyala` menjalankan aplikasi, `mati` menghentikannya.
```
cd ~/labs/track10/10-03
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
export SANDI_LATIHAN=$(grep '^SANDI_LATIHAN=' .env | cut -d= -f2-)
export U=http://127.0.0.1:59030
pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
mati() { [ -n "$APP" ] && kill $APP 2>/dev/null && wait $APP 2>/dev/null; APP=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  ./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime || return 1
  : > app.log
  java -Xmx256m -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication > app.log 2>&1 &
  APP=$!
  for i in $(seq 90); do
    grep -q 'Started TokoApplication' app.log && { echo "app siap"; return 0; }
    kill -0 $APP 2>/dev/null || break
    sleep 1
  done
  echo "app gagal start, lihat app.log"; return 1
}
```
Cek cepat: `nyala` mencetak `app siap`, `curl -s -o /dev/null -w '%{http_code}\n' $U/api/profil`
mencetak `401`, lalu `mati`. `401` berarti "Anda belum membuktikan siapa Anda".

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-owasp-dan-kepemilikan.md`, `k2-injection.md`, `k3-rahasia-dan-dependency.md`, `k4-browser.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Sebuah koperasi mahasiswa punya loker berkunci di pintu depan. Siapa pun yang
sudah menjadi anggota boleh masuk ruangan. Di dalam, semua loker ternyata tidak
dikunci, buku kas tergeletak di meja, dan kunci cadangan digantung di dinding.

Aplikasi sering bernasib sama. Login sudah ada, sehingga semua orang merasa aman.
Padahal setelah login, seseorang masih bisa membuka data orang lain atau
menyelipkan perintah lewat kotak pencarian.

**Pertanyaan pemantik:** sesudah seseorang berhasil masuk ruangan, apa lagi yang
menurut Anda perlu dijaga?

## Gambaran besar

```
  pemanggil ──► aplikasi ──────────────► database
                 │  siapa Anda?            ▲
                 │  data ini milik Anda?  ← K1
                 │  teks Anda = data,      │
                 │  bukan perintah        ← K2
                 │  rahasia dan pustaka   ← K3
  browser ───────┘  web mana boleh?       ← K4
```

**Aplikasi** adalah program yang melayani permintaan. **Hardening** berarti
memperkuat aplikasi: menutup celah satu per satu, lalu membuktikan celah itu
sudah tertutup.

## Catatan mentor
TODO(mentor): cerita insiden nyata dan cara menemukannya.

## Rujukan
- OWASP API Security Top 10: https://owasp.org/API-Security/
- OWASP Cheat Sheet Series (SQL Injection Prevention, CSRF Prevention, Secrets
  Management): https://cheatsheetseries.owasp.org/
- Dokumentasi Spring Security (CORS, CSRF, Headers). TODO(verify): URL
- OSV, basis data celah pustaka: https://osv.dev/
