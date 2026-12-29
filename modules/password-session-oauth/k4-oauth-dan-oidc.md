# K4. OAuth 2.0 authorization code dan OIDC [S]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** OAuth 2.0 memberi aplikasi izin terbatas tanpa menyerahkan password. OIDC menambahkan lapisan identitas (ID token) sehingga bisa dipakai untuk login.
- **Mekanisme:** Aplikasi mengarahkan browser ke authorization server dengan `client_id`, `redirect_uri`, `scope`, `state`, dan `code_challenge`; pengguna setuju; browser kembali membawa `code`; aplikasi menukar `code` dan `code_verifier` dengan token.
- **Analogi:** Kunci cadangan untuk petugas parkir yang hanya bisa menyalakan mobil. Berhenti di sini: token bisa punya banyak macam batas dan bisa dicabut dari jauh.
- **Contoh konkret:** `aset/TiruanOAuth.java`.
- **Salah kaprah umum:** (1) "OAuth adalah cara login." Itu tugas OIDC. (2) "Access token membuktikan siapa penggunanya."
- **Pendalaman:** [B] refresh token, client credentials.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Aplikasi cetak foto ingin membaca album Anda di layanan lain. Mengapa tidak meminta password Anda saja?
- **Pertanyaan varian:** Aplikasi pengingat kuliah hanya perlu membaca jadwal, tetapi meminta izin membaca, mengubah, dan menghapus. Apa risikonya, dan apa yang Anda ubah?
- **Kriteria tuntas:** Password memberi akses penuh, sulit dicabut per aplikasi, dan bisa disimpan sembarangan; OAuth memberi akses terbatas yang bisa dicabut. Varian: bila token bocor atau aplikasinya disusupi, jadwal bisa dihapus; minta hanya `scope` baca.
- **Jawaban keliru yang lazim:** "Pengguna sudah menekan Izinkan, jadi tidak masalah."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bolehkah satu `code` ditukar dua kali?
- **Perintah:** di terminal kedua `java -Xmx64m $A/TiruanOAuth.java` (ketik ulang `export A`), lalu di terminal pertama:
  ```
  U=http://localhost:8651; R=http://localhost:9999/callback
  L=$(curl -s -o /dev/null -w '%{redirect_url}' "$U/authorize?client_id=aplikasi-buku&redirect_uri=$R&state=xyz123")
  echo "$L"; C=$(echo "$L" | sed 's/.*code=//;s/&.*//')
  curl -s -w ' %{http_code}\n' -d "code=$C&redirect_uri=$R" $U/token
  curl -s -w ' %{http_code}\n' -d "code=$C&redirect_uri=$R" $U/token
  ```
- **Hasil diharapkan:** Alamat `callback` berisi `code` dan `state=xyz123`; penukaran pertama `200` dengan `access_token`; kedua `400 invalid_grant`. Hentikan tiruan dengan Ctrl+C.
- **Gerbang 2:** Mentee menunjukkan mana yang lewat browser dan mana yang langsung antar program.
