# Review hasil

Dijalankan pada folder `~/labs/spring/6-06` (laptop atau VPS). Semua perintah **hanya membaca** kode
dan keluaran yang sudah kamu simpan. Keadaan akhir lab: tugas mandiri selesai (langkah 6 sudah jalan).
`S=src/main/java/lab/idp/bayar`, `R=src/main/resources`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Tidak menagih ulang | `grep '^normal' sesudah.txt` | `tagihan=1 panggilan=1` |
| Error dipetakan | `grep '^ditolak' sesudah.txt` | `status=422 panggilan=1` |
| Timeout terpasang | `grep -rhE 'connect-timeout\|read-timeout\|ConnectTimeout\|ReadTimeout' $R $S \| wc -l \| tr -d ' '` | minimal `2` |
| Gateway diam | `grep '^macet' sesudah.txt` | `status=202 cepat=ya ping=200` |
| Retry | `grep '^gangguan' sesudah.txt` | `status=200 panggilan=2 tagihan=1` |
| Idempotency key | `grep '^jawaban-hilang' sesudah.txt; grep '^pulih' sesudah.txt` | keduanya `tagihan=1` |
| Circuit breaker | `grep '^mati' sesudah.txt; grep '^sembuh' sesudah.txt` | `sirkuit=terbuka`, `status=200` |
| [S] Bulkhead | `grep '^banjir' sesudah.txt` | `serentak-maks-8=ya` |
| [S] Di luar transaksi | `grep -o 'db=[0-9]*' sesudah.txt` | `db=200` |
| Folder latihan bersih | `ls $S \| grep -c latihan` | `0` |
| Tanpa rahasia di kode | `grep -c '^spring.datasource.password' $R/application.properties` | `0` |
| Dokumen | `grep -cE '^## (Hasil\|Angka\|PENDING)' RESILIENCE.md` | `3` |

Reviewer juga membaca kode dan bertanya: di mana key dibuat dan kapan disimpan; exception apa saja
yang di-retry dan dihitung breaker; dan berapa waktu terburuk satu request bayar.
