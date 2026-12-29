# Review hasil

Dijalankan pada `~/labs/track8/8-03` sesudah tugas mandiri selesai. Semua perintah **hanya membaca**
berkas yang sudah disimpan.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Dasar REST | `grep '^rest' sesudah.txt` | `panggilan=5` |
| gRPC satu panggilan | `grep '^grpc' sesudah.txt` | `status=0 isi=lengkap lebih-kecil=ya` |
| GraphQL satu panggilan | `grep '^graphql' sesudah.txt` | `isi=lengkap lebih-kecil=ya` |
| Data tidak ada | `grep '^tak-ada' sesudah.txt` | `grpc-status=5` dan `"pesanan":null` tanpa `errors` |
| Method di kontrak | `grep -c 'rpc AmbilPesanan' src/main/proto/pesanan.proto` | `1` |
| Nomor lama tetap | `grep -cE 'string nama_pelanggan = 1;\|repeated Pesanan pesanan = 2;\|int64 total = 4;' src/main/proto/pesanan.proto` | minimal `3` |
| Query di schema | `grep -c 'pesanan(id: ID!): Pesanan$' src/main/resources/graphql/pesanan.graphqls` | `1` |
| Laporan | `grep -cE '^## (Angka\|Kontrak\|Keputusan)' LAPORAN.md` | `3` |

Reviewer juga membaca kode dan bertanya: berapa query yang dijalankan tiap gaya untuk layar ini, apa yang
terjadi pada klien lama bila sebuah field ditambahkan, dan siapa yang membayar biaya bila klien GraphQL
meminta lebih banyak field.
