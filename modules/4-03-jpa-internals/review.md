# Review hasil

Dijalankan pada folder `~/labs/spring/4-03` (laptop atau VPS). Perintah pemeriksaan hanya
membaca. Blok "Jalankan" menjalankan runner lab sekali: semua skenarionya di-rollback, jadi
tidak mengubah data, dan aplikasi berhenti sendiri. Keadaan akhir lab (tugas mandiri selesai,
`reseed` sudah dijalankan, Break-it dipulihkan) harus sudah tercapai. `jalan`, `lari`, dan `pm`
dari Persiapan harus terdefinisi.

## Jalankan (sekali, sebelum tabel)
```
cd ~/labs/spring/4-03
./mvnw -q -DskipTests compile
lari --latihan=lab > lab.log
grep -E '^>> S[1-6]|total baru' lab.log
```

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls src/main/java/lab/idp/toko/{Customer,Order,OrderItem,CustomerRepository,OrderRepository}.java src/main/java/lab/idp/toko/latihan/{LabRunner,Sql}.java HIBERNATE.md` | Delapan nama tercetak, tanpa `No such file` |
| Skema hanya divalidasi | `grep -c 'ddl-auto=validate' src/main/resources/application.properties` | `1` |
| Tanpa jalan pintas | `grep -rcE 'ddl-auto=(update\|create)\|open-in-view' src/main/resources \| grep -v ':0$'` | Tidak ada baris |
| Rahasia lewat variabel | `grep -cE 'password=[^$]' src/main/resources/application.properties` | `0` |
| Pemilik relasi jelas | `grep -c 'mappedBy' src/main/java/lab/idp/toko/Order.java` | `1` |
| Tanpa EAGER | `grep -rc 'FetchType.EAGER' src/main/java \| grep -v ':0$'` | Tidak ada baris |
| Tanpa `@Data` di entity | `grep -lE '@Data' src/main/java/lab/idp/toko/*.java \| wc -l \| tr -d ' '` | `0` |
| Method domain, tanpa setter baru | `grep -cE 'void (bayar\|hitungUlangTotal)\(' src/main/java/lab/idp/toko/Order.java; grep -c 'public void set' src/main/java/lab/idp/toko/Order.java` | `2` lalu `0` |
| Query turunan | `grep -c 'findByCustomerEmail' src/main/java/lab/idp/toko/OrderRepository.java` | `1` |
| S1: L1 cache | (`>> S1` dari blok Jalankan) | `>> S1 find dua kali \| SQL=1` |
| S2: dirty checking | (`>> S2`) | `>> S2 bayar tanpa save \| SQL=2` |
| S3: cascade, lazy, update | (`>> S3`, `total baru`) | `>> S3 tambah item dan hitung ulang total \| SQL=4`, dan `total baru: 98500` (boleh `98500.00`) |
| S4: N+1 | (`>> S4`) | `>> S4 nama customer lima order pertama \| SQL=6` |
| S5: query lewat relasi | (`>> S5`) | `>> S5 query turunan lewat relasi \| SQL=1` |
| S6: entity lepas | (`>> S6`) | `>> S6 LazyInitializationException` |
| Data kembali ke seed | `pm -tA -c "SELECT (SELECT count(*) FROM order_items), (SELECT sum(total_amount) FROM orders), (SELECT status FROM orders WHERE id = 1), (SELECT full_name FROM customers WHERE id = 1)"` | `125\|4768000.00\|PENDING\|Pelanggan 1` |
| Tanpa sisa data uji | `pm -tA -c "SELECT count(*) FROM customers WHERE email LIKE 'set@%' OR email LIKE 'baru@%'"` | `0` |
| HIBERNATE.md: dua tabel | `grep -cE '^\|' HIBERNATE.md` | `13` atau lebih |
| HIBERNATE.md: konsep disebut | `for k in 'level-1\|L1\|persistence context' 'dirty' 'N\+1' 'proxy\|lazy'; do grep -ciE "$k" HIBERNATE.md; done` | Empat angka, tiap-tiapnya `1` atau lebih |
| Tidak ada proses milik lab | `pgrep -f '[l]ab.idp.toko.TokoApplication' \| wc -l \| tr -d ' '` | `0` |

Hitungan `SQL=` adalah **statement yang disiapkan Hibernate**. Nilainya deterministik pada
data seed, jadi boleh persis. Perbedaan satu angka biasanya berarti `flush` tidak dipanggil
sebelum hitungan dibaca (S2, S3) atau runner tidak memakai transaksi yang sama (S1).
