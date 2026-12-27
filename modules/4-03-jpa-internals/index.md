---
id: 4-03
title: JPA dan Hibernate Internal: Entity, Persistence Context, Dirty Checking, dan Fetch
summary: Memahami apa yang dikerjakan Hibernate di balik repository Spring Data (siklus hidup entity, persistence context sebagai cache level-1 per transaksi, dirty checking yang menulis UPDATE sendiri saat flush, relasi LAZY dan EAGER, proxy, LazyInitializationException) dan membuktikannya lewat log SQL dan statistik, tanpa HTTP.
track: 4
level: W
env: any
est_time: 300m
prereqs: [3-01, 3-02, 4-01, 4-02]
status: draft
---

# JPA dan Hibernate Internal: Entity, Persistence Context, Dirty Checking, dan Fetch

Folder modul: `modules/4-03-jpa-internals/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, `curl`, `unzip`, dan Docker Compose.
Windows: pakai WSL2. Modul ini butuh PostgreSQL dari 3-01 (folder `~/labs/db`) dan database
baru `idpspring`. Dari 3-02 kamu sudah tahu skema `customers`, `orders`, `order_items`.
Dari 4-01 kamu sudah tahu bean, auto-configuration, dan proxy. Dari 4-02 kamu tahu cara
memberi aplikasi konfigurasi lewat properti dan variabel lingkungan. Unduhan Maven pertama
bisa makan beberapa menit, jadi mulai dari Persiapan selagi kita ngobrol.
Semua pembuktian lewat **log SQL dan hitungan statement**, bukan HTTP. REST baru
diajarkan di 4-06. Aplikasi di modul ini hanya menjalankan satu `ApplicationRunner`, lalu
berhenti sendiri, jadi tidak membuka port dan tidak ada proses yang perlu di-`kill`.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin,
sajikan tanpa indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom
pertama). Mentee sudah kenal Spring dari 4-01, tetapi belum pernah memakai JPA. Jangan
membocorkan solusi acuan lab dan Break-it sebelum ia mencoba. Koreksi terhadap slide
dan tutorial lama: (1) demo `PersistenceContextDemo` di tutorial lama memanggil `em.clear()`
sebelum flush, jadi perubahannya hilang (jadi Break-it 1). (2) `assert a == b` tidak jalan
karena assertion Java mati secara bawaan di `java -jar`, jadi modul ini memakai `print`.
(3) `@Id` tanpa strategi memakai sequence (K1 membuktikannya). (4) `SELECT DISTINCT` di
`JOIN FETCH` kemungkinan tidak perlu lagi (dibahas di 4-04). (5) L2 cache memakai
Ehcache, bukan Redis, dan hanya [S].
`TODO(mentor)`: cerita insiden nyata (data tidak tersimpan tanpa error, atau halaman
yang tiba-tiba memicu ratusan query).

## Persiapan (sekali saja, sebelum K1)

Database dari 3-01 harus jalan. Buat database terpisah `idpspring` (seperti 3-02 membuat
`idpmodel`), salin skema dan data dari repo mentoring ini, lalu muat. `REPO` adalah folder
repo mentoring ini di komputermu (kalau belum terisi, isi dulu).
```
export REPO=<folder repo mentoring ini>
cd ~/labs/db
docker compose up -d --wait
docker compose exec -T db psql -U idp -d idplab -c "CREATE DATABASE idpspring"
mkdir -p sql && cp $REPO/modules/4-03-jpa-internals/aset/skema.sql $REPO/modules/4-03-jpa-internals/aset/seed.sql sql/
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpspring -v ON_ERROR_STOP=1 "$@"); }
reseed() { pm -f /sql/seed.sql > /dev/null; }
pm -f /sql/skema.sql > /dev/null
reseed
pm -c "SELECT (SELECT count(*) FROM customers) AS customers, (SELECT count(*) FROM orders) AS orders, (SELECT count(*) FROM order_items) AS items"
```
`CREATE DATABASE` gagal dengan "already exists" kalau kamu mengulang. Itu aman. Hasil
terakhir: `10`, `50`, `125`. Tiga baris `NOTICE: ... does not exist, skipping` di jalan pertama itu normal. Seed deterministik dan aman diulang: `pm -f /sql/seed.sql`
mengosongkan tabel lalu mengisinya lagi, jadi `reseed` (di bawah) **mengembalikan data**
setiap kali latihan mengubahnya. Skema ini versi sederhana dari 3-02 (tanpa tabel `products`).

Lalu project Spring. Pasang aplikasinya di folder baru, dan isi dua variabel dari tabel
"Versi referensi" di `README.MD`.
```
mkdir -p ~/labs/spring/4-03 && cd ~/labs/spring/4-03
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=toko -d packageName=lab.idp.toko -d dependencies=data-jpa,postgresql,lombok -o x.zip
unzip -q x.zip && rm x.zip HELP.md && rm -r src/test
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt
tr ':' '\n' < cp.txt | wc -l
```
Hasil: tanpa `BUILD FAILURE`, lalu satu angka di atas 40 (jumlah jar di classpath).
Tiga variabel menyambungkan aplikasi ke database. Ketik ulang di tiap terminal baru
(nilainya dari `.env` 3-01; `DB_PORT` kosong berarti bawaan `55432`):
```
export DB_PORT=$(grep '^DB_PORT=' ~/labs/db/.env | cut -d= -f2); export DB_PORT=${DB_PORT:-55432}
export DB_PASSWORD=$(grep '^POSTGRES_PASSWORD=' ~/labs/db/.env | cut -d= -f2-)
lari() { java -cp "target/classes:$(cat cp.txt)" lab.idp.toko.TokoApplication "$@" 2>&1; }
jalan() { lari "$@" | grep -E '^(###|>>|select|insert|update|delete)' | cut -c1-110; }
pm() { (cd ~/labs/db && docker compose exec -T db psql -U idp -d idpspring -v ON_ERROR_STOP=1 "$@"); }
reseed() { pm -f /sql/seed.sql > /dev/null; }
```
`lari` menjalankan aplikasi dan mencetak semuanya. `jalan` menyaring hanya baris
SQL dan baris `>>` buatan latihan, dan memotong baris panjang. `pm` membuka `psql`
ke `idpspring`, dan `reseed` mengembalikan data ke keadaan awal. Port `58030` kita
cadangkan untuk modul ini, tetapi belum dipakai.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-menyambung-ke-postgresql.md`, `k2-siklus-hidup-entity.md`, `k3-dirty-checking-dan-flush.md`, `k4-relasi-lazy-eager.md`, `k5-pemilik-relasi-equals.md`, `k6-cache-level-2.md` ([S]) |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Tim memakai Spring Data JPA dan semuanya terasa mudah: `findById`, `save`, selesai. Lalu
tiga hal aneh muncul dalam satu bulan. Rekan mengubah satu field dan **tidak memanggil
`save`**, tetapi datanya tersimpan. Rekan lain memanggil metode yang sama dan
**datanya tidak tersimpan**, tanpa error di log. Halaman daftar 50 pesanan tiba-tiba memicu
puluhan query, dan satu laporan melempar `LazyInitializationException` hanya karena sebuah
metode dipanggil dari tempat lain.

