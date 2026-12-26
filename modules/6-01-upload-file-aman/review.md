# Review hasil

Dijalankan pada folder `~/labs/spring/6-01` (laptop atau VPS). Perintah **hanya membaca** kode dan
berkas, dan mengirim permintaan yang memang ditolak (`uji.sh` hanya berisi kasus gagal; ia menulis
contoh ke `contoh/`, dan kalau implementasinya salah sebagian bisa tersimpan: itu temuan). Keadaan
akhir lab: tugas mandiri selesai, Break-it belum atau sudah dipulihkan. Mentee menjalankan `nyala`
dulu. `S=src/main/java/lab/idp/berkas`, `ID=$(ls -S data/upload | head -1)`,
`H() { curl -s -D - -o /dev/null localhost:$APP_PORT/api/v1/files/$ID; }`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Semua penolakan | `sh $A/uji.sh \| grep -c 'problem+json'` | `13` |
| Tidak ada yang lolos | `sh $A/uji.sh \| grep -cE ' (200\|201\|500)'` | `0` |
| Tipe ditolak | `sh $A/uji.sh \| grep -c ' 415 '` | `4` |
| Input buruk | `sh $A/uji.sh \| grep -c ' 400 '` | `7` |
| Batas ukuran | `grep -c 'spring.servlet.multipart.max' src/main/resources/application.properties` | `2` |
| Tanpa muat ke memori | `grep -rnE 'getBytes\(\)\|readAllBytes' $S` | Tidak ada baris |
| Tipe dari isi saja | `grep -rn 'getContentType' $S` | Tidak ada baris |
| Nama di disk buatan server | `ls data/upload \| grep -vcE '^[0-9a-f-]{36}$'` | `0` |
| Tidak disajikan statis | `grep -rnE 'addResourceHandler\|static-locations' $S src/main/resources; ls src/main/resources/static 2>/dev/null` | Tidak ada baris |
| Tidak ada berkas nyasar | `ls bocor.png application.properties 2>/dev/null \| wc -l \| tr -d ' '` | `0` |
| Header unduh | `H \| grep -ciE '^(content-disposition: attachment\|x-content-type-options: nosniff)'` | `2` |
| Domain bebas HTTP | `grep -rn 'HttpStatus' $S/arsip` | Tidak ada baris |
| Satu pintu error | `grep -rl 'ControllerAdvice' $S \| wc -l \| tr -d ' '` | `1` |
| Matriks ancaman | `grep -cE '^## (Matriks\|Desain streaming\|Yang belum ditangani)' ANCAMAN.md` | `3` |
| Isi matriks | `grep -c '^\|' ANCAMAN.md` | `8` atau lebih (judul, garis, 6 ancaman) |

Sesudah review, `mati`. Reviewer juga membaca service penyimpanan dan bertanya: urutan pemeriksaan
apa yang terjadi sebelum byte pertama ditulis ke `data/`, apa yang tertinggal kalau penulisan
metadata gagal di tengah, dan siapa yang boleh mengunduh berkas orang lain.
