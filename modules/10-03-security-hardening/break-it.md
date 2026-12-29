# Break-it

Hanya di lab (`~/labs/track10/10-03`), terhadap aplikasi sendiri di `127.0.0.1`.
Jalankan skill `preflight` (kategori Break-it) dulu. Tugas mandiri harus sudah
lolos review hasil, dan `ADMIN_KEY` sudah diekspor. Jangan memberi tahu mentee isi
`rusak.sh`. Jelaskan dulu: break-it berarti sesuatu sengaja dibuat bermasalah agar
Anda berlatih mencari sebabnya.

## Skenario 1: Struk yang bukan miliknya
- **Prasyarat:** review hasil lolos.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 1
  nyala
  bash bukti.sh
  ```
  Beri tahu mentee: "Tim menambah fitur cetak struk. Semua uji tetap lulus. Tetapi
  Sari melapor struk pesanannya nomor 201 dibaca akun budi. Buktikan, cari
  sebabnya, perbaiki."
- **Gejala:** `SEMUA LULUS`, tetapi ada alamat dan pesanan sari yang terbaca oleh
  budi.
- **Petunjuk 1 (penuntun):** Alamat web mana saja yang menerima nomor pesanan?
  Cari dengan `grep -rn GetMapping src`.
- **Petunjuk 2 (arah):** Bandingkan query di endpoint baru dengan query pesanan
  yang lama.
- **Akar masalah:** IDOR (BOLA). Endpoint `/api/pesanan/{id}/struk` mengambil
  pesanan berdasarkan nomor saja. Pemeriksaan di endpoint lain tidak ikut berlaku.
- **Perbaikan benar:** tambahkan syarat pemilik pada query di
  `StrukController.java` (`AND p.pemilik = ?` dengan `siapa.getName()`), `nyala`,
  lalu:
  ```
  curl -s -o /dev/null -w '%{http_code}\n' -u budi:$SANDI_LATIHAN $U/api/pesanan/201/struk
  curl -s -o /dev/null -w '%{http_code}\n' -u budi:$SANDI_LATIHAN $U/api/pesanan/101/struk
  ```
  Hasil: `404`, lalu `200`. Menyembunyikan tautan atau mengacak nomor tidak
  menutup celah.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  nyala
  ```
- **Pertanyaan pencegahan:** "Uji apa yang harus ada untuk tiap endpoint baru yang
  menerima nomor data?"

## Skenario 2: Urutan yang membocorkan
- **Prasyarat:** `nyala` sesudah pemulihan skenario 1.
- **Sabotase (perintah):**
  ```
  bash rusak.sh 2
  nyala
  ```
  Beri tahu mentee: "Rekan tim membuat urutan daftar pesanan 'lebih fleksibel'.
  Sekarang `?urut=tanggal` menjadi error, dan di catatan akses ada akun budi yang
  mengirim nilai `urut` berupa kalimat panjang berisi `SELECT`. Selidiki."
- **Gejala:** `curl -s -u budi:$SANDI_LATIHAN "$U/api/pesanan?urut=tanggal"`
  menjawab `500`; `app.log` menyebut `column "tanggal" does not exist`.
- **Petunjuk 1 (penuntun):** Mengapa pesan database menyebut persis kata yang Anda
  ketik?
- **Petunjuk 2 (arah):** Coba dua nilai ini dan bandingkan urutannya. Keduanya
  hanya berbeda pada huruf tebakan:
  ```
  for h in h x; do curl -s -G -u budi:$SANDI_LATIHAN $U/api/pesanan --data-urlencode "urut=(CASE WHEN (SELECT substr(sandi_hash,1,1) FROM pengguna WHERE nama='sari')='$h' THEN total ELSE -total END)"; echo; done
  ```
- **Akar masalah:** SQL injection pada `ORDER BY`. Nilai `urut` disambung ke
  perintah. Urutan hasil menjadi jawaban ya atau tidak, sehingga data orang lain
  bisa ditebak huruf demi huruf walaupun tidak pernah ditampilkan.
- **Perbaikan benar:** allowlist, yaitu kata dari pemanggil diterjemahkan ke nama
  kolom dari daftar tetap, selain itu `400`. Parameter `?` tidak bisa dipakai untuk
  nama kolom. Kembalikan versi semula:
  ```
  cp .cadangan/PesananController.java src/main/java/lab/idp/toko/
  nyala
  for u in tanggal abc; do curl -s -w ' %{http_code}\n' -u budi:$SANDI_LATIHAN "$U/api/pesanan?urut=$u"; done
  ```
  Hasil: `tanggal` menjawab `200`, `abc` menjawab `400`.
- **Pemulihan lab:**
  ```
  bash rusak.sh pulih
  nyala
  bash bukti.sh
  mati
  ```
- **Pertanyaan pencegahan:** "Apa yang Anda cari saat meninjau kode yang menyusun
  SQL?"
