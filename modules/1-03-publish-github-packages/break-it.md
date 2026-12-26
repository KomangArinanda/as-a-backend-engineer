# Break-it

Hanya di lab. Jalankan `preflight` dulu. Bisa dikerjakan dengan server tiruan (K1, K2) atau
GitHub; sabotasenya sama dan tidak ada data baru yang terkirim.

Sabotase dilakukan skrip `aset/rusak.sh` supaya penyebabnya tidak terbaca dari perintah.
Berikan ke mentee hanya baris perintahnya (ganti `<repo>` dengan path clone ini), dan jangan
buka atau tampilkan isi skrip. Skrip mencetak perintah `deploy` yang harus dijalankan.
Cadangannya ada di `~/labs/.cadangan-breakit/1-03/`. Server tiruan harus sedang jalan; pakai
terminal yang tokennya sudah di-`export`.

## Skenario 1: kredensial tidak dipakai
- **Prasyarat:** `deploy` berhasil sebelumnya.
- **Sabotase (perintah):** `bash <repo>/modules/1-03-publish-github-packages/aset/rusak.sh 1`, lalu jalankan perintah `deploy` yang dicetaknya.
- **Gejala:** `deploy` gagal dengan `HTTP Status: 401`, padahal token benar. Baris error menyebut
  `from/to <id>`. TODO(verify): pesan GitHub Packages sungguhan.
- **Petunjuk 1 (penuntun):** Kredensial ada dan benar, tapi Maven seolah tidak memakainya. Kenapa?
- **Petunjuk 2 (arah):** Bandingkan nama sesudah `from/to` di pesan error dengan `id` di berkas
  settings yang kamu pakai.
- **Akar masalah:** Maven mencocokkan kredensial lewat `id`. `id` di pom berbeda, jadi tidak ada
  kredensial terkirim.
- **Perbaikan benar:** Samakan `id`.
- **Pemulihan lab:** `bash <repo>/modules/1-03-publish-github-packages/aset/rusak.sh pulih`
- **Pertanyaan pencegahan:** "Kenapa kredensial dihubungkan lewat `id`, bukan ditulis di pom?"

## Skenario 2: kredensial kosong
- **Prasyarat:** skenario 1 sudah dipulihkan.
- **Sabotase (perintah):** `bash <repo>/modules/1-03-publish-github-packages/aset/rusak.sh 2`, lalu jalankan perintah `deploy` yang dicetaknya.
- **Gejala:** `HTTP Status: 401`. `id` cocok dan variabel tokenmu terisi.
- **Petunjuk 1 (penuntun):** Nilai password datang dari mana? Ikuti rujukannya.
- **Petunjuk 2 (arah):** Baca nama variabel di berkas settings, lalu cek apakah variabel **itu** ada:
  `[ -n "$NAMA" ] && echo ada || echo kosong`.
- **Akar masalah:** `settings.xml` merujuk environment variable yang tidak diset. Maven tidak
  mengosongkan password; ia mengirim teks `${env.NAMA}` apa adanya.
- **Perbaikan benar:** Samakan nama variabel di settings dengan yang di-`export`. Jangan menaruh
  nilai token di berkas project.
- **Pemulihan lab:** `bash <repo>/modules/1-03-publish-github-packages/aset/rusak.sh pulih`
- **Pertanyaan pencegahan:** "Bagaimana CI mendapat token tanpa ditulis di repo?"

Selesai break-it: hentikan server tiruan dengan `Ctrl+C`.
