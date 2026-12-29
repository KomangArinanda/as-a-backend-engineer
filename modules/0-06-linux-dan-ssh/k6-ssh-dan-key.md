# K6. SSH dan Key [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** SSH adalah cara masuk ke komputer lain lewat jaringan dengan sambungan terenkripsi (isinya diacak sehingga tidak terbaca pihak di tengah). Key adalah sepasang berkas untuk membuktikan siapa Anda: private key (disimpan sendiri) dan public key (boleh dibagikan).
- **Mekanisme:** `ssh user@alamat` menyambung ke server. Public key ditaruh di server (berkas `authorized_keys` milik user itu). Saat masuk, SSH membuktikan bahwa Anda memegang private key dengan membuat tanda tangan digital; private key tidak dikirim. Server juga punya key; pada sambungan pertama SSH menampilkan sidik (fingerprint) server untuk dicocokkan, lalu menyimpannya di `known_hosts`. Passphrase adalah kata sandi untuk membuka private key.
- **Analogi:** Public key seperti gembok yang dipasang di pintu, private key anak kuncinya. Analogi berhenti di sini: anak kunci asli tidak pernah dimasukkan ke pintu; yang dikirim hanya bukti bahwa Anda memilikinya.
- **Contoh konkret:** `ssh-keygen -t ed25519 -f kunci_coba` membuat `kunci_coba` dan `kunci_coba.pub`.
- **Salah kaprah umum:** (1) "Kedua berkas harus dikirim ke pemilik server." (2) "Peringatan sidik server berubah tinggal dihapus saja."
- **Pendalaman:** [S] Tunneling `ssh -L` (modul 0-05) meneruskan port lewat sambungan yang sama.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Tim memakai satu pasangan key yang sama, disalin ke semua anggota. Satu anggota keluar dari tim. Apa masalahnya dan apa yang harus dilakukan?
- **Pertanyaan varian:** Seseorang menyalin `authorized_keys` dari server (isinya public key), orang lain menyalin private key Anda yang berpassphrase. Mana yang lebih berbahaya, dan mengapa?
- **Kriteria tuntas:** Anggota yang keluar masih memegang private key; hapus public key bersama itu dan buat pasangan per orang. Varian: private key, karena public key tidak bisa dipakai untuk masuk; passphrase hanya menunda, jadi tetap ganti.
- **Jawaban keliru yang lazim:** "Minta saja ia menghapus berkasnya."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Bila `kunci_coba.pub` hilang, bisakah dibuat ulang? Dari berkas mana?
- **Perintah:**
  ```
  cd ~/labs/dasar/0-06/coba
  ssh-keygen -t ed25519 -f kunci_coba -C "latihan 0-06"
  ls -l kunci_coba kunci_coba.pub
  cat kunci_coba.pub
  ssh-keygen -lf kunci_coba.pub
  mv kunci_coba.pub simpan.pub
  ssh-keygen -y -f kunci_coba
  mv simpan.pub kunci_coba.pub
  ```
- **Hasil diharapkan:** Saat membuat, ketik passphrase latihan dua kali (tidak tampil). `kunci_coba` berhak `-rw-------`, `.pub` `-rw-r--r--`; public key satu baris diawali `ssh-ed25519`; fingerprint diawali `256 SHA256:`. `ssh-keygen -y` meminta passphrase lalu mencetak public key yang sama.
- **Gerbang 2:** Mentee menyebut mana yang private, dan bahwa public key bisa diturunkan dari private key tetapi tidak sebaliknya.
