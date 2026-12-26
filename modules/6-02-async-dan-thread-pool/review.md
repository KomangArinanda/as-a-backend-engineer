# Review hasil

Dijalankan pada folder `~/labs/spring/6-02` (laptop atau VPS). Semua perintah **hanya membaca**
kode dan keluaran yang sudah kamu simpan. Keadaan akhir lab: tugas mandiri selesai (langkah 6
sudah jalan), Break-it belum atau sudah dipulihkan. `S=src/main/java/lab/idp/notif`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Cepat dan proxy | `grep -cE '^(cepat\|massal) .*cepat=ya' sesudah.txt` | `2` |
| Nama executor | `grep -rhE '@Async\("notifikasiExecutor"\)' $S \| wc -l \| tr -d ' '` | minimal `1` |
| Ukuran pool | `grep '^pool' sesudah.txt` | `core=2 max=4` |
| Antrean dibatasi | `grep -rhE 'setQueueCapacity\(10\)' $S \| wc -l \| tr -d ' '` | minimal `1` |
| Rejection policy | `grep -rl 'CallerRunsPolicy' $S \| wc -l \| tr -d ' '` | minimal `1` |
| Gagal terlihat | `grep '^gagal' sesudah.txt` | `log-error=1` |
| MDC terbawa | `grep -rl 'TaskDecorator' $S \| wc -l \| tr -d ' '` | minimal `1` |
| Tidak kehilangan tugas | `grep '^shutdown' sesudah.txt` | `diterima=54 terkirim=54 tanpa-traceId=0` |
| Dua setelan shutdown | `grep -rhE 'setWaitForTasksToCompleteOnShutdown\(true\)\|setAwaitTermination' $S \| wc -l \| tr -d ' '` | minimal `2` |
| Pengirim tidak diubah | `diff $A/awal/notifikasi/PengirimEmail.java $S/notifikasi/PengirimEmail.java && echo sama` | `sama` |
| Folder latihan bersih | `ls $S \| grep -c latihan` | `0` |
| Dokumen | `grep -cE '^## (Hasil\|Sizing\|Batas)' NOTIFIKASI.md` | `3` |

Reviewer juga membaca kode dan bertanya: apa yang dilakukan `finally` di dekoratormu dan kenapa;
apa yang terjadi saat antrean penuh; dari mana angka batas tunggu shutdown; dan tugas mana yang
masih bisa hilang.
