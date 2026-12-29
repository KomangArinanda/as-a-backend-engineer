# K2. SSH dan user bukan root [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** server dikendalikan lewat SSH. Login memakai pasangan key, sebagai user biasa yang memakai `sudo` hanya saat perlu. Login root dan login password dimatikan.
- **Mekanisme:** private key tetap di laptop, public key ditaruh di `~/.ssh/authorized_keys` milik user di server. Server meminta bukti bahwa Anda memegang private key tanpa key itu dikirim.
- **Analogi:** gembok dan kunci. Public key adalah gembok yang boleh dipasang di mana saja. Berbeda dengan kunci rumah, satu gembok per orang sehingga bisa dicabut satu per satu.
- **Contoh konkret:** `ssh -i kunci deploy@server`.
- **Salah kaprah umum:** "private key yang diberikan ke server"; "root lebih praktis, aman saja"; menutup sesi lama sebelum memastikan login baru berhasil.
- **Pendalaman:** [S] izin berkas `700`/`600`. [B] `~/.ssh/config`.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** tiga anggota tim memakai satu private key yang dibagikan lewat chat grup untuk user `deploy`. Satu anggota keluar dari tim. Apa masalahnya dan bagaimana semestinya disusun?
- **Pertanyaan varian:** laptop Anda, satu-satunya pemegang private key, hilang, dan login password sudah dimatikan. Apa yang seharusnya disiapkan sebelumnya?
- **Kriteria tuntas:** satu key per orang dengan baris sendiri di `authorized_keys` sehingga bisa dicabut satu per satu; key bersama harus diganti. Varian: key cadangan atau akses konsol dari penyedia, serta mencabut key yang hilang.
- **Jawaban keliru yang lazim:** "cukup minta dia menghapus berkasnya".

## Hands-on
- **Prediksi (pertanyaan ke mentee):** user `deploy` anggota grup `sudo`. Apakah `cat /etc/shadow` (daftar hash password) berhasil bila diketik tanpa `sudo`?
- **Perintah:**
  ```
  cd ~/labs/deploy-vps/vps
  ssh-keygen -t ed25519 -N '' -f kunci
  docker compose exec -T vps sh -c 'cat > /home/deploy/.ssh/authorized_keys && chown deploy:deploy /home/deploy/.ssh/authorized_keys && chmod 600 /home/deploy/.ssh/authorized_keys' < kunci.pub
  ssh -p 8622 -i kunci -o IdentitiesOnly=yes deploy@127.0.0.1 'whoami; id'
  ssh -p 8622 -i kunci -o IdentitiesOnly=yes root@127.0.0.1 whoami
  ssh -p 8622 -i kunci -o IdentitiesOnly=yes deploy@127.0.0.1 'cat /etc/shadow'
  ssh -t -p 8622 -i kunci -o IdentitiesOnly=yes deploy@127.0.0.1 'sudo head -n 1 /etc/shadow'
  ```
  Saat pertama, SSH menanyakan sidik jari server: ketik `yes`. Password `sudo` di VPS tiruan: `latihan`. `-N ''` (tanpa passphrase) hanya untuk latihan; key sungguhan diberi passphrase.
- **Hasil diharapkan:** `deploy` dengan grup `sudo`; login root: `Permission denied (publickey)`; `cat` biasa: `Permission denied`; dengan `sudo` tampil baris `root:...`.
- **Gerbang 2:** anggota `sudo` tetap user biasa sampai ia memintanya per perintah, sehingga salah ketik tidak langsung berdampak ke seluruh sistem.
