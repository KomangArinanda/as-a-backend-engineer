# K4. DNS [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** DNS (Domain Name System) adalah layanan yang menerjemahkan nama seperti `example.com` menjadi IP address. Manusia mengingat nama; jaringan memerlukan nomor.
- **Mekanisme:** Sebelum menghubungi server, client menanyakan alamat sebuah nama. Komputer memeriksa catatan lokalnya (misalnya berkas `/etc/hosts`), lalu bertanya kepada DNS resolver. Bila nama tidak dikenal, request tidak pernah dikirim. Bila client sudah memakai IP address, langkah ini dilewati.
- **Analogi:** Daftar kontak di ponsel: Anda memilih nama, ponsel memakai nomornya. Analogi berhenti di sini: DNS dipakai bersama oleh seluruh internet, bukan milik satu ponsel.
- **Contoh konkret:** `nslookup example.com` menampilkan alamat untuk nama itu.
- **Salah kaprah umum:** (1) "DNS yang mengirim halaman web." DNS hanya memberi alamat. (2) "Nama dan komputer server adalah satu hal yang sama."
- **Pendalaman:** [S] Jawaban DNS disimpan sementara (cache), sehingga perubahan alamat tidak langsung terlihat semua orang. Rinciannya di modul 8-01.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** `nslookup` untuk sebuah nama menampilkan alamat, tetapi `curl` ke nama itu tetap gagal menyambung. Apakah DNS penyebabnya? Apa yang Anda periksa berikutnya?
- **Pertanyaan varian:** Anda menyebut server latihan `kampusku.test`, tetapi tidak mencatat nama itu di mana pun, lalu memanggilnya dengan `curl`. Muncul `Could not resolve host`. Apakah server rusak, dan bagaimana Anda tetap menghubunginya?
- **Kriteria tuntas:** Nama sudah menjadi alamat, jadi tahap DNS terlewati; periksa apakah server menyala, port, dan jaringan menuju alamat itu (atau apakah alamatnya masih yang benar). Varian: server tidak rusak; nama itu tidak dikenal, jadi pakai `127.0.0.1` atau `localhost`.
- **Jawaban keliru yang lazim:** "Kalau gagal dibuka berarti DNS-nya rusak."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Pada `curl -v http://example.com/`, baris apa saja yang muncul sebelum `Connected`?
- **Perintah:**
  ```
  nslookup example.com
  curl -v http://example.com/
  ```
- **Hasil diharapkan:** Memerlukan internet. `nslookup` menampilkan `Server:` (resolver yang ditanya) lalu satu atau beberapa `Address`. `curl -v` menampilkan `Host example.com:80 was resolved.` (atau kalimat serupa), `Trying <alamat>:80...`, lalu `Connected`. Alamatnya bisa berbeda dari waktu ke waktu. Bila `nslookup` tidak ada di Linux: `getent hosts example.com`.
- **Gerbang 2:** Mentee menunjuk baris yang menunjukkan nama sudah menjadi alamat.
