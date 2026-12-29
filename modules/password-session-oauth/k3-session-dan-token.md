# K3. Token dibanding session [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Token adalah bukti yang dibawa klien pada tiap request. Bedanya pada tempat keadaan disimpan: token acak (opaque) dicari di server, token mandiri membawa isinya sendiri dengan tanda tangan.
- **Mekanisme:** Session: ID di cookie, data di server, mudah dicabut. Token mandiri: server cukup memeriksa tanda tangan dan masa berlaku, tetapi sulit dicabut sebelum kedaluwarsa. JWT dibahas di 6-03.
- **Analogi:** Kartu anggota yang dicek ke buku induk, dibanding tiket bioskop bertanggal yang dipercaya apa adanya. Berhenti di sini: tiket asli sulit disalin, teks token mudah disalin.
- **Contoh konkret:** `Authorization: Bearer 8f1c...`; siapa pun yang memegangnya diterima.
- **Salah kaprah umum:** (1) "Token selalu lebih aman daripada session." (2) "Token tidak bisa dicuri."
- **Pendalaman:** [S] access token pendek dan refresh token.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Skrip otomatis malam hari milik koperasi memanggil API Anda. Cookie session atau API token? Beri alasan dan cara mencabutnya.
- **Pertanyaan varian:** Aplikasi web satu server untuk 200 anggota meminta "keluarkan anggota ini sekarang juga". Pilihan mana yang paling sederhana?
- **Kriteria tuntas:** Token opaque khusus skrip, disimpan server dalam bentuk hash, bisa dihapus dari database; tanpa browser cookie tidak memberi manfaat. Varian: session di server, karena tinggal dihapus.
- **Jawaban keliru yang lazim:** "Pakai password admin di skrip."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Apakah ada tabel session di database lab ini? Lalu di mana session disimpan?
- **Perintah:**
  ```
  pm -c '\dt'
  grep -rn 'jdbc\|redis' pom.xml src/main/resources/application.properties
  ```
- **Hasil diharapkan:** Hanya tabel `akun` dan `flyway_schema_history`; hasil `grep` hanya baris datasource `jdbc:postgresql`. Session ada di memori aplikasi.
- **Gerbang 2:** Mentee menyebut akibat `nyala` ulang bagi pengguna yang sedang login.
