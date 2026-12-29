# Review hasil

Dijalankan dari `~/labs/spring/password-session-oauth` dengan aplikasi menyala. Semua perintah **hanya
membaca**. Sesi database dibuka read-only, sehingga perintah yang mengubah data ditolak.

    docker compose exec -e PGOPTIONS='-c default_transaction_read_only=on' db psql -U idp -d akun

| Poin [W] | Perintah | Hasil yang diharapkan |
|---|---|---|
| Mode aman | `SHOW default_transaction_read_only;` | `on` |
| Tidak ada password asli | `SELECT count(*) FROM akun WHERE password_hash NOT LIKE '$2%' AND password_hash <> '!reset';` | `0` |
| Hash bersalt | `SELECT count(*) - count(DISTINCT password_hash) FROM akun WHERE password_hash LIKE '$2%';` | `0` |
| Encoder | `grep -n 'return new' src/main/java/lab/idp/akun/service/PasswordConfig.java` | `BCryptPasswordEncoder` |
| Cocokkan, bukan bandingkan teks | `grep -n 'matches' src/main/java/lab/idp/akun/service/AuthService.java` | ada `encoder.matches` |
| Session diakhiri di server | `grep -n 'invalidate' src/main/java/lab/idp/akun/controller/AuthController.java` | di `login` dan `logout` |
| Cookie | `grep cookie src/main/resources/application.properties` | `http-only=true`, `same-site=lax` |
| Request tidak dicatat mentah | `grep -rn 'getContentAsByteArray' src/main/java` | tidak ada keluaran |
| Tanpa cookie ditolak | `curl -s -o /dev/null -w '%{http_code}' localhost:8650/api/saya` | `401` |

Reviewer juga bertanya, tanpa mentee membuka catatan:
- Baris mana yang membuat password tidak pernah sampai ke database?
- Mengapa jawaban untuk email tidak dikenal sama dengan password salah?
- Tunjukkan satu butir di `CATATAN.md` dan akibatnya bila aplikasi ini dipakai sungguhan.
