# Review hasil

Dijalankan pada folder `~/labs/spring/6-03` (laptop atau VPS). Semua perintah **hanya membaca**
kode, keluaran tersimpan, dan permintaan `GET`. Keadaan akhir lab: tugas mandiri selesai, Break-it
belum atau sudah dipulihkan. Mentee menjalankan `nyala` dulu. `S=src/main/java/lab/idp/toko`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Matriks uji | `grep -c 'problem' sesudah.txt` | `11` |
| Order orang lain | `grep '^milik-orang-lain' sesudah.txt` | `404 problem` |
| Pemilik dari token | `grep -E '^(buat-pemilik\|daftar-user-A)' sesudah.txt \| awk '{print $2}' \| tr '\n' ' '` | `1 1` |
| Resource server | `grep -rl 'oauth2ResourceServer' $S \| wc -l \| tr -d ' '` | `1` |
| Method security | `grep -rl '@EnableMethodSecurity' $S \| wc -l \| tr -d ' '` | `1` |
| Satu chain | `grep -rhE '^ *SecurityFilterChain ' $S \| wc -l \| tr -d ' '` | `1` |
| Rahasia tidak di kode | `grep -rF "$JWT_SECRET" src \| wc -l \| tr -d ' '` | `0` |
| Rahasia dari env | `grep -c 'app.jwt.secret=${JWT_SECRET}' src/main/resources/application.properties` | `1` |
| Token sah | `api /api/v1/orders/101 -H "$(pakai $(token 1))" \| tail -1` | `status 200` |
| Token lewat | `api /api/v1/orders/101 -H "$(pakai $(UMUR=-300 token 1))" \| tail -1` | `status 401` |
| Folder latihan bersih | `ls $S \| grep -c latihan` | `0` |
| Temuan tinjauan | `grep -cE '^\\| *[0-9]+ ' TINJAUAN.md` | minimal `8` |

Sesudah review, `mati`. Reviewer juga membaca `SecurityConfig` dan bertanya: di mana `aud`
diperiksa, kenapa CSRF boleh mati, dan apa yang terjadi pada token sesudah logout.

## Kunci tinjauan (jangan tunjukkan sebelum mentee selesai)
Temuan yang dihitung, satu per akar masalah:

1. Rahasia tertulis di kode.
2. Rahasia lemah dan pendek.
3. `alg` `none` diterima: isi header ditentukan penyerang.
4. Header `X-Debug` melewati signature salah.
5. `exp` tidak diperiksa.
6. `iss` dan `aud` tidak diperiksa.
7. Exception apa pun membuat request dianggap `ROLE_USER` (fail open).
8. Parameter `role` menambah peran sesuka pemanggil.
9. Token diterima dari query parameter.
10. Token utuh ditulis ke log.
11. Signature yang benar ditulis ke log.
12. Pesan `sendError` memuat isi payload (tampil ke klien bila pesan error diaktifkan).
13. Signature dibandingkan dengan `equals`, bukan perbandingan waktu konstan.
14. Payload dibaca dengan regex, bukan parser JSON.

Lulus kalau menemukan minimal 8, termasuk nomor 3, 4, 7, dan 8.
