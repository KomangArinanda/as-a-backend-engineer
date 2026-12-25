# Review hasil

Dijalankan pada folder `~/labs/spring/4-06` (laptop atau VPS). Semua perintah **hanya membaca**
(kode, hasil `GET`, dan database). Keadaan akhir lab: tugas mandiri selesai, Break-it belum atau
sudah dipulihkan. Sebelum review, mentee menjalankan `nyala` **lalu** `./mvnw -q test` (tanpa
`clean`). `pm` dan `api` dari Persiapan harus terdefinisi.
`S=src/main/java/lab/idp/toko`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Enam package | `ls $S` | memuat `controller dto entity mapper repository service` |
| Controller bersih | `grep -rlE 'lab\.idp\.toko\.(entity\|repository)' $S/controller \| wc -l \| tr -d ' '` | `0` |
| Service tidak kenal web request/respons | `grep -rE 'ResponseEntity\|HttpServlet\|lab\.idp\.toko\.controller' $S/service` | Tidak ada baris |
| Transaksi di service | `grep -rl '@Transactional' $S/controller \| wc -l \| tr -d ' '` | `0` |
| Tanpa tambalan | `grep -rE 'JsonIgnore\|FetchType.EAGER\|open-in-view=true' src/main` | Tidak ada baris |
| Mapper dibangkitkan | `ls target/generated-sources/annotations/lab/idp/toko/mapper` | `OrderMapperImpl.java` |
| Mapper ketat | `grep -c 'ReportingPolicy.ERROR' $S/mapper/OrderMapper.java` | `1` |
| Detail tanpa field internal | `api /api/v1/orders/1 \| grep -cE 'internalNote\|email'` | `0` |
| Daftar tanpa item | `api '/api/v1/orders?size=50' \| grep -c '"items"'` | `0` |
| Bentuk halaman stabil | `api '/api/v1/orders?size=1' \| grep -oE '"(page\|size\|totalElements\|totalPages)"' \| wc -l \| tr -d ' '` | `4` |
| `404` untuk yang tidak ada | `api /api/v1/orders/999999 \| tail -1` | `status 404` |
| Aturan bisnis utuh | `pm -tAc "SELECT count(*) FROM orders WHERE total_amount > 1000000"` | `0` |
| Total konsisten | `pm -tAc "SELECT count(*) FROM orders o WHERE o.total_amount <> (SELECT sum(quantity*unit_price) FROM order_items i WHERE i.order_id=o.id)"` | `0` |
| ArchUnit hijau (hasil terakhir) | `cat target/surefire-reports/*ArsitekturTest.txt \| grep -o 'Tests run: 3, Failures: 0, Errors: 0'` | satu baris |
| `LAYER.md` | `grep -cE '^## (Kenapa DTO\|Yang tidak dijaga ArchUnit)' LAYER.md` | `2` |

Baris "ArchUnit hijau" membaca laporan tes terakhir; `nyala` menghapusnya (`clean`), jadi kalau
berkasnya tidak ada, minta mentee menjalankan `./mvnw -q test` lagi. Sesudah review, `mati`. Reviewer juga membaca `OrderService`: tanyakan di mana
transaksi mulai dan selesai, dan kenapa pemetaan terjadi di dalamnya.
