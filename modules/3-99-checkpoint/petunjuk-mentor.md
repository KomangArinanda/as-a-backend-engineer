# Petunjuk berjenjang 3-99 (hanya untuk mentor)

Berkas ini dibaca mentor (agen), bukan mentee. Mentee tidak membukanya sebelum selesai; mentor membuka satu tingkat
saja, hanya setelah mentee mencoba sendiri dan macet.

Naik satu level hanya setelah mentee mencoba sendiri dan macet di temuan yang sama
dua kali. **Level 1 dan 2 boleh; level 3 atau 4 berarti gerbang 4 belum lulus
untuk temuan itu** (catat di `progress.md`). Jangan menyebut nama temuan.

| Area | Level 1 (pertanyaan penuntun) | Level 2 (arah) | Level 3 (hampir jawaban) |
|---|---|---|---|
| Uang dan data finance | "Apa yang tabel ini larang untuk kamu masukkan?" | "Hitung baris, hitung pasangan merchant dan periode yang berbeda. Lihat tipe kolom uang dan `sum` per periode." | "Tipe uang, baris kembar, ejaan status, tanpa constraint. Konversi tipe butuh `USING`." |
| Laporan lambat | "Di plan, kondisi muncul sebagai apa?" | "`Index Cond` atau `Filter`? Kolom index mana yang lebih dulu?" | "Fungsi pada kolom menutup index. Equality dulu, lalu range." |
| Dashboard kadaluarsa | "Bandingkan `rows=` dengan `actual rows`. Dari mana planner tahu?" | "`pg_class.reltuples`, `pg_stat_user_tables`, dan opsi tabel." | "Backfill status baru, autovacuum dimatikan, tanpa `ANALYZE`." |
| Ranking dan hierarki | "Apa yang dilakukan database pada dua nilai sama? Apa yang menghentikan rekursi?" | "Jalankan dengan `statement_timeout` pendek. Cari simpul yang jadi turunan dirinya." | "Fungsi ranking dan keputusan bisnis. Siklus: perbaiki data, `CYCLE`, `CHECK`." |
| Flash sale | "Apa yang menahan skrip QA sebelum pembelian dimulai? Siapa memegang apa?" | "`pg_stat_activity` dan `pg_locks`. Lalu: berapa perintah di `beli.sql`, dan di mana jaraknya?" | "Sesi `idle in transaction`, baca-hitung-tulis. Atomic `UPDATE`, `CHECK`, batalkan, jangan hapus." |
| Index | "Bandingkan ukuran semua index dengan ukuran tabel. Mana yang pernah dipakai?" | "`pg_stat_user_indexes`, `pg_index.indisvalid`, dan definisi tiap index. Ada yang menutupi yang lain?" | "Satu INVALID, satu tak terpakai, satu kembar, satu urutan kolom salah." |
