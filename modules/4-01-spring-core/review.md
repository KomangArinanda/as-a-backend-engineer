# Review hasil

Dijalankan pada folder `~/labs/spring/4-01` (laptop atau VPS). Perintah pemeriksaan hanya
membaca. Blok "Jalankan" menjalankan aplikasi lab sebentar di port `58010` lalu
menghentikannya, dan tidak mengubah apa pun di luar folder itu. Keadaan akhir lab
(langkah 7 dan 8 selesai, semua kerusakan sudah diperbaiki) harus sudah tercapai.

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/4-01
./mvnw -q -DskipTests package
java -jar target/notifikasi-*-SNAPSHOT.jar --server.port=58010 > run.log 2>&1 &
echo $! > run.pid
for i in $(seq 60); do grep -qE 'Started |FAILED TO START' run.log && break; sleep 1; done
curl -s "localhost:58010/kirim?kanal=email&pesan=halo"; echo
curl -s "localhost:58010/kirim?kanal=sms&pesan=halo"; echo
curl -s -w ' [%{http_code}]' "localhost:58010/kirim?kanal=wa&pesan=halo"; echo
kill $(cat run.pid); sleep 3
```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls src/main/java/lab/idp/notifikasi/{PengirimPesan,PengirimEmail,PengirimSms,LayananNotifikasi,PencatatSiklus,KonfigurasiWaktu,NotifikasiController}.java CATATAN.md` | Delapan nama tercetak, tanpa `No such file` |
| Tanpa `@Autowired` | `grep -rl '@Autowired' src/main/java/lab/idp/notifikasi \| wc -l \| tr -d ' '` | `0` |
| Field `final` (constructor injection) | `javap -p -cp target/classes lab.idp.notifikasi.LayananNotifikasi \| grep -c 'private final'` | `1` atau lebih |
| Konstruktor menerima Map | `javap -p -cp target/classes lab.idp.notifikasi.LayananNotifikasi \| grep -c 'LayananNotifikasi(java.util.Map'` | `1` |
| Stereotype terpasang | `grep -lE '@Service\|@Component\|@RestController' src/main/java/lab/idp/notifikasi/*.java \| wc -l \| tr -d ' '` | `5` atau lebih |
| `@Configuration` dengan `@Bean` | `grep -l '@Bean' src/main/java/lab/idp/notifikasi/*.java \| xargs grep -l '@Configuration'` | `.../KonfigurasiWaktu.java` |
| Kanal `email` | (keluaran `curl` pertama) | `EMAIL terkirim: halo (jam ` diikuti `HH:MM:SS)` |
| Kanal `sms` | (keluaran `curl` kedua) | `SMS terkirim: halo (jam ` diikuti `HH:MM:SS)` |
| Kanal asing ditolak jelas | (keluaran `curl` ketiga) | `kanal tidak dikenal: 'wa', pilihan: [` daftar kanal (`email`, `sms`, dan `whatsapp` bila kelas langkah 8B kamu biarkan) lalu `] [400]` |
| Log: PostConstruct lalu PreDestroy | `grep -o 'SIKLUS: [A-Za-z]*' run.log` | Dua baris: `SIKLUS: PostConstruct`, lalu `SIKLUS: PreDestroy` |
| Berhenti dengan rapi | `grep -c 'Commencing graceful shutdown' run.log` | `1` |
| Tidak ada tanda gagal start | `grep -c 'APPLICATION FAILED TO START' run.log` | `0` |
| CATATAN.md 5 sampai 8 baris | `awk 'END{print (NR>=5 && NR<=8) ? "ok" : "baris=" NR}' CATATAN.md` | `ok` |
| CATATAN.md mencakup tiga pesan | `grep -ciE 'qualifier\|primary' CATATAN.md; grep -ciE 'siklus\|melingkar\|cycle' CATATAN.md; grep -ciE 'stereotype\|@service\|tidak ditemukan\|could not be found' CATATAN.md` | Tiga angka, tiap-tiapnya `1` atau lebih |
| Tidak memakai jalan pintas siklus | `grep -rcE '@Lazy\|allow-circular' src/main/java src/main/resources \| grep -v ':0'` | Tidak ada baris |
| Port bebas | `lsof -ti tcp:58010 \| wc -l \| tr -d ' '` | `0` |
| Tidak ada proses milik lab | `pgrep -f 'notifikasi-.*SNAPSHOT.jar' \| wc -l \| tr -d ' '` | `0` |

Kalau `lsof` tidak ada di VPS: `ss -ltn | grep -c ':58010 '` (hasil `0`). Tabel pada
langkah Lombok (10) lolos dengan salah satu bentuk: konstruktor tulisan tangan atau
`@RequiredArgsConstructor`, dua-duanya menghasilkan konstruktor di `javap`.