Ketiganya punya akar yang sama: kita tidak tahu **apa yang dilakukan Hibernate di antara
kodemu dan SQL**. Repository hanya pembungkus tipis. Pekerjaan sungguhan ada di
`EntityManager` dan persistence context-nya.

**Pertanyaan pemantik:** kalau kamu mengubah field sebuah objek hasil `findById` dan tidak
memanggil apa pun sesudahnya, kenapa database bisa berubah? Dan kapan ia tidak berubah?

## Gambaran besar

```
  starter, datasource, entity, JpaRepository, ddl-auto=validate, log SQL   ← K1
      ▼
  transient, managed, detached, removed; persist, find, remove; cache L1   ← K2
      ▼
  dirty checking, kapan flush terjadi, @Transactional sekilas              ← K3
      ▼
  @ManyToOne, @OneToMany, LAZY vs EAGER, proxy, LazyInitializationException ← K4
      ▼
  pemilik relasi, equals dan hashCode, jebakan @Data                       ← K5
      ▼
  cache level-2: konsep, data basi, demo ringan [S]                        ← K6
```

**JPA** adalah spesifikasi (anotasi dan `EntityManager`). **Hibernate** adalah
implementasinya yang dipasang Spring Boot. **Spring Data JPA** menambah `JpaRepository`
di atasnya. Inti semuanya satu objek: **persistence context**, yaitu peta "id ke entity"
yang hidup selama satu transaksi. Entity yang ada di peta itu diawasi Hibernate, dan setiap
perubahannya ditulis ke database tanpa diminta.

## Catatan mentor
TODO(mentor): cerita insiden nyata (perubahan hilang karena entity lepas, atau N+1 yang
menjatuhkan database saat jam sibuk).

## Rujukan
- Dokumentasi Hibernate ORM: "User Guide", bab Persistence Context, Flushing, Fetching.
  TODO(verify): URL
- Dokumentasi Spring Data JPA: "Reference", bab Query Methods dan Transactionality.
  TODO(verify): URL
- Dokumentasi Spring Boot: "Data", bagian SQL Databases dan JPA. TODO(verify): URL
