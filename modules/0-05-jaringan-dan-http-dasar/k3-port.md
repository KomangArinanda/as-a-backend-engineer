# K3. Port [W]

## Penjelasan (sumber kebenaran untuk Langkah 3a)
- **Inti:** Port adalah nomor yang membedakan program-program penerima di satu komputer. IP address menentukan komputernya, port menentukan programnya.
- **Mekanisme:** Server meminta sistem operasi agar ia mendengar (listen) di satu alamat dan satu port. Client menulis port sesudah titik dua. Tanpa angka, `http://` memakai port 80 dan `https://` port 443. Satu pasangan alamat dan port biasanya hanya untuk satu program pada satu waktu. Program yang sedang berjalan disebut process dan bernomor PID.
- **Analogi:** Nomor kamar di satu gedung kos: alamat gedung sama, kamar berbeda. Analogi berhenti di sini: port bukan benda fisik, hanya nomor yang dicatat sistem operasi.
- **Contoh konkret:** `java ServerKampus 58106` menyalakan server kedua di port lain.
- **Salah kaprah umum:** (1) "Port adalah colokan kabel di laptop." (2) "Nomor port menentukan isi jawaban." Nomor hanya pintu; program di baliknya yang menjawab.
- **Pendalaman:** [S] Di Linux, port di bawah 1024 biasanya hanya boleh dipakai pengelola komputer.

## Cek pemahaman (gerbang 1)
- **Pertanyaan:** Server menyala di port `58105`. Seorang teman mengetik `curl http://127.0.0.1/` di komputer itu dan mendapat galat, atau jawaban yang sama sekali lain. Mengapa?
- **Pertanyaan varian:** Di satu komputer menyala server menu kantin di `58105` dan server jadwal di `58106`. Tautan "jadwal" ternyata menampilkan menu. Apa yang Anda periksa?
- **Kriteria tuntas:** Tanpa port, `curl` menuju port 80, bukan 58105; yang menjawab adalah program di port 80 bila ada. Varian: port pada tautan (harus `58106`) dan program mana yang mendengar di tiap port.
- **Jawaban keliru yang lazim:** "`127.0.0.1` sudah cukup karena servernya di komputer itu."

## Hands-on
- **Prediksi (pertanyaan ke mentee):** Server pertama di `58105`, server kedua di `58106`. Saat Anda meminta `/info` ke `58106`, di terminal mana catatan request muncul?
- **Perintah:**
  ```
  # Terminal C, di folder coba
  java ServerKampus 58106
  # Terminal B
  curl http://127.0.0.1:58106/info
  ss -tln | grep 5810                        # Linux dan WSL2
  lsof -nP -iTCP -sTCP:LISTEN | grep 5810    # macOS
  ```
- **Hasil diharapkan:** Catatan `GET /info -> 200` hanya muncul di Terminal C. `ss` menampilkan dua baris `LISTEN`, kurang lebih `[::ffff:127.0.0.1]:58105` dan `...:58106` (cara Java menulis `127.0.0.1`). TODO(verify): keluaran `lsof` di macOS. Sesudahnya matikan server kedua dengan `Ctrl`+`C`.
- **Gerbang 2:** Mentee membaca alamat dan port dari keluaran `ss` atau `lsof`.
