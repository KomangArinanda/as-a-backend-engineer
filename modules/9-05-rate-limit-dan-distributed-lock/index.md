---
id: 9-05
title: "Rate Limiting dan Distributed Lock"
summary: Membatasi jumlah request per user dengan token bucket, memahami fixed window dan sliding window, menulis operasi atomik dengan script Lua di Redis, menjaga job agar dikerjakan satu instance dengan lock ber-TTL, serta memakai fencing token dan mengenali batas sebuah lock.
track: 9
level: W
env: any
est_time: 270m
prereqs: [9-02]
status: draft
---

# Rate Limiting dan Distributed Lock

Folder modul: `modules/9-05-rate-limit-dan-distributed-lock/`. Setiap berkas
maksimal 200 baris. Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel
"Versi referensi" di `README.MD`. Tag image Redis ada di `aset/versi.env`.

**Lingkungan:** `env: any`. Perlu JDK, `curl`, `unzip`, `python3`, bash, serta
Docker Engine dan Compose (Windows: WSL2). Folder kerja Anda
`~/labs/track9/9-05/`. Modul ini berdiri sendiri: PostgreSQL di port `56915`,
Redis di port `56925`, dua salinan aplikasi di port `58950` dan `58951`.
Unduhan Maven pertama bisa memakan beberapa menit.

**Catatan untuk agen:** bahasa modul ini formal, sapa "Anda", istilah teknis
tetap bahasa Inggris. Blok kode ditulis menjorok, sajikan tanpa indentasi.
Pembaca mengikuti `protocol/audience.md`. Ingatkan arti tiap istilah saat
dipakai. Mentee tidak perlu menulis Java: ia mengisi tiga script Lua pendek.
Jangan membuka `aset/rusak.sh` di depan mentee dan jangan membocorkan isi
script Lua sebelum ia mencoba.

## Persiapan lab (sekali saja, sebelum K1)

Jelaskan dulu dalam bahasa biasa, lalu kerjakan satu blok tiap kali:
- **Docker** menjalankan program siap pakai dalam kotak terpisah (*container*).
  **Compose** menyalakan beberapa kotak sekaligus. Di sini: `db` (database
  PostgreSQL) dan `redis` (penyimpan data yang sangat cepat).
- **Port** adalah nomor pintu yang dipakai program untuk menerima sambungan.
- **Instance** adalah satu salinan aplikasi yang sedang jalan. Di sini dua.
- Blok 1 menyalin berkas, menyalakan database serta Redis, dan mengisi data.
  Blok 2 membuat proyek aplikasi. Blok 3 membuat singkatan perintah.

Ganti `<repo>` dengan lokasi repo, `<PG_TAG>` dengan tag mayor PostgreSQL dari
tabel "Versi referensi", dan `<password-latihan>` dengan password acak milik Anda:
```
export REPO=<repo>
export A=$REPO/modules/9-05-rate-limit-dan-distributed-lock/aset
mkdir -p ~/labs/track9/9-05/sql && cd ~/labs/track9/9-05
cp $A/compose.yaml $A/tembak.py $A/rusak.sh .
cp $A/seed.sql sql/
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' '<PG_TAG>' '<password-latihan>' > .env
grep '^REDIS_TAG=' $A/versi.env >> .env
docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 -q -f /sql/seed.sql
```
Buat proyek Spring dari Initializr, lalu salin kode awal. Isi kedua versi dari
tabel README:
```
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=kuota -d packageName=lab.idp.kuota -d dependencies=web,jdbc,data-redis,postgresql -o x.zip
unzip -q x.zip && rm x.zip src/test/java/lab/idp/kuota/KuotaApplicationTests.java
cp $A/kode/*.java src/main/java/lab/idp/kuota/
cp $A/kode/*.lua $A/kode/application.properties src/main/resources/
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru.** Artinya:
`pm` bertanya ke database, `rc` memberi perintah ke Redis, `nyala` dan `mati`
menghidupkan dan mematikan kedua instance.
```
cd ~/labs/track9/9-05
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)
pm() { docker compose exec -T db psql -U idp -d idplab -v ON_ERROR_STOP=1 "$@"; }
rc() { docker compose exec -T redis redis-cli "$@"; }
mati() { for p in $APP_A $APP_B; do kill $p 2>/dev/null; wait $p 2>/dev/null; done; APP_A=; APP_B=; }
nyala() {
  mati
  ./mvnw -q -DskipTests clean compile || return 1
  local cp="target/classes:$(cat cp.txt)"
  APP_PORT=58950 java -Xmx192m -cp "$cp" lab.idp.kuota.KuotaApplication > a.log 2>&1 &
  APP_A=$!
  APP_PORT=58951 java -Xmx192m -cp "$cp" lab.idp.kuota.KuotaApplication > b.log 2>&1 &
  APP_B=$!
  for i in $(seq 120); do
    curl -s -o /dev/null localhost:58950 && curl -s -o /dev/null localhost:58951 && { echo "dua instance siap"; return 0; }
    kill -0 $APP_A 2>/dev/null && kill -0 $APP_B 2>/dev/null || break
    sleep 1
  done
  echo "gagal start, lihat a.log dan b.log"; return 1
}
```
Cek cepat: `nyala` mencetak `dua instance siap`, lalu
`python3 tembak.py coba 3` mencetak `lolos=0 ditolak=3`. Semua ditolak itu
**benar** pada tahap ini, karena aturannya belum Anda isi. Lalu `mati`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-algoritma-rate-limit.md`, `k2-atomik-dan-lua.md`, `k3-lock.md`, `k4-fencing-dan-batas.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Kantin membagikan minuman gratis, "satu orang paling banyak sekian". Seorang
mahasiswa menyuruh banyak teman antre atas namanya sekaligus, dan persediaan
habis. Di sisi lain, dua petugas sama-sama mengira dirinya yang bertugas mengisi
ulang dispenser, lalu keduanya mengisi bersamaan.

Aplikasi mengalami hal yang sama. Satu pengguna bisa mengirim ribuan permintaan
dalam waktu singkat. Pekerjaan yang seharusnya dikerjakan sekali bisa dikerjakan
dua kali bila aplikasinya dijalankan dalam dua salinan.

**Pertanyaan pemantik:** bagaimana dua petugas yang tidak saling melihat bisa
sepakat siapa yang mengisi dispenser?

## Gambaran besar

```
  request user ─► instance A atau B ─► Redis: "masih ada jatah?"      ← K1, K2
                                         ya: layani    tidak: tolak
  job rekap ────► instance A dan B ─► Redis: "siapa pegang lock?"     ← K3
                        pemegang lock ─► menulis ke database
                        penulis yang terlambat ─► ditolak database    ← K4
```

**Aplikasi** adalah program yang melayani pengguna. **Request** adalah satu
permintaan kepadanya. Kedua instance tidak berbagi ingatan, sehingga keduanya
memakai Redis sebagai tempat mencatat bersama.

## Catatan mentor
TODO(mentor): cerita insiden nyata (job berjalan dua kali).

## Rujukan
- Dokumentasi Redis: perintah `SET` (opsi `NX` dan `PX`), "Scripting with Lua",
  dan "Distributed Locks with Redis". TODO(verify): URL
- Martin Kleppmann, "How to do distributed locking". TODO(verify): URL
