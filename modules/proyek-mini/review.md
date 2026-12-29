# Review hasil

Dijalankan dari `~/labs/spring/proyek-mini` dengan aplikasi menyala. Semua perintah **hanya membaca**.
Sesi database dibuka read-only, sehingga perintah yang mengubah data ditolak.

    docker compose exec -e PGOPTIONS='-c default_transaction_read_only=on' db psql -U idp -d pinjam

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Mode aman | `SHOW default_transaction_read_only;` | `on` |
| Riwayat migrasi | `SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;` | versi 1, 2, 3 (dan lebih bila sudah Break-it), semua `t` |
| Relasi | `\d peminjaman` | foreign key `buku_id` ke `buku(id)`; hanya `dikembalikan_pada` nullable |
| Data waras | `SELECT count(*) FROM buku WHERE stok < 0;` | `0` |
| Layer | `grep -rn 'Repository' src/main/java/lab/idp/pinjam/controller` | tidak ada keluaran |
| Entity tidak keluar | `grep -rn 'entity' src/main/java/lab/idp/pinjam/controller` | tidak ada keluaran |
| Skema tidak diubah Hibernate | `grep ddl-auto src/main/resources/application.properties` | `validate` |
| Rahasia | `grep -n 'password' src/main/resources/application.properties` | hanya `${POSTGRES_PASSWORD}` dan komentar |
| `.env` tidak ikut | `grep -x '.env' .gitignore` | `.env` |
| 404 seragam | `curl -s localhost:8630/api/buku/999999999` | JSON berisi `"status":404` dan `detail` |

Reviewer juga bertanya, tanpa mentee membuka catatan:
- Di berkas mana aturan "stok habis tidak bisa dipinjam" berada, dan mengapa di sana?
- Apa yang terjadi pada data bila method `pinjam` gagal di tengah jalan?
- Tunjukkan satu butir `Keterbatasan` di `README.md` dan akibatnya bagi pengguna.
