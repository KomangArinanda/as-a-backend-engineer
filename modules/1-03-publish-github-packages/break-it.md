# Break-it

Hanya di lab. Jalankan `preflight` dulu. Tidak ada perintah yang mengirim data baru keluar;
semua sabotase terjadi di komputermu.

## Skenario 1: id tidak cocok
- **Prasyarat:** `deploy` berhasil sebelumnya.
- **Sabotase (perintah):**
  ```
  sed -i.bak 's#<id>github</id>#<id>gh</id>#' ~/labs/greeting-lib/pom.xml
  cd ~/labs/greeting-lib && ./mvnw -q deploy
  ```
- **Gejala:** `deploy` gagal dengan `HTTP Status: 401`, padahal token benar. Baris `Uploading to gh:`
  menunjukkan `id` yang dipakai. TODO(verify): pesan GitHub Packages sungguhan (diuji dengan server tiruan).
- **Petunjuk 1 (penuntun):** Kredensial ada dan benar, tapi Maven seolah tidak memakainya. Kenapa?
- **Petunjuk 2 (arah):** Bandingkan `id` di pom dengan `id` di `~/.m2/settings.xml`.
- **Akar masalah:** Maven mencocokkan kredensial lewat `id`. Beda `id`, tidak ada kredensial terkirim.
- **Perbaikan benar:** Samakan `id`.
- **Pemulihan lab:** `mv ~/labs/greeting-lib/pom.xml.bak ~/labs/greeting-lib/pom.xml`
- **Pertanyaan pencegahan:** "Kenapa kredensial dihubungkan lewat `id`, bukan ditulis di pom?"

## Skenario 2: token kosong
- **Prasyarat:** pom dipulihkan.
- **Sabotase (perintah):** `unset GITHUB_TOKEN && cd ~/labs/greeting-lib && ./mvnw -q deploy`
- **Gejala:** `HTTP Status: 401`. Maven tidak mengosongkan password: variabel yang tidak diset
  membuatnya mengirim teks `${env.GITHUB_TOKEN}` apa adanya. TODO(verify): pesan GitHub Packages sungguhan.
- **Petunjuk 1 (penuntun):** Apa yang berbeda di terminal ini dibanding yang tadi berhasil?
- **Petunjuk 2 (arah):** Cek apakah variabelnya ada: `[ -n "$GITHUB_TOKEN" ] && echo ada || echo kosong`.
- **Akar masalah:** `settings.xml` merujuk environment variable yang tidak diset di sesi ini.
- **Perbaikan benar:** Set ulang variabel di sesi itu (`read -s`), jangan menaruh token di file project.
- **Pemulihan lab:** isi ulang `GITHUB_TOKEN`.
- **Pertanyaan pencegahan:** "Bagaimana CI mendapat token tanpa ditulis di repo?"
