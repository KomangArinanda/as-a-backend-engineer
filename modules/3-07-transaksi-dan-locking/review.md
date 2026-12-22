# Review hasil

Dijalankan pada folder `~/labs/db` (laptop atau VPS). Semua perintah hanya membaca.
Database harus sedang jalan, dan keadaan akhir lab (langkah 8) harus sudah tercapai:
tier Festival habis terjual lewat `beli_fix.sql`, tanpa reset sesudahnya. Singkatan di
tabel: `Q` berarti `docker compose exec -T db psql -U idp -d idpconc -At -c`.

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Berkas lengkap | `ls sql/beli_fix.sql ISOLATION.md ADR.md` | Ketiga nama tercetak, tanpa `No such file` |
| Tabel lab ada | `Q "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name IN ('event_ticket_tiers','ticket_orders','accounts','shift_staff','job_queue')"` | `5` |
| Kolom `version` ada | `Q "SELECT data_type FROM information_schema.columns WHERE table_name = 'event_ticket_tiers' AND column_name = 'version'"` | `integer` |
| Jaring pengaman | `Q "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = 'event_ticket_tiers'::regclass AND contype = 'c'"` | `CHECK ((available_quota >= 0))` |
| Festival habis tepat | `Q "SELECT available_quota FROM event_ticket_tiers WHERE id = 3"` | `0` |
| Terjual tidak melebihi stok | `Q "SELECT coalesce(sum(qty), 0) \|\| '\|' \|\| count(*) FROM ticket_orders WHERE tier_id = 3"` | `100\|10` |
| Invarian kuota + terjual | `Q "SELECT count(*) FROM (SELECT t.id FROM event_ticket_tiers t LEFT JOIN ticket_orders o ON o.tier_id = t.id WHERE t.id = 3 GROUP BY t.id, t.available_quota HAVING t.available_quota + coalesce(sum(o.qty), 0) <> 100) x"` | `0` |
| Tidak ada kuota negatif | `Q "SELECT count(*) FROM event_ticket_tiers WHERE available_quota < 0"` | `0` |
| Tidak ada sesi tertinggal | `Q "SELECT count(*) FROM pg_stat_activity WHERE datname = 'idpconc' AND state LIKE 'idle in transaction%'"` | `0` |
| Tidak ada lock menunggu | `Q "SELECT count(*) FROM pg_locks WHERE NOT granted"` | `0` |
| Skrip memakai pengaman | `grep -ciE 'FOR UPDATE\|available_quota >= \|version = ' sql/beli_fix.sql` | `1` atau lebih |
| `ISOLATION.md` memuat tiga level | `for w in 'read committed' 'repeatable read' 'serializable'; do grep -ci "$w" ISOLATION.md; done` | Tiga angka, masing-masing 1 atau lebih |
| `ISOLATION.md` memuat anomali dan kode | `for w in 'non-repeatable' 'phantom' 'write skew' '40001'; do grep -ci "$w" ISOLATION.md; done` | Empat angka, masing-masing 1 atau lebih |
| `ADR.md` punya empat bagian | `grep -cE '^## (Konteks\|Keputusan\|Alternatif\|Konsekuensi)$' ADR.md` | `4` |
| `ADR.md` membandingkan tiga strategi | `for w in pessimistic optimistic atomic; do grep -ci $w ADR.md; done` | Tiga angka, masing-masing 1 atau lebih |
| `transactions` tidak tersentuh | `docker compose exec -T db psql -U idp -d idplab -At -c "SELECT count(*) FROM transactions"` | `2000000` |

## Catatan untuk mentor
- `grep` hanya memeriksa bentuk. Buka `beli_fix.sql` dan pastikan **tidak ada** jarak
  antara membaca dan menulis tanpa pengaman: `UPDATE ... SET available_quota = :q - :qty`
  tanpa `FOR UPDATE` atau `version` di `WHERE` adalah `beli_salah` yang disamarkan.
  Tanya: "Kalau dua pembeli menjalankan skrip ini bersamaan, siapa yang menunggu?"
- Baca tabel `ISOLATION.md` terhadap hasil acuan: Read Committed terjadi untuk
  non-repeatable read dan phantom, `UPDATE` bersamaan tanpa error, write skew terjadi.
  Repeatable Read: dua anomali baca tidak terjadi, `UPDATE` bersamaan `40001`, write
  skew terjadi. Serializable: sama dengan Repeatable Read, write skew `40001`. Yang
  paling sering salah: menulis "phantom terjadi di Repeatable Read" (salinan dari buku
  teks, bukan hasil percobaan).
- Baca `ADR.md`: apakah keputusannya didukung angka mentee sendiri (terjual, konflik),
  dan konsekuensi menyebut kewajiban aplikasi (retry atau pemeriksaan baris)? Pilihan
  atomic `UPDATE` untuk satu baris panas adalah jawaban yang paling kuat. Pessimistic
  atau optimistic boleh dengan alasan yang masuk akal dan kelemahan yang jujur.
- Tanya satu pertanyaan lisan: "Skrip ini kamu jalankan 2.000 kali serentak. Apa yang
  berubah dibanding dua kali serentak?" (Jawaban kuat: tidak ada yang berubah untuk
  kebenaran, hanya antrean lock atau jumlah konflik.)
