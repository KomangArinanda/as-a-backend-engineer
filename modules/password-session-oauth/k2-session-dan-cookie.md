# K2. Session dan cookie [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** HTTP tidak mengingat request sebelumnya. Sesudah login, server menyimpan catatan (session) dan memberi browser nomornya (cookie berisi session ID).
- **Mekanisme:** `Set-Cookie` mengirim ID; browser mengirimnya kembali di header `Cookie`. Server mencari session menurut ID. `HttpOnly` menutup akses JavaScript, `Secure` hanya lewat HTTPS, `SameSite` membatasi pengiriman dari situs lain. Login membuat ID baru; logout menghapus session di server; diam terlalu lama membuatnya kedaluwarsa.
- **Analogi:** Nomor penitipan tas. Berhenti di sini: nomor bisa disalin tanpa Anda sadari, sedangkan petugas tidak melihat wajah.
- **Contoh konkret:** `Set-Cookie: SESSION_ID=...; Path=/; HttpOnly; SameSite=Lax`
- **Salah kaprah umum:** (1) "Cookie berisi data pengguna." Di sini hanya nomor acak. (2) "Menghapus cookie di browser sama dengan logout."
- **Pendalaman:** [S] session fixation dan CSRF. [B] penyimpanan session bersama.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Di komputer lab, seorang mahasiswa menutup tab tanpa logout. Apa risikonya, dan pertahanan apa di sisi server yang membatasinya?
- **Pertanyaan varian:** Seseorang menyalin session ID teman dari layar. Apakah password teman perlu diketahui untuk menyamar? Apa yang menghentikannya?
- **Kriteria tuntas:** Cookie dan session bisa masih hidup; batas diam (idle timeout) dan batas umur mutlak membatasi. Varian: tidak perlu password; logout atau kedaluwarsa di server menghentikannya, sehingga ID harus dirahasiakan.
- **Jawaban keliru yang lazim:** "Menutup tab otomatis menghapus session di server."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Sebelum tahap 3 dikerjakan, apakah `/api/saya` mengirim cookie?
- **Perintah:**
  ```
  grep session src/main/resources/application.properties
  curl -si localhost:8650/api/saya | grep -ci set-cookie
  ```
- **Hasil diharapkan:** Baris pengaturan `timeout`, `cookie.name`, `http-only`, `same-site`, dan `tracking-modes`; lalu `0`.
- **Gerbang 2:** Mentee menunjuk baris yang membatasi umur session dan baris yang menutup akses JavaScript.
