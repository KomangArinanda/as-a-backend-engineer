# Review hasil

Dijalankan dari `~/labs/spring/api-design` dengan aplikasi menyala. Semua perintah **hanya membaca**. Sesi
database dibuka read-only:

    docker compose exec -e PGOPTIONS='-c default_transaction_read_only=on' db psql -U idp -d papan

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Mode aman | `SHOW default_transaction_read_only;` | `on` |
| Migrasi | `SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;` | versi 1 dan 2, semua `t` |
| Penentu urutan | `\d pengumuman` | index `(dibuat_pada DESC, id DESC)` |
| Tidak memuat semua | `grep -rn 'findAll()' src/main/java` | tidak ada keluaran |
| Layer | `grep -rn 'Repository' src/main/java/lab/idp/papan/controller` | tidak ada keluaran |
| Batas ukuran | `curl -s 'localhost:8640/api/pengumuman?size=100000'` | memuat `"size":50` |
| Sort tertutup | `curl -s -o /dev/null -w '%{http_code}' 'localhost:8640/api/pengumuman?urut=isi'` | `400` |
| Error seragam | `curl -s localhost:8640/api/pengumuman/999999999` | JSON berisi `"status":404` dan `detail` |
| Kontrak | `curl -s localhost:8640/v3/api-docs` | memuat `"version":"1.0.0"` |
| Rahasia | `grep -n 'password' src/main/resources/application.properties` | hanya `${POSTGRES_PASSWORD}` dan komentar |
| `.env` | `grep -x '.env' .gitignore` | `.env` |

Reviewer juga bertanya, tanpa mentee membuka catatan:
- Mengapa urutan memakai `id` sebagai penentu kedua?
- Apa yang client kirim untuk mendapat potongan feed berikutnya, dan bagaimana ia tahu sudah habis?
- Sebutkan satu status gagal yang belum tertulis di dokumen OpenAPI Anda.
