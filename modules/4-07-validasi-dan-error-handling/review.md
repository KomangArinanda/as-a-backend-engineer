# Review hasil

Dijalankan pada folder `~/labs/spring/4-07` (laptop atau VPS). Semua perintah **hanya membaca**:
kode, database, dan permintaan yang memang ditolak (`uji.sh` hanya berisi kasus gagal; kalau
implementasinya salah, sebagian bisa menulis data, dan itu temuan). Keadaan akhir lab: tugas
mandiri selesai, Break-it belum atau sudah dipulihkan. Mentee menjalankan `nyala` dulu; `pm` dan
`api` dari Persiapan harus terdefinisi. `S=src/main/java/lab/idp/toko`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Semua body divalidasi | `grep -rn '@RequestBody' $S \| grep -vc '@Valid'` | `0` |
| Tanpa jalur lama | `grep -rl '@Validated' $S/controller \| wc -l \| tr -d ' '` | `0` |
| Dua constraint sendiri | `grep -rl '@Constraint' $S/validasi \| wc -l \| tr -d ' '` | `2` |
| Satu pintu error | `grep -rl 'ControllerAdvice' $S \| wc -l \| tr -d ' '` | `1` |
| Class dasar dipakai | `grep -rhc 'extends ResponseEntityExceptionHandler' $S/web` | `1` |
| Domain bebas HTTP | `grep -rE 'ResponseStatus\|HttpStatus' $S/service` | Tidak ada baris |
| Seragam (16 kasus) | `sh $A/uji.sh \| grep -c 'problem+json'` | `16` |
| Tidak ada `500`/`200` | `sh $A/uji.sh \| grep -cE ' (500\|200\|201) '` | `0` |
| Jumlah status 400 | `sh $A/uji.sh \| grep -c ' 400 '` | `11` |
| Jumlah 422 dan 409 | `sh $A/uji.sh \| grep -cE ' (422\|409) '` | `2` |
| Rincian per field | `sh $A/uji.sh \| grep '^field-buruk'` | empat field, termasuk `items[0].quantity` |
| Tanpa bocoran | `api '/api/v1/orders?sort=tidakAda' \| grep -ciE 'exception\|lab\.idp\|select'` | `0` |
| Data bersih | `pm -tAc "SELECT count(*) FROM order_items WHERE unit_price <= 0 OR btrim(product_name) = ''"` | `0` |
| Batas order utuh | `pm -tAc "SELECT count(*) FROM orders WHERE total_amount > 1000000"` | `0` |
| Dokumen error | `grep -cE '^## (Kenapa tidak bocor\|Perubahan yang mematahkan klien)' ERROR.md` | `2` |

Sesudah review, `mati`. Reviewer juga membaca `ApiExceptionHandler` dan bertanya: di mana
exception asli dicatat untuk `500`, apa yang diterima klien, dan kenapa transisi status tidak
diperiksa oleh validator.
