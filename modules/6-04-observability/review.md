# Review hasil

Dijalankan pada folder `~/labs/spring/6-04` (laptop atau VPS). Semua perintah **hanya membaca**
kode dan keluaran yang sudah kamu simpan. Keadaan akhir lab: tugas mandiri selesai (langkah 6
sudah jalan), Break-it belum atau sudah dipulihkan. `S=src/main/java/lab/idp/pesanan`,
`R=src/main/resources`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Endpoint dibatasi | `grep '^endpoint' sesudah.txt` | `terbuka=health,metrics env=404 heapdump=404` |
| Liveness bebas database | `grep '^db-macet' sesudah.txt` | `liveness=200 readiness=503` |
| Healthcheck Compose | `grep '^compose' sesudah.txt` | `healthcheck=health/readiness status=healthy` |
| traceId request | `grep '^trace' sesudah.txt` | `header-balik=ya`, `log-sukses` minimal `1`, `id-jahat-diganti=ya` |
| traceId error | `grep '^error' sesudah.txt` | `tanpa-traceId=0`, `dengan-traceId` minimal `1` |
| MDC dibersihkan | `grep -rhE 'MDC\.(remove\|clear\|putCloseable)' $S \| wc -l \| tr -d ' '` | minimal `1` |
| Log aman | `grep '^log' sesudah.txt` | `json=ya rahasia=0` |
| Metrik bisnis | `grep '^metrik' sesudah.txt` | `dibuat=+3 tag=metode timer=+3` |
| Deploy aman | `grep '^deploy' sesudah.txt` | `status=201` |
| Folder latihan bersih | `ls $S \| grep -c latihan` | `0` |
| Sisa Break-it | `ls compose.override.yaml 2>/dev/null \| grep -c .` | `0` |
| Tanpa rahasia di kode | `grep -cE '^spring.datasource.password' $R/application.properties` | `0` |
| Dokumen | `grep -cE '^## (Hasil\|Review\|Alert)' OBSERVABILITY.md` | `3` |

Reviewer juga membaca kode dan bertanya: apa yang terjadi pada `traceId` kalau controller melempar
exception; kenapa tag `metode` aman; dan temuan mana di `compose-buruk.yaml` yang paling berbahaya.

Kunci reviewer untuk `compose-buruk.yaml` (jangan diperlihatkan dulu): password di berkas; semua
endpoint dan nilai `env` terbuka di port yang dipublish ke semua interface; probe memeriksa
database lalu mematikan proses; `retries: 1` tanpa `start_period`; `sh -c` sebagai PID 1 sehingga
`SIGTERM` tidak sampai ke aplikasi; `stop_grace_period` 1 detik; `-Xmx` lebih besar dari
`mem_limit`; tag `latest`.
