---
id: 6-05
title: "Scheduler yang Aman di Produksi"
summary: Menjalankan job terjadwal dengan jadwal dan zona waktu yang jelas, tidak saling menahan, tidak ganda saat aplikasi punya banyak instance, dan aman diulang setelah mati di tengah jalan.
track: 6
level: W
env: any
est_time: 270m
prereqs: [4-08, 6-02]
status: draft
---

# Scheduler yang Aman di Produksi

Folder modul: `modules/6-05-scheduler/`. Setiap berkas maksimal 200 baris.
Versi Java, Spring Boot, dan PostgreSQL mengikuti tabel "Versi referensi" di `README.MD`.
Versi ShedLock ada di `aset/versi.env`.

**Lingkungan:** `env: any`. Laptop atau VPS dengan JDK, Docker plus Compose, `curl`, `unzip`, dan
`bash` (semua blok dijalankan di `bash`). Windows: pakai WSL2. Sediakan kurang lebih 1 GB RAM
kosong. Lab memakai port `56615` (database). Aplikasinya tidak membuka port HTTP. Project Compose
bernama `idp-lab-6-05`. Unduhan Maven pertama bisa makan beberapa menit.

**Catatan untuk agen:** blok kode ditulis menjorok. Saat menyuruh mentee menyalin, sajikan tanpa
indentasi, terutama blok `cat > ... <<'EOF'` (penutup `EOF` di kolom pertama). Jangan membocorkan
solusi lab dan Break-it sebelum ia mencoba. `TODO(mentor)`: cerita insiden nyata.

## Persiapan (sekali saja, sebelum K1)

`REPO` adalah folder repo mentoring ini. Isi variabel versi dari tabel README. `PG_TAG` cukup
versi mayor. Ganti password contoh dengan buatanmu (huruf, angka, dan tanda `-` saja).

```
export REPO=<folder repo mentoring ini>
export A=$REPO/modules/6-05-scheduler/aset
mkdir -p ~/labs/spring/6-05 && cd ~/labs/spring/6-05
export BOOT_VERSION=<isi dari README>
export JAVA_VERSION=<isi dari README>
export PG_TAG=<isi dari README>
curl -s https://start.spring.io/starter.zip -d type=maven-project -d language=java -d bootVersion=$BOOT_VERSION -d javaVersion=$JAVA_VERSION -d groupId=lab.idp -d artifactId=jadwal -d packageName=lab.idp.jadwal -d dependencies=jdbc,postgresql -o x.zip
unzip -q x.zip && rm x.zip HELP.md src/test/java/lab/idp/jadwal/JadwalApplicationTests.java
cp $A/awal/java/*.java src/main/java/lab/idp/jadwal/
cp $A/awal/application.properties src/main/resources/
cp $A/awal/compose.yaml .
printf 'PG_TAG=%s\nPOSTGRES_PASSWORD=%s\n' $PG_TAG rahasia-lab-605 > .env
sh $A/tambah-shedlock.sh
./mvnw -q -DskipTests compile
./mvnw -q dependency:build-classpath -Dmdep.outputFile=cp.txt -DincludeScope=runtime
docker compose up -d --wait
docker compose exec -T db psql -v ON_ERROR_STOP=1 -q -U idp -d idpspring < $A/awal/schema.sql
docker compose exec -T db psql -v ON_ERROR_STOP=1 -q -U idp -d idpspring < $A/seed.sql
```
Variabel dan fungsi bantu. **Ketik ulang di tiap terminal baru** (`REPO` juga):
```
cd ~/labs/spring/6-05
export A=$REPO/modules/6-05-scheduler/aset
export DB_PASSWORD=$(sed -n 's/^POSTGRES_PASSWORD=//p' .env)
sql() { docker compose exec -T db psql -v ON_ERROR_STOP=1 -U idp -d idpspring "$@"; }
susun() { ./mvnw -q -DskipTests clean compile; }
mulai() { # mulai <nama> [argumen...]  -> log di <nama>.log
  local n=$1; shift
  java -Xmx192m -cp "target/classes:$(cat cp.txt)" lab.idp.jadwal.JadwalApplication --app.instance=$n "$@" > $n.log 2>&1 &
  AKHIR=$!; PIDS="$PIDS $AKHIR"
}
mati() { [ -n "$PIDS" ] && kill $PIDS 2>/dev/null; wait $PIDS 2>/dev/null; PIDS=; }
jalan() { # jalan <detik> [argumen...]  -> nyala <detik> sesudah siap, lalu mati. Log di app.log
  local d=$1; shift
  mati; susun || return 1; : > app.log; mulai app "$@"
  for i in $(seq 120); do grep -qE 'Started |FAILED TO START' app.log && break; sleep 0.5; done
  sleep $d; mati
}
```
`mati` hanya menghentikan proses yang dinyalakan `mulai` di terminal ini.
Cek cepat: `sql -Atc 'SELECT count(*) FROM orders'` mencetak `300`.

## Peta berkas (muat sesuai langkah sesi)

| Langkah | Berkas |
|---|---|
| 1 Masalah, 2 Gambaran besar | bagian di bawah ini |
| 3 Loop konsep | `k1-jadwal-tetap.md`, `k2-cron-dan-zona.md`, `k3-pool-scheduler.md`, `k4-exception-dan-tumpang-tindih.md`, `k5-banyak-instance.md`, `k6-idempotency.md` |
| 4 Tugas mandiri | `lab.md` |
| 5 Break-it | `break-it.md` |
| 6 Review hasil | `review.md` |
| 7 Debrief | `debrief.md` |

## Masalah

Order yang tidak dibayar harus batal otomatis dan stoknya kembali. Di laptop, satu job terjadwal
kelihatan cukup. Di produksi muncul keluhan: angka stok tidak cocok dengan gudang, dan suatu pagi
order lama menumpuk belum batal padahal tidak ada error di log.

**Pertanyaan pemantik:** kalau tidak ada request dan tidak ada yang menunggu hasilnya, siapa yang
tahu job ini tidak jalan, jalan dua kali, atau mati di tengah?

## Gambaran besar

```
  jadwal (K1, K2) ─► thread scheduler (K3) ─► job ─► gagal / lambat? (K4)
                                               │
  instance A ─┐                                ▼
  instance B ─┴─► kunci di database (K5) ─► ubah data dengan aman diulang (K6)
```

## Catatan mentor
TODO(mentor): cerita insiden nyata (job ganda, atau job yang diam).

## Rujukan
- Dokumentasi Spring Framework, "Task Execution and Scheduling". TODO(verify): URL
- README ShedLock: https://github.com/lukas-krecan/ShedLock
