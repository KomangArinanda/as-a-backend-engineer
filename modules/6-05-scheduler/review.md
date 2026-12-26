# Review hasil

Dijalankan pada folder `~/labs/spring/6-05` (laptop atau VPS). Semua perintah **hanya membaca**
kode dan keluaran yang sudah kamu simpan. Keadaan akhir lab: tugas mandiri selesai (langkah 6
sudah jalan), Break-it belum atau sudah dipulihkan. `S=src/main/java/lab/idp/jadwal`,
`R=src/main/resources`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Aman dua instance | `grep '^dua' sesudah.txt` | `batal=200 stok-kembali=200 notif=200 ganda=0` |
| Hanya yang kedaluwarsa | `grep '^lain' sesudah.txt` | `belum-kedaluwarsa=50 paid=50` |
| Kunci dipakai | `grep '^kunci' sesudah.txt` | `dipegang-saat-job=ya` |
| Aman tanpa kunci | `grep '^tumpang' sesudah.txt` | `ganda=0 pelaku=2` |
| Mati di tengah | `grep '^mati' sesudah.txt` | `sebagian=ya konsisten=ya` |
| Aman diulang | `grep '^ulang' sesudah.txt` | `notif=200 ganda=0` |
| Jadwal dari properti | `grep -rl 'fixedDelayString' $S \| wc -l \| tr -d ' '` | minimal `1` |
| Jam database | `grep -rl 'usingDbTime' $S \| wc -l \| tr -d ' '` | minimal `1` |
| Batas kunci | `grep -rhE 'lockAt(Most\|Least)For' $S \| wc -l \| tr -d ' '` | minimal `2` |
| Batas transaksi | `grep -rlE '@Transactional\|TransactionTemplate' $S \| wc -l \| tr -d ' '` | minimal `1` |
| Starter tidak diubah | `diff $A/awal/java/Jeda.java $S/Jeda.java && diff $A/awal/java/Detak.java $S/Detak.java && echo sama` | `sama` |
| Pool belum disetel | `grep -c 'scheduling.pool' $R/application.properties` | `0` |
| Folder latihan bersih | `ls $S \| grep -c latihan` | `0` |
| Sisa Break-it | `ls $S \| grep -cE 'PengingatJob\|LaporanJob'` | `0` |
| Dokumen | `grep -cE '^## (Hasil\|Angka\|Batas)' JADWAL.md` | `3` |

Reviewer juga membaca kode dan bertanya: di baris mana transaksinya mulai dan selesai; apa yang
terjadi kalau satu order selalu gagal; kenapa syarat ada di `UPDATE`, bukan hanya di `SELECT`; dan
bagaimana ia tahu job ini berhenti jalan. Kalau memakai `@Transactional`, cek bahwa panggilannya
lewat proxy (4-08).
